<template>
  <div ref="host" class="cross-host" aria-label="Interactive Three.js cross connector field"></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { playCollision } from '@/utils/synthAudio'

const host = ref<HTMLElement | null>(null)
const objects: any[] = []
const pointer = { x: 0, y: 0, inside: false }
let renderer: any
let frame = 0
let observer: IntersectionObserver | undefined
let resizeObserver: ResizeObserver | undefined
let cleanup: (() => void) | undefined
let active = true

function onPointer(event: PointerEvent) {
  const element = host.value
  if (!element) return
  const rect = element.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width - 0.5) * 2
  pointer.y = ((event.clientY - rect.top) / rect.height - 0.5) * 2
  pointer.inside = true
}

function onPointerLeave() {
  pointer.inside = false
}

onMounted(async () => {
  const element = host.value
  if (!element) return

  const THREE = await import('three')
  const { RoomEnvironment } = await import('three/examples/jsm/environments/RoomEnvironment.js')
  const scene = new THREE.Scene()
  scene.background = new THREE.Color('#141519')

  const camera = new THREE.PerspectiveCamera(31, 1, 0.1, 100)
  camera.position.set(0, 0, 9.8)

  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: false })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.outputColorSpace = THREE.SRGBColorSpace
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = 1.05
  renderer.domElement.style.width = '100%'
  renderer.domElement.style.height = '100%'
  renderer.domElement.style.display = 'block'
  element.appendChild(renderer.domElement)

  const pmrem = new THREE.PMREMGenerator(renderer)
  const environment = new RoomEnvironment()
  scene.environment = pmrem.fromScene(environment, 0.04).texture
  environment.dispose()

  scene.add(new THREE.HemisphereLight(0xffffff, 0x0d0f1a, 1.7))
  const keyLight = new THREE.DirectionalLight(0xffffff, 3.2)
  keyLight.position.set(4, 6, 8)
  scene.add(keyLight)
  const blueLight = new THREE.PointLight(0x1a2ffb, 18, 16)
  blueLight.position.set(-3, -1, 4)
  scene.add(blueLight)

  const materials = [
    new THREE.MeshPhysicalMaterial({ color: '#F2F3F7', roughness: 0.2, clearcoat: 1, clearcoatRoughness: 0.08 }),
    new THREE.MeshPhysicalMaterial({ color: '#0B0C10', roughness: 0.2, clearcoat: 1, clearcoatRoughness: 0.05 }),
    new THREE.MeshPhysicalMaterial({ color: '#1A2FFB', roughness: 0.17, metalness: 0.16, clearcoat: 1, clearcoatRoughness: 0.06 }),
  ]
  const crossGeometry = new THREE.CylinderGeometry(0.28, 0.28, 1.6, 32, 1, true)
  const mouthGeometry = new THREE.TorusGeometry(0.255, 0.045, 10, 28)
  const capGeometry = new THREE.CircleGeometry(0.17, 24)
  const innerMaterial = new THREE.MeshPhysicalMaterial({
    color: '#04050a',
    roughness: 0.3,
    metalness: 0.15,
    side: THREE.DoubleSide,
  })
  const isMobile = window.innerWidth < 768
  const count = isMobile ? 11 : 20
  const spreadX = isMobile ? 1.55 : 3.8
  const spreadY = isMobile ? 1.55 : 2.35
  const spreadZ = isMobile ? 1.1 : 1.55
  const connectorScale = isMobile ? 0.64 : 1
  const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  for (let index = 0; index < count; index += 1) {
    const group = new THREE.Group()
    const material = materials[index % materials.length]
    const xAxis = new THREE.Mesh(crossGeometry, material)
    const yAxis = new THREE.Mesh(crossGeometry, material)
    const zAxis = new THREE.Mesh(crossGeometry, material)
    yAxis.rotation.z = Math.PI / 2
    zAxis.rotation.x = Math.PI / 2
    group.add(xAxis, yAxis, zAxis)

    const directions = [
      new THREE.Vector3(1, 0, 0),
      new THREE.Vector3(-1, 0, 0),
      new THREE.Vector3(0, 1, 0),
      new THREE.Vector3(0, -1, 0),
      new THREE.Vector3(0, 0, 1),
      new THREE.Vector3(0, 0, -1),
    ]
    for (const direction of directions) {
      const outward = new THREE.Quaternion().setFromUnitVectors(new THREE.Vector3(0, 0, 1), direction)
      const mouth = new THREE.Mesh(mouthGeometry, material)
      mouth.quaternion.copy(outward)
      mouth.position.copy(direction).multiplyScalar(0.805)
      group.add(mouth)
      const cap = new THREE.Mesh(capGeometry, innerMaterial)
      cap.quaternion.copy(outward)
      cap.position.copy(direction).multiplyScalar(0.66)
      group.add(cap)
    }

    const home = new THREE.Vector3(
      (Math.random() - 0.5) * spreadX,
      (Math.random() - 0.5) * spreadY,
      (Math.random() - 0.5) * spreadZ,
    )
    group.position.copy(home)
    group.scale.setScalar(connectorScale)
    group.rotation.set(Math.random(), Math.random(), Math.random())
    group.userData = {
      seed: Math.random() * 8,
      home,
      velocity: new THREE.Vector3(),
      angularVelocity: new THREE.Vector3(0.002, 0.003, 0.001),
    }
    scene.add(group)
    objects.push(group)
  }

  const resize = () => {
    if (!renderer || !host.value) return
    const rect = host.value.getBoundingClientRect()
    renderer.setSize(rect.width, rect.height, true)
    camera.aspect = rect.width / rect.height
    camera.updateProjectionMatrix()
  }

  resize()
  resizeObserver = new ResizeObserver(resize)
  resizeObserver.observe(element)
  element.addEventListener('pointermove', onPointer)
  element.addEventListener('pointerleave', onPointerLeave)
  observer = new IntersectionObserver(([entry]) => {
    active = entry.isIntersecting
  }, { threshold: 0.05 })
  observer.observe(element)

  const animate = (time: number) => {
    frame = requestAnimationFrame(animate)
    if (!active) return
    const t = time * 0.00045
    const motionScale = reducedMotion ? 0.18 : 1

    for (let i = 0; i < objects.length; i += 1) {
      for (let j = i + 1; j < objects.length; j += 1) {
        const a = objects[i]
        const b = objects[j]
        const delta = a.position.clone().sub(b.position)
        const distance = Math.max(0.01, delta.length())
        if (distance < 0.84) {
          const push = delta.normalize().multiplyScalar((0.84 - distance) * 0.035)
          a.userData.velocity.add(push)
          b.userData.velocity.sub(push)
        }
      }
    }

    for (const object of objects) {
      const data = object.userData
      const target = data.home.clone()
      if (!reducedMotion) {
        target.x += Math.cos(t * 1.4 + data.seed) * 0.12
        target.y += Math.sin(t * 1.8 + data.seed) * 0.12
      }
      const attraction = target.sub(object.position).multiplyScalar(0.012 * motionScale)
      data.velocity.add(attraction)

      if (pointer.inside && !reducedMotion) {
        const force = new THREE.Vector3(pointer.x * 2.4, -pointer.y * 1.8, 0)
        const delta = object.position.clone().sub(force)
        const distance = Math.max(0.25, delta.length())
        if (distance < 2.2) {
          const intensity = Math.min(1, (2.2 - distance) / 1.8)
          data.velocity.add(delta.normalize().multiplyScalar(intensity * 0.012))
          data.angularVelocity.z += 0.0008
          playCollision(intensity)
        }
      }

      data.velocity.multiplyScalar(0.91)
      object.position.add(data.velocity)
      if (!reducedMotion) {
        object.rotation.x += data.angularVelocity.x
        object.rotation.y += data.angularVelocity.y
        object.rotation.z += data.angularVelocity.z
      }
    }
    renderer.render(scene, camera)
  }

  frame = requestAnimationFrame(animate)
  cleanup = () => {
    if (frame) cancelAnimationFrame(frame)
    observer?.disconnect()
    resizeObserver?.disconnect()
    element.removeEventListener('pointermove', onPointer)
    element.removeEventListener('pointerleave', onPointerLeave)
    crossGeometry.dispose()
    mouthGeometry.dispose()
    capGeometry.dispose()
    innerMaterial.dispose()
    materials.forEach((material) => material.dispose())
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
.cross-host {
  width: 100%;
  height: 100%;
  min-height: 320px;
  overflow: hidden;
  border-radius: inherit;
  cursor: crosshair;
}

.cross-host :deep(canvas) {
  display: block;
  width: 100%;
  height: 100%;
}
</style>
