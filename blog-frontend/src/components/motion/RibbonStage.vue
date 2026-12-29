<template>
  <div ref="host" class="ribbon-host" aria-hidden="true"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { onScrollFrame } from '@/composables/useLusionScroll'

const host = ref<HTMLElement | null>(null)
let renderer: any
let frame = 0
let observer: IntersectionObserver | undefined
let resizeObserver: ResizeObserver | undefined
let offScrollFrame: (() => void) | undefined
let cleanup: (() => void) | undefined
let scrollY = 0
let scrollVelocity = 0

onMounted(async () => {
  const element = host.value
  if (!element) return

  const THREE = await import('three')
  const scene = new THREE.Scene()
  const camera = new THREE.PerspectiveCamera(28, 1, 0.1, 100)
  camera.position.set(0, 0, 8)

  renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setClearColor(0x000000, 0)
  renderer.domElement.style.width = '100%'
  renderer.domElement.style.height = '100%'
  renderer.domElement.style.display = 'block'
  element.appendChild(renderer.domElement)

  const points = [
    new THREE.Vector3(-8.8, 0.65, -0.2),
    new THREE.Vector3(-4.4, 1.32, 0.45),
    new THREE.Vector3(0, 0.25, 0),
    new THREE.Vector3(4.4, 1.45, -0.45),
    new THREE.Vector3(8.8, 0.68, 0.2),
  ]
  const curve = new THREE.CatmullRomCurve3(points)
  const geometry = new THREE.TubeGeometry(curve, 160, 0.15, 20, false)
  const material = new THREE.MeshPhysicalMaterial({
    color: '#1A2FFB',
    emissive: '#07178f',
    emissiveIntensity: 0.58,
    roughness: 0.15,
    metalness: 0.2,
    clearcoat: 1,
    transparent: true,
    opacity: 0.9,
  })
  const ribbon = new THREE.Mesh(geometry, material)
  ribbon.rotation.z = -0.07
  scene.add(ribbon)

  const ambient = new THREE.HemisphereLight(0xffffff, 0x050617, 1.8)
  scene.add(ambient)
  const light = new THREE.DirectionalLight(0xffffff, 3.2)
  light.position.set(2, 3, 5)
  scene.add(light)

  const resize = () => {
    if (!renderer || !host.value) return
    const rect = host.value.getBoundingClientRect()
    renderer.setSize(rect.width, rect.height, true)
    camera.aspect = rect.width / Math.max(1, rect.height)
    camera.updateProjectionMatrix()
  }
  resize()
  resizeObserver = new ResizeObserver(resize)
  resizeObserver.observe(element)
  offScrollFrame = onScrollFrame(({ scrollY: y, velocity }) => {
    scrollY = y
    scrollVelocity = velocity
  })
  observer = new IntersectionObserver(([entry]) => {
    if (entry.isIntersecting) {
      frame ||= requestAnimationFrame(animate)
    } else if (frame) {
      cancelAnimationFrame(frame)
      frame = 0
    }
  }, { threshold: 0.01 })
  observer.observe(element)

  const animate = (time: number) => {
    frame = requestAnimationFrame(animate)
    const flow = time * 0.00028 + scrollY * 0.00032
    ribbon.rotation.y = Math.sin(flow) * 0.1 + scrollVelocity * 0.08
    ribbon.rotation.x = Math.cos(flow * 0.8) * 0.05 + scrollVelocity * 0.05
    ribbon.position.x = Math.sin(scrollY * 0.0005) * 0.28
    ribbon.position.y = Math.cos(flow * 0.7) * 0.06
    renderer.render(scene, camera)
  }
  frame = requestAnimationFrame(animate)

  cleanup = () => {
    if (frame) cancelAnimationFrame(frame)
    observer?.disconnect()
    resizeObserver?.disconnect()
    offScrollFrame?.()
    geometry.dispose()
    material.dispose()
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
.ribbon-host {
  position: absolute;
  inset: 680px -12vw auto -12vw;
  z-index: 0;
  width: 124vw;
  height: 360px;
  pointer-events: none;
  opacity: 0.92;
}

.ribbon-host :deep(canvas) {
  display: block;
  width: 100%;
  height: 100%;
}

@media (max-width: 800px) {
  .ribbon-host {
    inset: 500px -18vw auto -18vw;
    width: 136vw;
    height: 260px;
  }
}
</style>
