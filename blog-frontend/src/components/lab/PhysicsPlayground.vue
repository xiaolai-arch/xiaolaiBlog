<template>
  <div ref="rootEl" class="physics-lab">
    <div class="lab-toolbar">
      <div class="toolbar-left">
        <button
          type="button"
          class="ctrl-pill"
          :class="{ active: gravityMode === 'normal' }"
          @click="toggleGravity"
        >
          {{ gravityMode === 'normal' ? '重力：正常' : '重力：失重漂浮' }}
        </button>
        <button type="button" class="ctrl-pill" @click="shakeAll">摇晃散落</button>
        <button type="button" class="ctrl-pill" @click="spawnRandom">随机投放 +1</button>
        <button type="button" class="ctrl-pill" @click="resetBodies">重置</button>
      </div>
      <div class="toolbar-right">
        <span class="chip-count">{{ bodies.length }} 个胶囊</span>
        <button
          type="button"
          class="ctrl-pill audio-btn"
          :class="{ active: audioOn }"
          @click="toggleAudio"
        >
          {{ audioOn ? '合成音效：开' : '合成音效：关' }}
        </button>
      </div>
    </div>

    <div
      ref="stageEl"
      class="physics-stage"
      @pointerdown="onStagePointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
      @pointerleave="onPointerUp"
    >
      <div class="stage-hint">拖拽并抛掷技术栈胶囊，或点击空白处生成新胶囊</div>

      <div
        v-for="b in bodies"
        :key="b.id"
        class="phys-pill"
        :class="{ grabbed: grabbedId === b.id }"
        :style="pillStyle(b)"
        @pointerdown.stop="onPillPointerDown($event, b.id)"
      >
        <span class="pill-dot" :style="{ background: b.color }"></span>
        <span>{{ b.label }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import {
  isSynthAudioEnabled,
  setSynthAudioEnabled,
  playChime,
  playClick,
  playCollision,
} from '@/utils/synthAudio'

interface Body {
  id: number
  label: string
  color: string
  x: number
  y: number
  vx: number
  vy: number
  r: number
  w: number
  h: number
  angle: number
  angVel: number
}

const TECH_SEED: Array<{ label: string; color: string }> = [
  { label: 'Java', color: '#e07a22' },
  { label: 'Spring Boot', color: '#4cb050' },
  { label: 'Vue 3', color: '#41b883' },
  { label: 'TypeScript', color: '#3178c6' },
  { label: 'Three.js', color: '#8b5cf6' },
  { label: 'AI Agent', color: '#0071e3' },
  { label: 'Skills', color: '#ec4899' },
  { label: 'MySQL', color: '#00758f' },
  { label: 'Docker', color: '#2496ed' },
  { label: 'Playwright', color: '#2eac6d' },
]

const rootEl = ref<HTMLElement | null>(null)
const stageEl = ref<HTMLElement | null>(null)
const bodies = ref<Body[]>([])
const gravityMode = ref<'normal' | 'zero'>('normal')
const grabbedId = ref<number | null>(null)
const audioOn = ref(isSynthAudioEnabled())

let nextId = 1
let width = 800
let height = 420
let rafId: number | null = null
let io: IntersectionObserver | null = null
let visible = true
let lastTime = 0
let dragOffsetX = 0
let dragOffsetY = 0
let lastPtrX = 0
let lastPtrY = 0
let ptrVx = 0
let ptrVy = 0

function makeBody(label: string, color: string, x: number, y: number): Body {
  const w = Math.max(88, Math.round(label.length * 9.8 + 42))
  const h = 40
  const r = Math.max(h * 0.62, w * 0.34)
  return {
    id: nextId++,
    label,
    color,
    x,
    y,
    vx: (Math.random() - 0.5) * 180,
    vy: -Math.random() * 60,
    r,
    w,
    h,
    angle: (Math.random() - 0.5) * 0.25,
    angVel: (Math.random() - 0.5) * 0.9,
  }
}

function measureStage() {
  if (!stageEl.value) return
  const rect = stageEl.value.getBoundingClientRect()
  if (rect.width > 0 && rect.height > 0) {
    width = rect.width
    height = rect.height
  }
}

function resetBodies() {
  measureStage()
  playClick()
  const cols = Math.max(3, Math.floor((width - 80) / 140))
  bodies.value = TECH_SEED.map((item, idx) => {
    const col = idx % cols
    const row = Math.floor(idx / cols)
    const x = 90 + col * ((width - 180) / Math.max(1, cols - 1)) + (Math.random() - 0.5) * 24
    const y = 70 + row * 72 + (Math.random() - 0.5) * 16
    return makeBody(item.label, item.color, Math.min(width - 70, Math.max(70, x)), y)
  })
}

function spawnAt(x: number, y: number) {
  if (bodies.value.length >= 24) {
    bodies.value.shift()
  }
  const pick = TECH_SEED[Math.floor(Math.random() * TECH_SEED.length)]
  const b = makeBody(pick.label, pick.color, x, y)
  b.vy = -120
  bodies.value.push(b)
  playChime()
}

function spawnRandom() {
  measureStage()
  spawnAt(80 + Math.random() * Math.max(60, width - 160), 70)
}

function shakeAll() {
  playClick()
  for (const b of bodies.value) {
    b.vx += (Math.random() - 0.5) * 640
    b.vy -= 260 + Math.random() * 280
    b.angVel += (Math.random() - 0.5) * 4.5
  }
}

function toggleGravity() {
  gravityMode.value = gravityMode.value === 'normal' ? 'zero' : 'normal'
  playClick()
  if (gravityMode.value === 'zero') {
    for (const b of bodies.value) {
      b.vy -= 80 + Math.random() * 90
      b.vx += (Math.random() - 0.5) * 120
    }
  }
}

function toggleAudio() {
  audioOn.value = !audioOn.value
  setSynthAudioEnabled(audioOn.value)
}

function stagePoint(e: PointerEvent) {
  const rect = stageEl.value?.getBoundingClientRect()
  if (!rect) return { x: 0, y: 0 }
  return { x: e.clientX - rect.left, y: e.clientY - rect.top }
}

function onStagePointerDown(e: PointerEvent) {
  if (e.target !== stageEl.value) return
  const pt = stagePoint(e)
  spawnAt(pt.x, pt.y)
}

function onPillPointerDown(e: PointerEvent, id: number) {
  const b = bodies.value.find((it) => it.id === id)
  if (!b) return
  const pt = stagePoint(e)
  grabbedId.value = id
  dragOffsetX = b.x - pt.x
  dragOffsetY = b.y - pt.y
  lastPtrX = pt.x
  lastPtrY = pt.y
  ptrVx = 0
  ptrVy = 0
  b.vx = 0
  b.vy = 0
  b.angVel = 0
  playClick()
  ;(e.currentTarget as HTMLElement)?.setPointerCapture?.(e.pointerId)
}

function onPointerMove(e: PointerEvent) {
  if (grabbedId.value === null) return
  const b = bodies.value.find((it) => it.id === grabbedId.value)
  if (!b) return
  const pt = stagePoint(e)
  ptrVx = (pt.x - lastPtrX) * 42
  ptrVy = (pt.y - lastPtrY) * 42
  lastPtrX = pt.x
  lastPtrY = pt.y
  b.x = Math.max(b.w / 2, Math.min(width - b.w / 2, pt.x + dragOffsetX))
  b.y = Math.max(b.h / 2, Math.min(height - b.h / 2, pt.y + dragOffsetY))
}

function onPointerUp() {
  if (grabbedId.value === null) return
  const b = bodies.value.find((it) => it.id === grabbedId.value)
  if (b) {
    b.vx = Math.max(-900, Math.min(900, ptrVx))
    b.vy = Math.max(-900, Math.min(900, ptrVy))
    b.angVel = (b.vx / 400) * 1.4
  }
  grabbedId.value = null
}

function stepPhysics(dt: number) {
  const list = bodies.value
  const gravity = gravityMode.value === 'normal' ? 760 : 0
  const restitution = gravityMode.value === 'normal' ? 0.56 : 0.88
  const airDamp = gravityMode.value === 'normal' ? 0.996 : 0.999

  for (const b of list) {
    if (b.id === grabbedId.value) continue
    b.vy += gravity * dt
    b.vx *= airDamp
    b.vy *= airDamp
    b.x += b.vx * dt
    b.y += b.vy * dt
    b.angle += b.angVel * dt
    b.angVel *= 0.97

    const halfW = b.w / 2
    const halfH = b.h / 2
    if (b.x - halfW < 8) {
      b.x = halfW + 8
      const impact = Math.abs(b.vx)
      b.vx = impact * restitution
      if (impact > 180) playCollision(impact / 700)
    } else if (b.x + halfW > width - 8) {
      b.x = width - halfW - 8
      const impact = Math.abs(b.vx)
      b.vx = -impact * restitution
      if (impact > 180) playCollision(impact / 700)
    }

    if (b.y - halfH < 8) {
      b.y = halfH + 8
      const impact = Math.abs(b.vy)
      b.vy = impact * restitution
      if (impact > 180) playCollision(impact / 700)
    } else if (b.y + halfH > height - 8) {
      b.y = height - halfH - 8
      const impact = Math.abs(b.vy)
      b.vy = -impact * restitution
      b.vx *= 0.96
      b.angVel *= 0.86
      if (gravityMode.value === 'normal' && Math.abs(b.vy) < 28) {
        b.vy = 0
        b.angle *= 0.85
      }
      if (impact > 160) playCollision(impact / 700)
    }
  }

  // Pairwise capsule-approx collision resolution
  for (let i = 0; i < list.length; i++) {
    for (let j = i + 1; j < list.length; j++) {
      const a = list[i]
      const b = list[j]
      const dx = b.x - a.x
      const dy = b.y - a.y
      const rx = (a.w + b.w) * 0.44
      const ry = (a.h + b.h) * 0.56
      const nxNorm = dx / rx
      const nyNorm = dy / ry
      const dSq = nxNorm * nxNorm + nyNorm * nyNorm
      if (dSq >= 1 || dSq === 0) continue

      const d = Math.sqrt(dSq)
      const nx = nxNorm / d
      const ny = nyNorm / d
      const overlap = (1 - d) * Math.min(rx, ry) * 0.55

      const aFixed = a.id === grabbedId.value
      const bFixed = b.id === grabbedId.value
      if (!aFixed && !bFixed) {
        a.x -= nx * overlap
        a.y -= ny * overlap
        b.x += nx * overlap
        b.y += ny * overlap
      } else if (!aFixed) {
        a.x -= nx * overlap * 2
        a.y -= ny * overlap * 2
      } else if (!bFixed) {
        b.x += nx * overlap * 2
        b.y += ny * overlap * 2
      }

      const rvx = b.vx - a.vx
      const rvy = b.vy - a.vy
      const velAlongNormal = rvx * nx + rvy * ny
      if (velAlongNormal > 0) continue
      const impulse = (-(1 + restitution) * velAlongNormal) / (aFixed || bFixed ? 1 : 2)
      if (!aFixed) {
        a.vx -= impulse * nx
        a.vy -= impulse * ny
        a.angVel -= impulse * 0.0025
      }
      if (!bFixed) {
        b.vx += impulse * nx
        b.vy += impulse * ny
        b.angVel += impulse * 0.0025
      }
      if (Math.abs(velAlongNormal) > 190) {
        playCollision(Math.abs(velAlongNormal) / 760)
      }
    }
  }
}

function pillStyle(b: Body) {
  return {
    width: `${b.w}px`,
    height: `${b.h}px`,
    transform: `translate3d(${(b.x - b.w / 2).toFixed(1)}px, ${(b.y - b.h / 2).toFixed(1)}px, 0) rotate(${b.angle.toFixed(3)}rad)`,
  }
}

function loop(now: number) {
  rafId = window.requestAnimationFrame(loop)
  if (!visible) {
    lastTime = now
    return
  }
  const dt = Math.min(0.032, Math.max(0.004, (now - lastTime) / 1000))
  lastTime = now
  stepPhysics(dt)
}

function onResize() {
  measureStage()
  for (const b of bodies.value) {
    b.x = Math.max(b.w / 2 + 8, Math.min(width - b.w / 2 - 8, b.x))
    b.y = Math.max(b.h / 2 + 8, Math.min(height - b.h / 2 - 8, b.y))
  }
}

onMounted(() => {
  resetBodies()
  window.addEventListener('resize', onResize)
  if (rootEl.value && typeof IntersectionObserver !== 'undefined') {
    io = new IntersectionObserver((entries) => {
      visible = entries.some((e) => e.isIntersecting)
    })
    io.observe(rootEl.value)
  }
  lastTime = performance.now()
  rafId = window.requestAnimationFrame(loop)
})

onBeforeUnmount(() => {
  if (rafId !== null) window.cancelAnimationFrame(rafId)
  io?.disconnect()
  window.removeEventListener('resize', onResize)
})
</script>

<style scoped>
.physics-lab {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.lab-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.toolbar-left,
.toolbar-right {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.ctrl-pill {
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid var(--glass-ring);
  background: var(--card-bg);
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

.chip-count {
  font-family: var(--font-mono);
  font-size: 12px;
  color: var(--text-muted);
  padding: 0 4px;
}

.physics-stage {
  position: relative;
  height: 440px;
  border-radius: 26px;
  overflow: hidden;
  background:
    radial-gradient(circle at 20% 20%, color-mix(in srgb, var(--accent-color) 10%, transparent), transparent 48%),
    radial-gradient(circle at 85% 75%, color-mix(in srgb, #a855f7 10%, transparent), transparent 52%),
    var(--bg-secondary);
  border: 1px solid var(--glass-ring);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.12);
  touch-action: none;
  user-select: none;
  cursor: crosshair;
}

.stage-hint {
  position: absolute;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  padding: 5px 14px;
  border-radius: 999px;
  font-size: 12px;
  color: var(--text-muted);
  background: var(--glass-bg);
  border: 1px solid var(--glass-ring);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  pointer-events: none;
  white-space: nowrap;
}

.phys-pill {
  position: absolute;
  top: 0;
  left: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  border-radius: 999px;
  background: var(--glass-bg-strong);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-highlight), 0 8px 22px rgba(15, 23, 42, 0.12);
  backdrop-filter: saturate(170%) blur(16px);
  -webkit-backdrop-filter: saturate(170%) blur(16px);
  color: var(--text-primary);
  font-family: var(--font-mono);
  font-size: 12.5px;
  font-weight: 600;
  cursor: grab;
  will-change: transform;
}

.phys-pill.grabbed {
  cursor: grabbing;
  z-index: 20;
  border-color: var(--accent-color);
  box-shadow: var(--glass-highlight), 0 16px 34px rgba(0, 113, 227, 0.24);
}

.pill-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

@media (max-width: 640px) {
  .physics-stage {
    height: 360px;
  }
  .stage-hint {
    font-size: 11px;
    max-width: calc(100% - 24px);
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
</style>
