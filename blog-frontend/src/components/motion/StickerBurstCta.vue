<template>
  <section class="sticker-cta" @pointermove="onPointerMove" @pointerleave="onPointerLeave">
    <div class="sticker-copy">
      <p>ACT 06 / MAKE IT REAL</p>
      <router-link to="/projects">Let's build something bold! <span>↗</span></router-link>
    </div>
    <span
      v-for="sticker in stickers"
      :key="sticker.text"
      class="sticker"
      :class="sticker.shape"
      :style="sticker.style"
    >
      <b>{{ sticker.text }}</b>
    </span>
  </section>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

// Positioned strictly in the top band (8%-24%) and bottom band (72%-84%) so zero stickers collide behind center text
const stickers = reactive([
  { text: '{}', shape: 'blue', style: { '--x': '7%', '--y': '16%', '--r': '-14deg', '--depth': '1.2' } },
  { text: '01', shape: 'orange', style: { '--x': '24%', '--y': '11%', '--r': '-8deg', '--depth': '0.8' } },
  { text: '↗', shape: 'white', style: { '--x': '48%', '--y': '9%', '--r': '9deg', '--depth': '1.0' } },
  { text: '◈', shape: 'cyan', style: { '--x': '68%', '--y': '12%', '--r': '-16deg', '--depth': '0.9' } },
  { text: '✦', shape: 'yellow', style: { '--x': '84%', '--y': '17%', '--r': '18deg', '--depth': '1.3' } },
  { text: '⚡', shape: 'pink', style: { '--x': '10%', '--y': '75%', '--r': '12deg', '--depth': '1.1' } },
  { text: '✳', shape: 'lime', style: { '--x': '28%', '--y': '79%', '--r': '-10deg', '--depth': '0.85' } },
  { text: '∿', shape: 'violet', style: { '--x': '50%', '--y': '80%', '--r': '12deg', '--depth': '1.15' } },
  { text: '→', shape: 'red', style: { '--x': '68%', '--y': '78%', '--r': '-12deg', '--depth': '0.95' } },
  { text: '◎', shape: 'mint', style: { '--x': '84%', '--y': '73%', '--r': '-18deg', '--depth': '1.25' } },
])

function onPointerMove(event: PointerEvent) {
  const target = event.currentTarget as HTMLElement
  const rect = target.getBoundingClientRect()
  target.style.setProperty('--mx', `${(event.clientX - rect.left) / rect.width - 0.5}`)
  target.style.setProperty('--my', `${(event.clientY - rect.top) / rect.height - 0.5}`)
}

function onPointerLeave(event: PointerEvent) {
  const target = event.currentTarget as HTMLElement
  target.style.setProperty('--mx', '0')
  target.style.setProperty('--my', '0')
}
</script>

<style scoped>
.sticker-cta {
  min-height: 82vh;
  padding: 150px clamp(20px, 5vw, 80px) 130px;
  position: relative;
  overflow: hidden;
  display: grid;
  place-items: center;
  background: #000;
  color: #fff;
  isolation: isolate;
}
.sticker-cta::before {
  content: '';
  position: absolute;
  inset: 18%;
  background: radial-gradient(circle, rgba(26, 47, 251, 0.42), transparent 64%);
  filter: blur(36px);
  z-index: -1;
  transform: translate(calc(var(--mx, 0) * 26px), calc(var(--my, 0) * 26px));
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
}
.sticker-copy {
  text-align: center;
  z-index: 2;
  display: grid;
  gap: 22px;
  max-width: 1100px;
}
.sticker-copy p {
  font: 11px 'IBM Plex Mono', monospace;
  letter-spacing: 0.12em;
  color: #9a9eb2;
}
.sticker-copy a {
  color: #fff !important;
  font: 400 clamp(44px, 6.8vw, 106px) / 0.96 'Space Grotesk', sans-serif;
  letter-spacing: -0.065em;
}
.sticker-copy span {
  color: #1a2ffb;
  transition: transform 0.25s cubic-bezier(0.22, 1, 0.36, 1);
  display: inline-block;
}
.sticker-copy a:hover span {
  transform: translate(12px, -12px);
}
.sticker {
  position: absolute;
  left: var(--x);
  top: var(--y);
  width: clamp(54px, 6.4vw, 98px);
  height: clamp(54px, 6.4vw, 98px);
  display: grid;
  place-items: center;
  border: 1px solid rgba(255, 255, 255, 0.55);
  border-radius: 22px;
  color: #111;
  font: 500 clamp(19px, 2.6vw, 36px) 'Space Grotesk', sans-serif;
  transform: rotate(var(--r)) translate(calc(var(--mx, 0) * var(--depth, 1) * -28px), calc(var(--my, 0) * var(--depth, 1) * -28px));
  box-shadow: 0 16px 46px rgba(26, 47, 251, 0.26);
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1);
  pointer-events: none;
}
.sticker.blue { background: #1a2ffb; color: #fff; }
.sticker.yellow { background: #f7e84b; }
.sticker.pink { background: #ff72b6; }
.sticker.mint { background: #5eead4; }
.sticker.white { background: #fff; }
.sticker.orange { background: #ff9848; }
.sticker.violet { background: #a98bff; color: #fff; }
.sticker.cyan { background: #62d7ff; }
.sticker.lime { background: #b8ef57; }
.sticker.red { background: #ff5b51; color: #fff; }

@media (max-width: 700px) {
  .sticker-cta { min-height: 68vh; padding-top: 130px; padding-bottom: 110px; }
  .sticker-copy { padding: 12px; }
  .sticker-copy a { font-size: clamp(38px, 11vw, 52px); line-height: 1.04; }
  .sticker { width: 48px; height: 48px; border-radius: 14px; font-size: 18px; }
}
</style>
