<template>
  <div ref="rootEl" class="shader-lab">
    <div class="lab-top-row">
      <div class="preset-row" role="group" aria-label="程序化材质预设">
        <button
          v-for="(p, idx) in presets"
          :key="p.id"
          type="button"
          class="ctrl-pill"
          :class="{ active: activePreset === idx }"
          @click="selectPreset(idx)"
        >
          {{ p.label }}
        </button>
      </div>

      <div class="status-badges">
        <span class="cap-badge" :class="{ gpu: gpuReady }">
          {{ gpuReady ? 'WebGPU Ready · WebGL2' : 'WebGL2 Engine' }}
        </span>
        <span v-if="fps > 0" class="fps-badge">{{ fps }} FPS</span>
      </div>
    </div>

    <div class="stage-grid">
      <div
        ref="stageEl"
        class="shader-stage"
        @pointerdown="onPointerDown"
        @pointermove="onPointerMove"
        @pointerup="onPointerUp"
        @pointercancel="onPointerUp"
        @pointerleave="onPointerUp"
      >
        <canvas ref="canvasEl" class="shader-canvas"></canvas>
        <div v-if="errorMsg" class="stage-fallback">{{ errorMsg }}</div>
        <div v-else class="stage-overlay-hint">拖拽旋转视角 · 实时 GPU 片元着色</div>
      </div>

      <aside class="controls-panel">
        <div class="ctrl-group">
          <span class="ctrl-label">几何体</span>
          <div class="geo-row">
            <button
              v-for="g in geometries"
              :key="g.id"
              type="button"
              class="mini-pill"
              :class="{ active: activeGeo === g.id }"
              @click="selectGeo(g.id)"
            >
              {{ g.label }}
            </button>
          </div>
        </div>

        <label class="ctrl-group">
          <div class="ctrl-line">
            <span class="ctrl-label">纹理密度 (Scale)</span>
            <span class="ctrl-val">{{ scale.toFixed(1) }}</span>
          </div>
          <input v-model.number="scale" type="range" min="1.2" max="8.0" step="0.1" class="range-input" />
        </label>

        <label class="ctrl-group">
          <div class="ctrl-line">
            <span class="ctrl-label">流动速率 (Speed)</span>
            <span class="ctrl-val">{{ speed.toFixed(2) }}</span>
          </div>
          <input v-model.number="speed" type="range" min="0.0" max="2.2" step="0.05" class="range-input" />
        </label>

        <div class="ctrl-group">
          <span class="ctrl-label">主色调 (Accent)</span>
          <div class="swatch-row">
            <button
              v-for="c in swatches"
              :key="c"
              type="button"
              class="swatch"
              :class="{ active: accentColor.toLowerCase() === c.toLowerCase() }"
              :style="{ background: c }"
              :aria-label="`切换颜色 ${c}`"
              @click="accentColor = c"
            />
          </div>
        </div>

        <div class="ctrl-note">
          <p class="note-title">当前着色器：{{ presets[activePreset].label }}</p>
          <p class="note-desc">{{ presets[activePreset].desc }}</p>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch, onMounted, onBeforeUnmount } from 'vue'
import type * as ThreeTypes from 'three'

type GeoKey = 'sphere' | 'knot' | 'ico'

interface Preset {
  id: string
  label: string
  mode: number
  scale: number
  speed: number
  accent: string
  base: string
  camZ: number
  desc: string
}

const presets: Preset[] = [
  {
    id: 'chrome',
    label: '液态铬金',
    mode: 0,
    scale: 3.1,
    speed: 0.85,
    accent: '#60a5fa',
    base: '#0f172a',
    camZ: 3.35,
    desc: '多层域扭曲噪声模拟流动液态金属反射与菲涅尔边缘高光。',
  },
  {
    id: 'wood',
    label: '程序化木纹',
    mode: 1,
    scale: 4.4,
    speed: 0.25,
    accent: '#d99b66',
    base: '#3e2718',
    camZ: 3.45,
    desc: '同心年轮函数叠加 fBM 扰动，实时生成温润胡桃木纹理。',
  },
  {
    id: 'marble',
    label: '大理石脉络',
    mode: 2,
    scale: 3.6,
    speed: 0.35,
    accent: '#c7d2fe',
    base: '#1e293b',
    camZ: 3.55,
    desc: '正弦条纹与分形噪声耦合，雕刻出连续自然的石材肌理。',
  },
  {
    id: 'caustics',
    label: '焦散玻璃',
    mode: 3,
    scale: 5.0,
    speed: 1.15,
    accent: '#38bdf8',
    base: '#082f49',
    camZ: 3.25,
    desc: '模拟水体与厚玻璃折射形成的动态焦散光斑与色散边缘。',
  },
]

const geometries: Array<{ id: GeoKey; label: string }> = [
  { id: 'sphere', label: '球体' },
  { id: 'knot', label: '扭结环' },
  { id: 'ico', label: '二十面体' },
]

const swatches = ['#60a5fa', '#a78bfa', '#38bdf8', '#d99b66', '#34d399', '#f472b6']

const rootEl = ref<HTMLElement | null>(null)
const stageEl = ref<HTMLElement | null>(null)
const canvasEl = ref<HTMLCanvasElement | null>(null)
const activePreset = ref(0)
const activeGeo = ref<GeoKey>('knot')
const scale = ref(presets[0].scale)
const speed = ref(presets[0].speed)
const accentColor = ref(presets[0].accent)
const gpuReady = ref(false)
const fps = ref(0)
const errorMsg = ref('')

const VERTEX_SHADER = /* glsl */ `
  varying vec3 vNormal;
  varying vec3 vPos;
  varying vec3 vViewDir;

  void main() {
    vPos = position;
    vec4 mvPos = modelViewMatrix * vec4(position, 1.0);
    vNormal = normalize(normalMatrix * normal);
    vViewDir = normalize(-mvPos.xyz);
    gl_Position = projectionMatrix * mvPos;
  }
`

const FRAGMENT_SHADER = /* glsl */ `
  uniform float uTime;
  uniform float uScale;
  uniform float uMode;
  uniform vec3 uAccent;
  uniform vec3 uBase;

  varying vec3 vNormal;
  varying vec3 vPos;
  varying vec3 vViewDir;

  float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
  }

  float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
      mix(mix(hash(i + vec3(0,0,0)), hash(i + vec3(1,0,0)), f.x),
          mix(hash(i + vec3(0,1,0)), hash(i + vec3(1,1,0)), f.x), f.y),
      mix(mix(hash(i + vec3(0,0,1)), hash(i + vec3(1,0,1)), f.x),
          mix(hash(i + vec3(0,1,1)), hash(i + vec3(1,1,1)), f.x), f.y),
      f.z
    );
  }

  float fbm(vec3 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 4; i++) {
      v += a * noise(p);
      p = p * 2.04 + vec3(13.7, 7.1, 19.3);
      a *= 0.5;
    }
    return v;
  }

  void main() {
    vec3 N = normalize(vNormal);
    vec3 V = normalize(vViewDir);
    vec3 L = normalize(vec3(0.6, 0.85, 0.7));
    float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
    float diff = max(dot(N, L), 0.0);
    vec3 H = normalize(L + V);
    float spec = pow(max(dot(N, H), 0.0), 42.0);

    vec3 col;
    if (uMode < 0.5) {
      // Liquid Chrome
      vec3 q = vPos * uScale * 0.65 + vec3(0.0, uTime * 0.28, uTime * 0.16);
      float n1 = fbm(q);
      float n2 = fbm(q + vec3(n1 * 1.4, -uTime * 0.2, n1));
      float band = 0.5 + 0.5 * sin(n2 * 9.0 + dot(N, V) * 4.5);
      col = mix(uBase, uAccent, band * 0.75) + vec3(0.92, 0.96, 1.0) * (fresnel * 0.9 + spec * 0.9);
    } else if (uMode < 1.5) {
      // Procedural Woodgrain
      vec3 p = vPos * uScale * 0.75;
      float warp = fbm(p * 0.9 + vec3(uTime * 0.06, 0.0, 0.0)) * 2.2;
      float ring = 0.5 + 0.5 * sin((length(p.xz) * 4.8 + p.y * 0.9 + warp) * 3.14159);
      ring = pow(ring, 0.7);
      col = mix(uBase, uAccent, ring) * (0.45 + 0.72 * diff) + vec3(1.0, 0.93, 0.82) * spec * 0.28;
    } else if (uMode < 2.5) {
      // Marble Veins
      vec3 p = vPos * uScale * 0.7 + vec3(uTime * 0.05, 0.0, -uTime * 0.04);
      float m = fbm(p * 1.4);
      float vein = abs(sin((p.x * 2.2 + p.y * 1.8 + m * 4.2)));
      vein = pow(vein, 0.45);
      col = mix(uBase, uAccent, vein) * (0.5 + 0.65 * diff) + vec3(0.95, 0.98, 1.0) * (fresnel * 0.45 + spec * 0.55);
    } else {
      // Caustic Glass
      vec3 p = vPos * uScale * 0.85;
      float c1 = abs(sin(fbm(p + vec3(uTime * 0.45, 0.0, -uTime * 0.25)) * 11.0));
      float c2 = abs(cos(fbm(p * 1.2 - vec3(0.0, uTime * 0.35, uTime * 0.22)) * 9.0));
      float caustic = pow(1.0 - min(c1, c2), 3.0);
      col = mix(uBase, uAccent, 0.45 + caustic * 0.75) + vec3(0.85, 0.97, 1.0) * (caustic * 0.65 + fresnel * 1.05 + spec);
    }

    gl_FragColor = vec4(col, 1.0);
  }
`

let THREE_MOD: typeof ThreeTypes | null = null
let renderer: ThreeTypes.WebGLRenderer | null = null
let scene: ThreeTypes.Scene | null = null
let camera: ThreeTypes.PerspectiveCamera | null = null
let mesh: ThreeTypes.Mesh | null = null
let material: ThreeTypes.ShaderMaterial | null = null
let rafId: number | null = null
let ro: ResizeObserver | null = null
let io: IntersectionObserver | null = null
let visible = true
let disposed = false
let animTarget = { scale: scale.value, speed: speed.value, camZ: presets[0].camZ }
let animeModule: { animate: typeof import('animejs').animate } | null = null
let simTime = 0
let lastNow = 0
let frameCount = 0
let fpsTimer = 0
let dragging = false
let lastX = 0
let lastY = 0
let rotX = 0.28
let rotY = 0.5

function buildGeometry(key: GeoKey) {
  if (!THREE_MOD) return null
  if (key === 'sphere') return new THREE_MOD.SphereGeometry(1.12, 72, 72)
  if (key === 'ico') return new THREE_MOD.IcosahedronGeometry(1.18, 4)
  return new THREE_MOD.TorusKnotGeometry(0.76, 0.26, 160, 28)
}

function selectGeo(key: GeoKey) {
  activeGeo.value = key
  if (!mesh || !THREE_MOD) return
  const nextGeo = buildGeometry(key)
  if (!nextGeo) return
  mesh.geometry.dispose()
  mesh.geometry = nextGeo
}

function selectPreset(idx: number) {
  activePreset.value = idx
  const p = presets[idx]
  scale.value = p.scale
  speed.value = p.speed
  accentColor.value = p.accent

  if (material && THREE_MOD) {
    material.uniforms.uMode.value = p.mode
    material.uniforms.uBase.value.set(p.base)
    material.uniforms.uAccent.value.set(p.accent)
  }

  if (animeModule?.animate) {
    animeModule.animate(animTarget, {
      scale: p.scale,
      speed: p.speed,
      camZ: p.camZ,
      duration: 620,
      ease: 'outExpo',
    })
  } else {
    animTarget = { scale: p.scale, speed: p.speed, camZ: p.camZ }
  }
}

watch(scale, (v) => {
  animTarget.scale = v
})

watch(speed, (v) => {
  animTarget.speed = v
})

watch(accentColor, (v) => {
  if (material) material.uniforms.uAccent.value.set(v)
})

function onPointerDown(e: PointerEvent) {
  dragging = true
  lastX = e.clientX
  lastY = e.clientY
}

function onPointerMove(e: PointerEvent) {
  if (!dragging) return
  const dx = e.clientX - lastX
  const dy = e.clientY - lastY
  lastX = e.clientX
  lastY = e.clientY
  rotY += dx * 0.008
  rotX += dy * 0.008
}

function onPointerUp() {
  dragging = false
}

function resize() {
  if (!stageEl.value || !renderer || !camera) return
  const rect = stageEl.value.getBoundingClientRect()
  const w = Math.max(240, Math.floor(rect.width))
  const h = Math.max(280, Math.floor(rect.height))
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
  renderer.setSize(w, h, false)
  camera.aspect = w / h
  camera.updateProjectionMatrix()
}

async function init() {
  if (typeof navigator !== 'undefined' && 'gpu' in navigator) {
    try {
      const adapter = await (navigator as unknown as { gpu?: { requestAdapter?: () => Promise<unknown> } }).gpu?.requestAdapter?.()
      gpuReady.value = Boolean(adapter)
    } catch {
      gpuReady.value = false
    }
  }

  if (disposed || !canvasEl.value || !stageEl.value) return

  try {
    const [threeLib, animeLib] = await Promise.all([
      import('three'),
      import('animejs'),
    ])
    if (disposed) return

    THREE_MOD = threeLib
    animeModule = animeLib

    renderer = new THREE_MOD.WebGLRenderer({
      canvas: canvasEl.value,
      antialias: true,
      alpha: true,
      powerPreference: 'default',
    })
    renderer.setClearColor(0x000000, 0)

    scene = new THREE_MOD.Scene()
    camera = new THREE_MOD.PerspectiveCamera(42, 16 / 10, 0.1, 30)
    camera.position.z = presets[0].camZ

    material = new THREE_MOD.ShaderMaterial({
      vertexShader: VERTEX_SHADER,
      fragmentShader: FRAGMENT_SHADER,
      uniforms: {
        uTime: { value: 0 },
        uScale: { value: presets[0].scale },
        uMode: { value: presets[0].mode },
        uAccent: { value: new THREE_MOD.Color(presets[0].accent) },
        uBase: { value: new THREE_MOD.Color(presets[0].base) },
      },
    })

    const geometry = buildGeometry(activeGeo.value)!
    mesh = new THREE_MOD.Mesh(geometry, material)
    scene.add(mesh)

    resize()
    if (typeof ResizeObserver !== 'undefined') {
      ro = new ResizeObserver(resize)
      ro.observe(stageEl.value)
    }

    if (rootEl.value && typeof IntersectionObserver !== 'undefined') {
      io = new IntersectionObserver((entries) => {
        visible = entries.some((e) => e.isIntersecting)
      })
      io.observe(rootEl.value)
    }

    lastNow = performance.now()
    fpsTimer = lastNow
    const tick = (now: number) => {
      if (disposed) return
      rafId = window.requestAnimationFrame(tick)
      if (!visible || !renderer || !scene || !camera || !mesh || !material) {
        lastNow = now
        return
      }
      const dt = Math.min(0.05, Math.max(0.001, (now - lastNow) / 1000))
      lastNow = now
      simTime += dt * animTarget.speed
      material.uniforms.uTime.value = simTime
      material.uniforms.uScale.value = animTarget.scale
      camera.position.z = animTarget.camZ

      if (!dragging) {
        rotY += dt * 0.24
      }
      mesh.rotation.x = rotX
      mesh.rotation.y = rotY
      renderer.render(scene, camera)

      frameCount++
      if (now - fpsTimer >= 600) {
        fps.value = Math.round((frameCount * 1000) / (now - fpsTimer))
        frameCount = 0
        fpsTimer = now
      }
    }
    rafId = window.requestAnimationFrame(tick)
  } catch {
    errorMsg.value = '当前浏览器不支持 WebGL 着色器渲染，请切换至支持硬件加速的现代浏览器。'
  }
}

onMounted(() => {
  void init()
})

onBeforeUnmount(() => {
  disposed = true
  if (rafId !== null) window.cancelAnimationFrame(rafId)
  ro?.disconnect()
  io?.disconnect()
  mesh?.geometry.dispose()
  material?.dispose()
  renderer?.dispose()
  mesh = null
  material = null
  renderer = null
  scene = null
  camera = null
})
</script>

<style scoped>
.shader-lab {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.lab-top-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.preset-row,
.status-badges {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.ctrl-pill {
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid var(--glass-ring);
  background: var(--bg-primary);
  color: var(--text-secondary);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 200ms ease;
}

.ctrl-pill:hover {
  color: var(--text-primary);
  border-color: var(--glass-spot-edge);
}

.ctrl-pill.active {
  background: var(--accent-soft);
  border-color: var(--glass-spot-edge);
  color: var(--accent-color);
}

.cap-badge,
.fps-badge {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--bg-primary);
  border: 1px solid var(--glass-ring);
  color: var(--text-muted);
}

.cap-badge.gpu {
  color: #16a34a;
  background: rgba(52, 199, 89, 0.12);
  border-color: rgba(52, 199, 89, 0.25);
}

.stage-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 18px;
}

.shader-stage {
  position: relative;
  height: 440px;
  border-radius: 24px;
  overflow: hidden;
  background: radial-gradient(circle at 50% 42%, #1d2638 0%, #0d111a 68%, #07090e 100%);
  border: 1px solid rgba(255, 255, 255, 0.08);
  cursor: grab;
  touch-action: none;
}

.shader-stage:active {
  cursor: grabbing;
}

.shader-canvas {
  width: 100%;
  height: 100%;
  display: block;
}

.stage-overlay-hint {
  position: absolute;
  left: 14px;
  bottom: 14px;
  padding: 5px 12px;
  border-radius: 999px;
  font-size: 11.5px;
  color: rgba(241, 245, 249, 0.8);
  background: rgba(15, 23, 42, 0.48);
  border: 1px solid rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(10px);
  pointer-events: none;
}

.stage-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  text-align: center;
  font-size: 14px;
  color: rgba(241, 245, 249, 0.82);
}

.controls-panel {
  padding: 18px;
  border-radius: 22px;
  background: var(--bg-primary);
  border: 1px solid var(--glass-ring);
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.ctrl-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ctrl-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ctrl-label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--text-secondary);
}

.ctrl-val {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--accent-color);
}

.geo-row {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}

.mini-pill {
  flex: 1;
  min-width: 68px;
  padding: 6px 10px;
  border-radius: 10px;
  border: 1px solid var(--glass-ring);
  background: var(--card-bg);
  color: var(--text-secondary);
  font-size: 12.5px;
  cursor: pointer;
  transition: all 180ms ease;
}

.mini-pill.active {
  background: var(--accent-color);
  border-color: var(--accent-color);
  color: #ffffff;
}

.range-input {
  width: 100%;
  accent-color: var(--accent-color);
  cursor: pointer;
}

.swatch-row {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.swatch {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  border: 2px solid transparent;
  cursor: pointer;
  transition: transform 180ms ease, box-shadow 180ms ease;
}

.swatch.active {
  transform: scale(1.12);
  border-color: var(--card-bg);
  box-shadow: 0 0 0 2px var(--accent-color);
}

.ctrl-note {
  margin-top: auto;
  padding-top: 14px;
  border-top: 1px solid var(--border-color);
}

.note-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-primary);
}

.note-desc {
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.55;
  color: var(--text-muted);
}

@media (max-width: 900px) {
  .stage-grid {
    grid-template-columns: 1fr;
  }
  .shader-stage {
    height: 320px;
  }
}
</style>
