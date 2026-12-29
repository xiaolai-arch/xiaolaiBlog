<template>
  <div ref="host" class="tunnel-stage" aria-hidden="true">
    <canvas ref="canvas"></canvas>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'

const props = withDefaults(defineProps<{ progress?: number }>(), { progress: 0 })

const host = ref<HTMLElement | null>(null)
const canvas = ref<HTMLCanvasElement | null>(null)
let observer: IntersectionObserver | undefined
let resizeObserver: ResizeObserver | undefined
let frame = 0
let running = false
let cleanup: (() => void) | undefined

function smoothstep(v: number) {
  const t = Math.max(0, Math.min(1, v))
  return t * t * (3 - 2 * t)
}

onMounted(async () => {
  const stage = host.value
  const node = canvas.value
  if (!stage || !node) return

  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  const THREE = await import('three')
  const renderer = new THREE.WebGLRenderer({ canvas: node, antialias: true, alpha: false, powerPreference: 'high-performance' })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  const clearColor = new THREE.Color('#000000')
  const blackColor = new THREE.Color('#000000')
  const blueColor = new THREE.Color('#1A2FFB')
  renderer.setClearColor(clearColor, 1)

  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(58, 1, 0.1, 180)
  camera.position.set(0, 0, 8)
  const root = new THREE.Group()
  scene.add(root)

  const rings: Array<any> = []
  const palette = [0xff5b51, 0x5eead4, 0x4b63ff, 0xf7e84b, 0xff72b6]
  for (let i = 0; i < 22; i += 1) {
    const geometry = new THREE.TorusGeometry(1.15 + i * 0.28, 0.014 + (i % 3) * 0.006, 8, 96)
    const material = new THREE.MeshBasicMaterial({
      color: palette[i % palette.length],
      transparent: true,
      opacity: 0.3 + (i % 4) * 0.1,
    })
    const ring = new THREE.Mesh(geometry, material)
    ring.position.z = -i * 2.1
    ring.rotation.x = i % 2 ? 0.2 : -0.16
    root.add(ring)
    rings.push(ring)
  }

  // White 3D geometric vortex rings (prominent during Beat 4 electric-blue vortex)
  const vortex = new THREE.Group()
  root.add(vortex)
  const vortexRings: Array<any> = []
  for (let i = 0; i < 12; i += 1) {
    const geometry = new THREE.TorusGeometry(0.95 + i * 0.36, 0.028, 8, 72)
    const material = new THREE.MeshBasicMaterial({
      color: 0xffffff,
      transparent: true,
      opacity: 0,
    })
    const ring = new THREE.Mesh(geometry, material)
    ring.position.z = -i * 1.4 + 2
    ring.rotation.x = 0.28 * Math.sin(i)
    ring.rotation.y = 0.22 * Math.cos(i)
    vortex.add(ring)
    vortexRings.push(ring)
  }

  // Chromatic starfield tunnel
  const particleCount = 1400
  const particlePositions = new Float32Array(particleCount * 3)
  for (let i = 0; i < particleCount; i += 1) {
    const angle = Math.random() * Math.PI * 2
    const radius = 1.6 + Math.random() * 14
    particlePositions[i * 3] = Math.cos(angle) * radius
    particlePositions[i * 3 + 1] = Math.sin(angle) * radius
    particlePositions[i * 3 + 2] = -Math.random() * 78
  }
  const particleGeometry = new THREE.BufferGeometry()
  particleGeometry.setAttribute('position', new THREE.BufferAttribute(particlePositions, 3))
  const particleMaterial = new THREE.PointsMaterial({
    color: 0xaab8ff,
    size: 0.04,
    transparent: true,
    opacity: 0.85,
    sizeAttenuation: true,
  })
  const particles = new THREE.Points(particleGeometry, particleMaterial)
  root.add(particles)

  function resize() {
    if (!stage) return
    const rect = stage.getBoundingClientRect()
    renderer.setSize(rect.width, rect.height, false)
    renderer.domElement.style.width = '100%'
    renderer.domElement.style.height = '100%'
    renderer.domElement.style.display = 'block'
    camera.aspect = Math.max(0.1, rect.width / Math.max(1, rect.height))
    camera.updateProjectionMatrix()
  }

  function render(time = 0) {
    const p = props.progress
    const tunnel = Math.max(0, Math.min(1, (p - 0.34) / 0.44))

    // Beat 4 clearColor choreography: #000 -> #1A2FFB (0.74..0.86) -> #000 (0.90..1.00)
    const blueIn = smoothstep((p - 0.74) / 0.12)
    const blueOut = smoothstep((p - 0.90) / 0.10)
    const blueMix = Math.max(0, blueIn * (1 - blueOut))
    clearColor.copy(blackColor).lerp(blueColor, blueMix)
    renderer.setClearColor(clearColor, 1)

    root.rotation.z = time * 0.0001 + p * 2.8
    root.rotation.x = Math.sin(time * 0.00022) * 0.09
    particles.position.z = (p * 95) % 4
    particles.rotation.z = -time * 0.00004
    particleMaterial.opacity = 0.85 * (1 - blueMix * 0.5)

    rings.forEach((ring, i) => {
      const phase = (p * 3.4 + i * 0.07) % 1
      ring.scale.setScalar(0.35 + phase * (1.2 + tunnel * 2.8))
      ring.material.opacity = (0.14 + tunnel * 0.56) * (1 - blueMix * 0.82)
      ring.position.z = -i * 2.1 + phase * 18
    })

    const vortexActive = smoothstep((p - 0.72) / 0.12) * (1 - blueOut * 0.9)
    vortex.scale.setScalar(0.6 + vortexActive * 1.45)
    vortex.rotation.z = time * 0.0006 + p * 6
    vortexRings.forEach((ring, i) => {
      const pulse = 0.5 + 0.5 * Math.sin(time * 0.0012 + i * 0.7)
      ring.material.opacity = vortexActive * (0.35 + pulse * 0.55)
      ring.rotation.x = 0.35 * Math.sin(p * 8 + i)
      ring.rotation.y = 0.35 * Math.cos(p * 7 + i)
    })

    camera.position.z = 8.4 - tunnel * 3.2 - blueMix * 0.8
    renderer.render(scene, camera)
  }

  function loop(time: number) {
    if (!running) return
    render(time)
    frame = requestAnimationFrame(loop)
  }
  function start() {
    if (running) return
    running = true
    frame = requestAnimationFrame(loop)
  }
  function stop() {
    running = false
    if (frame) cancelAnimationFrame(frame)
    frame = 0
  }

  resize()
  resizeObserver = new ResizeObserver(resize)
  resizeObserver.observe(stage)
  observer = new IntersectionObserver(
    ([entry]) => (entry.isIntersecting ? start() : stop()),
    { threshold: 0.01 },
  )
  observer.observe(stage)
  if (reduced) {
    render(0)
    stop()
  }

  cleanup = () => {
    stop()
    observer?.disconnect()
    resizeObserver?.disconnect()
    rings.forEach((ring) => {
      ring.geometry.dispose()
      ring.material.dispose()
    })
    vortexRings.forEach((ring) => {
      ring.geometry.dispose()
      ring.material.dispose()
    })
    particleGeometry.dispose()
    particleMaterial.dispose()
    renderer.dispose()
  }
})

onBeforeUnmount(() => cleanup?.())
</script>

<style scoped>
.tunnel-stage {
  position: absolute;
  inset: 0;
  overflow: hidden;
  background: #000;
}
.tunnel-stage canvas {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  display: block;
}
</style>
