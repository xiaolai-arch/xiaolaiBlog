<template><section ref="host" class="blue-sea"><canvas ref="canvas"></canvas><div><p>LET'S WORK TOGETHER!</p><router-link to="/projects">探索精选作品 ↗</router-link></div></section></template>
<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
const host = ref<HTMLElement|null>(null); const canvas = ref<HTMLCanvasElement|null>(null); let frame = 0; let cleanup: (() => void) | undefined
onMounted(() => {
  const el = host.value; const node = canvas.value; const ctx = node?.getContext('2d'); if (!el || !node || !ctx) return
  const pts = Array.from({ length: 1200 }, () => ({ x: Math.random(), y: Math.random(), phase: Math.random() * 6.28, vx: 0, vy: 0 })); let width = 1; let height = 1; let visible = true; let mx = -9999; let my = -9999
  const resize = () => { const r = el.getBoundingClientRect(); width = r.width; height = r.height; const d = Math.min(devicePixelRatio, 2); node.width = width * d; node.height = height * d; node.style.width = `${width}px`; node.style.height = `${height}px`; ctx.setTransform(d, 0, 0, d, 0, 0) }
  const pointer = (event: PointerEvent) => { const r = el.getBoundingClientRect(); mx = event.clientX - r.left; my = event.clientY - r.top }
  const draw = (time: number) => { if (!visible) return; ctx.fillStyle = '#1a2ffb'; ctx.fillRect(0, 0, width, height); pts.forEach((p) => { const baseX = p.x * width; const baseY = p.y * height + Math.sin(time * .001 + p.phase) * 8; const dx = baseX + p.vx - mx; const dy = baseY + p.vy - my; const dist = Math.hypot(dx, dy); if (dist < 160 && dist > .1) { const force = (1 - dist / 160) * 2.6; p.vx += dx / dist * force; p.vy += dy / dist * force } p.vx *= .93; p.vy *= .93; const x = baseX + p.vx; const y = baseY + p.vy; const hole = ((x - width * .5) / (width * .23)) ** 2 + ((y - height * .5) / (height * .17)) ** 2; if (hole < 1) return; ctx.fillStyle = `rgba(255,255,255,${.28 + (p.x + p.y) * .34})`; ctx.beginPath(); ctx.arc(x, y, 1 + (p.x * 1.4), 0, Math.PI * 2); ctx.fill() }); frame = requestAnimationFrame(draw) }
  resize(); const ro = new ResizeObserver(resize); ro.observe(el); el.addEventListener('pointermove', pointer)
  const io = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; if (visible && !frame) frame = requestAnimationFrame(draw); if (!visible && frame) { cancelAnimationFrame(frame); frame = 0 } }, { threshold: .01 }); io.observe(el); frame = requestAnimationFrame(draw)
  cleanup = () => { if (frame) cancelAnimationFrame(frame); ro.disconnect(); io.disconnect(); el.removeEventListener('pointermove', pointer); ctx.clearRect(0, 0, node.width, node.height) }
})
onBeforeUnmount(() => cleanup?.())
</script>
<style scoped>
.blue-sea{position:relative;min-height:80vh;overflow:hidden;background:#1a2ffb;color:#fff;display:grid;place-items:center;text-align:center}.blue-sea canvas{position:absolute;inset:0;width:100%;height:100%}.blue-sea>div{position:relative;z-index:1;display:grid;gap:18px}.blue-sea p{font:400 clamp(34px,6vw,90px)/.9 'Space Grotesk',sans-serif;letter-spacing:-.08em}.blue-sea a{justify-self:center;color:#000!important;background:#fff;border-radius:999px;padding:14px 20px;font:11px 'IBM Plex Mono',monospace;letter-spacing:.08em}
</style>
