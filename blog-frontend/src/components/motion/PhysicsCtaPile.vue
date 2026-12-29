<template>
  <div ref="host" class="physics-pile"><canvas ref="canvas"></canvas><div class="pile-copy"><span>LET'S WORK TOGETHER!</span><router-link to="/about">START A CONVERSATION ↗</router-link></div></div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
const host = ref<HTMLElement | null>(null)
const canvas = ref<HTMLCanvasElement | null>(null)
let frame = 0; let cleanup: (() => void) | undefined

onMounted(() => {
  const el = host.value; const node = canvas.value; const context = node?.getContext('2d')
  if (!el || !node || !context) return
  const ctx = context
  type Body = { x: number; y: number; vx: number; vy: number; r: number; color: string; kind: number; angle: number; spin: number }
  const bodies: Body[] = Array.from({ length: 64 }, (_, i) => ({ x: 0, y: 0, vx: (Math.random() - .5) * 1.2, vy: Math.random() * .4, r: 10 + Math.random() * 20, color: ['#1a2ffb', '#ff5b51', '#5eead4', '#111111', '#ffffff', '#f7e84b', '#a98bff'][i % 7], kind: i % 5, angle: Math.random() * Math.PI, spin: (Math.random() - .5) * .04 }))
  let width = 1; let height = 1; let mouseX = -9999; let mouseY = -9999; let visible = true
  const resize = () => { const rect = el.getBoundingClientRect(); width = rect.width; height = rect.height; const d = Math.min(window.devicePixelRatio, 2); node.width = width * d; node.height = height * d; node.style.width = `${width}px`; node.style.height = `${height}px`; ctx.setTransform(d, 0, 0, d, 0, 0); bodies.forEach((body, i) => { if (!body.x) { body.x = (i / bodies.length) * width; body.y = height * (.12 + Math.random() * .35) } }) }
  const pointer = (event: PointerEvent) => { const rect = el.getBoundingClientRect(); mouseX = event.clientX - rect.left; mouseY = event.clientY - rect.top }
  const leave = () => { mouseX = -9999; mouseY = -9999 }
  function collide(a: Body, b: Body) { const dx = b.x - a.x; const dy = b.y - a.y; const dist = Math.hypot(dx, dy) || .001; const min = a.r + b.r; if (dist >= min) return; const nx = dx / dist; const ny = dy / dist; const overlap = (min - dist) * .5; a.x -= nx * overlap; a.y -= ny * overlap; b.x += nx * overlap; b.y += ny * overlap; const impulse = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny; if (impulse < 0) { a.vx += impulse * nx; a.vy += impulse * ny; b.vx -= impulse * nx; b.vy -= impulse * ny } }
  function drawBody(body: Body) { ctx.save(); ctx.translate(body.x, body.y); ctx.rotate(body.angle); ctx.fillStyle = body.color; ctx.strokeStyle = body.color; ctx.lineWidth = 2; ctx.beginPath(); if (body.kind === 0) { ctx.arc(0, 0, body.r, 0, Math.PI * 2); ctx.fill() } else if (body.kind === 1) { ctx.rect(-body.r, -body.r, body.r * 2, body.r * 2); ctx.stroke() } else if (body.kind === 2) { ctx.moveTo(0, -body.r * 1.2); ctx.lineTo(body.r * 1.25, 0); ctx.lineTo(0, body.r * 1.2); ctx.lineTo(-body.r * 1.25, 0); ctx.closePath(); ctx.fill() } else if (body.kind === 3) { ctx.roundRect(-body.r * 1.4, -body.r * .55, body.r * 2.8, body.r * 1.1, body.r * .55); ctx.fill() } else { ctx.arc(0, 0, body.r * .8, 0, Math.PI * 2); ctx.stroke() } ctx.restore() }
  const draw = () => { if (!visible) return; ctx.clearRect(0, 0, width, height); bodies.forEach((body) => { body.vy += .18; body.x += body.vx; body.y += body.vy; body.angle += body.spin; if (body.x < body.r) { body.x = body.r; body.vx = Math.abs(body.vx) * .8 } if (body.x > width - body.r) { body.x = width - body.r; body.vx = -Math.abs(body.vx) * .8 } if (body.y > height - body.r - 10) { body.y = height - body.r - 10; body.vy *= -.42; body.vx *= .985 } const dx = body.x - mouseX; const dy = body.y - mouseY; const dist = Math.hypot(dx, dy); if (dist < 150 && dist > .1) { const force = (1 - dist / 150) * 2.8; body.vx += dx / dist * force; body.vy += dy / dist * force } }); for (let i = 0; i < bodies.length; i += 1) for (let j = i + 1; j < bodies.length; j += 1) collide(bodies[i], bodies[j]); bodies.forEach(drawBody); frame = requestAnimationFrame(draw) }
  resize(); const ro = new ResizeObserver(resize); ro.observe(el); el.addEventListener('pointermove', pointer); el.addEventListener('pointerleave', leave)
  const io = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; if (visible && !frame) frame = requestAnimationFrame(draw); if (!visible && frame) { cancelAnimationFrame(frame); frame = 0 } }, { threshold: .02 }); io.observe(el); frame = requestAnimationFrame(draw)
  cleanup = () => { if (frame) cancelAnimationFrame(frame); ro.disconnect(); io.disconnect(); el.removeEventListener('pointermove', pointer); el.removeEventListener('pointerleave', leave); ctx.clearRect(0, 0, node.width, node.height) }
})
onBeforeUnmount(() => cleanup?.())
</script>

<style scoped>
.physics-pile{position:relative;min-height:520px;overflow:hidden;background:#f0f1fa;border-top:1px solid rgba(0,0,0,.1)}canvas{position:absolute;inset:0;width:100%;height:100%}.pile-copy{position:absolute;inset:0;display:grid;place-content:center;justify-items:center;gap:16px;pointer-events:none;color:#000}.pile-copy span{font:400 clamp(34px,6vw,84px)/.9 'Space Grotesk',sans-serif;letter-spacing:-.07em;text-align:center}.pile-copy a{pointer-events:auto;color:#000!important;background:#fff;border-radius:999px;padding:14px 20px;font:11px 'IBM Plex Mono',monospace;letter-spacing:.08em}
</style>
