<template>
  <div
    ref="wrapEl"
    class="badge3d-wrap"
    @pointermove="onMove"
    @pointerenter="hovering = true"
    @pointerleave="onLeave"
  >
    <canvas v-if="webglActive" ref="canvasEl" class="badge-canvas" aria-hidden="true"></canvas>

    <!-- 优雅玻璃卡片实体层（WebGL 开启时作为背景折射高光叠加，降级时本身即完整 3D CSS 卡片） -->
    <div class="badge-card glass-panel" :class="{ 'over-gl': webglActive }" :style="cardTransform">
      <div class="badge-glare" :style="glareStyle" aria-hidden="true"></div>
      <div class="badge-top">
        <span class="badge-lanyard-slot" aria-hidden="true"></span>
        <span class="badge-serial">ID · XL-2026</span>
      </div>

      <div class="badge-identity">
        <img :src="avatarUrl" alt="咲来头像" class="badge-avatar" />
        <div>
          <p class="badge-name">咲来</p>
          <p class="badge-role">Full-Stack &amp; AI Agent</p>
        </div>
      </div>

      <div class="badge-meta">
        <span>JAVA</span>
        <span>VUE 3</span>
        <span>THREE.JS</span>
        <span>SKILLS</span>
      </div>

      <div class="badge-foot">
        <div class="badge-qr" aria-hidden="true">
          <i v-for="n in 16" :key="n" :class="{ on: qrPattern[n - 1] }"></i>
        </div>
        <div class="badge-sign">
          <span class="sign-label">DIGITAL GARDEN</span>
          <span class="sign-val">xiaolai.blog</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'
import avatarUrl from '@/assets/avatar.png'

const wrapEl = ref<HTMLElement | null>(null)
const canvasEl = ref<HTMLCanvasElement | null>(null)
const webglActive = ref(false)
const hovering = ref(false)
const rx = ref(0)
const ry = ref(0)
const gx = ref(50)
const gy = ref(30)

const qrPattern = [1, 1, 0, 1, 1, 0, 1, 0, 0, 1, 1, 1, 1, 0, 1, 1]

const cardTransform = computed(() => ({
  transform: `perspective(900px) rotateX(${rx.value.toFixed(2)}deg) rotateY(${ry.value.toFixed(2)}deg)`,
}))

const glareStyle = computed(() => ({
  background: `radial-gradient(240px circle at ${gx.value}% ${gy.value}%, rgba(255,255,255,0.42), transparent 62%)`,
  opacity: hovering.value ? 1 : 0.35,
}))

let disposeScene: (() => void) | null = null

function onMove(e: PointerEvent) {
  if (!wrapEl.value) return
  const rect = wrapEl.value.getBoundingClientRect()
  const px = (e.clientX - rect.left) / Math.max(1, rect.width)
  const py = (e.clientY - rect.top) / Math.max(1, rect.height)
  gx.value = Math.round(px * 100)
  gy.value = Math.round(py * 100)
  ry.value = (px - 0.5) * 18
  rx.value = (0.5 - py) * 16
}

function onLeave() {
  hovering.value = false
  rx.value = 0
  ry.value = 0
  gx.value = 50
  gy.value = 30
}

async function initBackdropThree() {
  if (typeof window === 'undefined') return
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
  webglActive.value = true
  await Promise.resolve()
  const canvas = canvasEl.value
  const wrap = wrapEl.value
  if (!canvas || !wrap) {
    webglActive.value = false
    return
  }

  try {
    const THREE = await import('three')
    const renderer = new THREE.WebGLRenderer({ canvas, alpha: true, antialias: true, powerPreference: 'low-power' })
    const rect = wrap.getBoundingClientRect()
    const w = Math.max(220, Math.floor(rect.width))
    const h = Math.max(260, Math.floor(rect.height))
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2))
    renderer.setSize(w, h, false)

    const scene = new THREE.Scene()
    const camera = new THREE.PerspectiveCamera(40, w / h, 0.1, 20)
    camera.position.z = 4.2

    const geo = new THREE.TorusKnotGeometry(0.95, 0.28, 96, 20)
    const mat = new THREE.MeshPhysicalMaterial({
      color: 0x3b82f6,
      metalness: 0.72,
      roughness: 0.2,
      clearcoat: 1,
      clearcoatRoughness: 0.12,
      transparent: true,
      opacity: 0.36,
    })
    const knot = new THREE.Mesh(geo, mat)
    scene.add(knot)

    const key = new THREE.DirectionalLight(0xffffff, 2.2)
    key.position.set(2.5, 3, 4)
    const rim = new THREE.DirectionalLight(0xa855f7, 1.5)
    rim.position.set(-3, -2, 2)
    scene.add(key, rim, new THREE.AmbientLight(0xdbeafe, 0.9))

    let raf = 0
    let stopped = false
    const start = performance.now()
    const render = (now: number) => {
      if (stopped) return
      raf = window.requestAnimationFrame(render)
      const t = (now - start) * 0.001
      knot.rotation.x = t * 0.24 + rx.value * 0.025
      knot.rotation.y = t * 0.32 + ry.value * 0.025
      renderer.render(scene, camera)
    }
    raf = window.requestAnimationFrame(render)

    disposeScene = () => {
      stopped = true
      window.cancelAnimationFrame(raf)
      geo.dispose()
      mat.dispose()
      renderer.dispose()
    }
  } catch {
    webglActive.value = false
  }
}

onMounted(() => {
  void initBackdropThree()
})

onBeforeUnmount(() => {
  disposeScene?.()
  disposeScene = null
})
</script>

<style scoped>
.badge3d-wrap {
  position: relative;
  width: 100%;
  max-width: 320px;
  aspect-ratio: 4 / 5;
  display: flex;
  align-items: center;
  justify-content: center;
  margin: 0 auto;
}

.badge-canvas {
  position: absolute;
  inset: -16px;
  width: calc(100% + 32px);
  height: calc(100% + 32px);
  pointer-events: none;
  z-index: 0;
}

.badge-card {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  border-radius: 28px;
  padding: 22px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
  transition: transform 280ms var(--ease-spring);
  will-change: transform;
}

.badge-glare {
  position: absolute;
  inset: 0;
  pointer-events: none;
  transition: opacity 260ms ease;
}

.badge-top {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.badge-lanyard-slot {
  width: 44px;
  height: 7px;
  border-radius: 999px;
  background: var(--bg-secondary);
  border: 1px solid var(--glass-ring);
}

.badge-serial {
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.14em;
  color: var(--text-muted);
}

.badge-identity {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 12px;
}

.badge-avatar {
  width: 82px;
  height: 82px;
  border-radius: 50%;
  object-fit: cover;
  border: 3px solid var(--glass-border);
  box-shadow: 0 10px 24px rgba(15, 23, 42, 0.14);
}

.badge-name {
  font-family: var(--font-display);
  font-size: 24px;
  font-weight: 700;
  color: var(--text-primary);
}

.badge-role {
  margin-top: 2px;
  font-size: 13px;
  color: var(--accent-color);
  font-weight: 500;
}

.badge-meta {
  position: relative;
  z-index: 1;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 6px;
}

.badge-meta span {
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 600;
  letter-spacing: 0.06em;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--bg-primary);
  border: 1px solid var(--glass-ring);
  color: var(--text-secondary);
}

.badge-foot {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid var(--border-color);
}

.badge-qr {
  display: grid;
  grid-template-columns: repeat(4, 5px);
  gap: 2px;
}

.badge-qr i {
  width: 5px;
  height: 5px;
  border-radius: 1px;
  background: var(--border-color);
}

.badge-qr i.on {
  background: var(--text-primary);
}

.badge-sign {
  text-align: right;
  display: flex;
  flex-direction: column;
}

.sign-label {
  font-family: var(--font-mono);
  font-size: 9.5px;
  letter-spacing: 0.1em;
  color: var(--text-muted);
}

.sign-val {
  font-family: var(--font-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--text-primary);
}

@media (prefers-reduced-motion: reduce) {
  .badge-card {
    transform: none !important;
  }
}
</style>
