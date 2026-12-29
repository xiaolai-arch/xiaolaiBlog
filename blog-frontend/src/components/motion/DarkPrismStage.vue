<template>
  <div ref="host" class="prism-host" aria-label="Prism sculpture stage"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const props = withDefaults(defineProps<{ progress?: number }>(), { progress: 0 })

const host = ref<HTMLElement | null>(null)
let renderer: any
let frame = 0
let observer: IntersectionObserver | undefined
let resizeObserver: ResizeObserver | undefined
let cleanup: (() => void) | undefined
let active = true

onMounted(async () => {
  const element = host.value
  if (!element) return

  const THREE = await import('three')
  const { RoomEnvironment } = await import('three/examples/jsm/environments/RoomEnvironment.js')

  const backgroundScene = new THREE.Scene()
  const stageScene = new THREE.Scene()
  const backgroundCamera = new THREE.OrthographicCamera(-1, 1, 1, -1, 0, 1)
  backgroundCamera.position.z = 1
  const stageCamera = new THREE.PerspectiveCamera(36, 1, 0.1, 100)
  stageCamera.position.set(0, 0, 6.8)

  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true })
  renderer.autoClear = false
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setClearColor(0x000000, 0)
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = 0.85
  renderer.domElement.style.width = '100%'
  renderer.domElement.style.height = '100%'
  renderer.domElement.style.display = 'block'
  element.appendChild(renderer.domElement)

  const pmrem = new THREE.PMREMGenerator(renderer)
  const environment = new RoomEnvironment()
  stageScene.environment = pmrem.fromScene(environment, 0.04).texture
  environment.dispose()

  const uniforms = {
    uTime: { value: 0 },
    uResolution: { value: new THREE.Vector2(1, 1) },
  }
  const backgroundMaterial = new THREE.ShaderMaterial({
    uniforms,
    transparent: true,
    depthTest: false,
    depthWrite: false,
    vertexShader: `
      varying vec2 vUv;
      void main() {
        vUv = uv;
        gl_Position = vec4(position, 1.0);
      }
    `,
    fragmentShader: `
      varying vec2 vUv;
      uniform float uTime;
      uniform vec2 uResolution;
      float glow(vec2 p, float radius, float width) {
        float distanceToRing = abs(length(p) - radius);
        return exp(-pow(distanceToRing / width, 2.0));
      }
      void main() {
        vec2 p = vUv - 0.5;
        p.x *= uResolution.x / max(uResolution.y, 1.0);
        float angle = atan(p.y, p.x);
        float drift = sin(angle * 4.0 + uTime * 0.28) * 0.008;
        float warm = glow(p + vec2(0.005, 0.0), 0.34 + drift, 0.036);
        float cool = glow(p - vec2(0.006, 0.002), 0.34 + drift, 0.040);
        float pale = glow(p, 0.34 + drift, 0.025);
        float arcMask = smoothstep(-0.8, 0.2, sin(angle * 1.15 - 0.55)) * 0.72 + 0.28;
        float coolSide = smoothstep(-0.85, 0.75, sin(angle * 1.15 - 0.55));
        vec3 warmColor = vec3(1.0, 0.34, 0.1);
        vec3 coolColor = vec3(0.16, 0.4, 1.0);
        vec3 color = mix(warmColor, coolColor, coolSide) * max(warm, cool) * 0.74 + vec3(pale * 0.34);
        color *= arcMask;
        float alpha = max(max(warm, cool), pale) * 0.52 * arcMask;
        gl_FragColor = vec4(color, alpha);
      }
    `,
  })
  const backgroundPlane = new THREE.Mesh(new THREE.PlaneGeometry(2, 2), backgroundMaterial)
  backgroundScene.add(backgroundPlane)

  const sculptureMaterial = new THREE.MeshPhysicalMaterial({
    color: '#3d4664',
    roughness: 0.28,
    metalness: 0.42,
    clearcoat: 0.72,
    clearcoatRoughness: 0.18,
    emissive: '#0c122d',
    emissiveIntensity: 0.18,
    transparent: true,
    opacity: 0.68,
    depthWrite: false,
  })
  const sculpture = new THREE.Mesh(new THREE.TorusKnotGeometry(1.05, 0.24, 144, 28, 2, 3), sculptureMaterial)
  sculpture.scale.set(0.62, 0.62, 0.62)
  sculpture.position.set(0.12, -0.12, -0.25)
  stageScene.add(sculpture)

  const halo = new THREE.Mesh(
    new THREE.TorusGeometry(1.72, 0.012, 12, 160),
    new THREE.MeshBasicMaterial({ color: '#8796ff', transparent: true, opacity: 0.28 }),
  )
  halo.rotation.x = 0.78
  halo.position.z = -0.18
  stageScene.add(halo)

  stageScene.add(new THREE.AmbientLight(0x4a5a9a, 1.1))
  const keyLight = new THREE.DirectionalLight(0xffffff, 3.5)
  keyLight.position.set(3, 4, 6)
  stageScene.add(keyLight)
  const rimLight = new THREE.PointLight(0x1a2ffb, 20, 8)
  rimLight.position.set(-3, -1.5, 2.5)
  stageScene.add(rimLight)
  const warmLight = new THREE.PointLight(0xf2a95d, 5, 7)
  warmLight.position.set(2.5, 1.5, -0.8)
  stageScene.add(warmLight)

  const resize = () => {
    if (!renderer || !host.value) return
    const rect = host.value.getBoundingClientRect()
    renderer.setSize(rect.width, rect.height, true)
    stageCamera.aspect = rect.width / Math.max(1, rect.height)
    stageCamera.updateProjectionMatrix()
    uniforms.uResolution.value.set(rect.width, rect.height)
  }

  resize()
  resizeObserver = new ResizeObserver(resize)
  resizeObserver.observe(element)
  observer = new IntersectionObserver(([entry]) => {
    active = entry.isIntersecting
  }, { threshold: 0.02 })
  observer.observe(element)

  const animate = (time: number) => {
    frame = requestAnimationFrame(animate)
    if (!active) return
    const p = props.progress
    const push = Math.max(0, Math.min(1, p / 0.44))
    uniforms.uTime.value = time * 0.00045 + p * 2.2
    stageCamera.position.z = 6.8 - push * 2.4
    sculpture.rotation.x = Math.sin(time * 0.00012) * 0.28 + push * 0.55
    sculpture.rotation.y = time * 0.00018 + push * 0.9
    halo.rotation.z = time * 0.0001 + push * 0.7
    renderer.clear()
    renderer.render(backgroundScene, backgroundCamera)
    renderer.clearDepth()
    renderer.render(stageScene, stageCamera)
  }
  frame = requestAnimationFrame(animate)

  cleanup = () => {
    if (frame) cancelAnimationFrame(frame)
    observer?.disconnect()
    resizeObserver?.disconnect()
    backgroundPlane.geometry.dispose()
    backgroundMaterial.dispose()
    sculpture.geometry.dispose()
    sculptureMaterial.dispose()
    halo.geometry.dispose()
    halo.material.dispose()
    pmrem.dispose()
    renderer?.dispose()
    renderer?.domElement.remove()
    renderer = undefined
    frame = 0
  }
})

onBeforeUnmount(() => {
  cleanup?.()
  if (!cleanup) renderer?.dispose()
})
</script>

<style scoped>
.prism-host {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
}

.prism-host :deep(canvas) {
  display: block;
  width: 100%;
  height: 100%;
}
</style>
