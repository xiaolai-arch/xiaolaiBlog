<template><section ref="host" class="about-particle-stage"><canvas ref="canvas"></canvas><div class="about-stage-copy"><p>PROFILE / 001</p><h1>XIAOLAI</h1><span>从系统到交互，把工程做成可以被感知的体验。</span></div></section></template>
<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
const host = ref<HTMLElement | null>(null); const canvas = ref<HTMLCanvasElement | null>(null); let frame = 0; let cleanup: (() => void) | undefined
onMounted(() => {
  const el = host.value; const node = canvas.value; const ctx = node?.getContext('2d'); if (!el || !node || !ctx) return
  const particles = Array.from({ length: 720 }, () => ({ x: Math.random(), y: Math.random(), z: Math.random(), phase: Math.random() * Math.PI * 2, vx: 0, vy: 0 }))
  let width = 1; let height = 1; let visible = true; let mx = -9999; let my = -9999
  const resize = () => { const r = el.getBoundingClientRect(); width = r.width; height = r.height; const d = Math.min(devicePixelRatio, 2); node.width = width * d; node.height = height * d; node.style.width = `${width}px`; node.style.height = `${height}px`; ctx.setTransform(d, 0, 0, d, 0, 0) }
  const pointer = (event: PointerEvent) => { const r = el.getBoundingClientRect(); mx = event.clientX - r.left; my = event.clientY - r.top }
  const draw = (time: number) => { if (!visible) return; ctx.fillStyle = '#000'; ctx.fillRect(0, 0, width, height); particles.forEach((p) => { const x = p.x * width + Math.sin(time * .00025 + p.phase) * (8 + p.z * 30) + p.vx; const y = p.y * height + Math.cos(time * .0002 + p.phase) * (10 + p.z * 22) + p.vy; const dx = x - mx; const dy = y - my; const dist = Math.hypot(dx, dy); if (dist < 130 && dist > .1) { p.vx += dx / dist * .8; p.vy += dy / dist * .8 } p.vx *= .94; p.vy *= .94; ctx.fillStyle = `rgba(255,255,255,${.2 + p.z * .75})`; ctx.beginPath(); ctx.arc(x, y, .5 + p.z * 2.5, 0, Math.PI * 2); ctx.fill() }); frame = requestAnimationFrame(draw) }
  resize(); const ro = new ResizeObserver(resize); ro.observe(el); el.addEventListener('pointermove', pointer)
  const io = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; if (visible && !frame) frame = requestAnimationFrame(draw); if (!visible && frame) { cancelAnimationFrame(frame); frame = 0 } }, { threshold: .01 }); io.observe(el); frame = requestAnimationFrame(draw)
  cleanup = () => { if (frame) cancelAnimationFrame(frame); ro.disconnect(); io.disconnect(); el.removeEventListener('pointermove', pointer); ctx.clearRect(0, 0, node.width, node.height) }
})
onBeforeUnmount(() => cleanup?.())
</script>
<style scoped>
.about-particle-stage{position:relative;min-height:100vh;overflow:hidden;background:#000;color:#fff;display:grid;place-items:end start;padding:clamp(24px,6vw,88px)}canvas{position:absolute;inset:0;width:100%;height:100%}.about-stage-copy{position:relative;z-index:1;display:grid;gap:16px}.about-stage-copy p{font:11px 'IBM Plex Mono',monospace;letter-spacing:.1em;color:#9a9eb2}.about-stage-copy h1{font:400 clamp(110px,24vw,360px)/.82 'Space Grotesk',sans-serif;letter-spacing:-.1em;color:#fff!important}.about-stage-copy span{font-size:clamp(18px,2vw,28px);max-width:600px;line-height:1.3;color:#fff}
</style>
