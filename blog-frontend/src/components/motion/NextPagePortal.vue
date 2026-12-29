<template>
  <section class="next-portal" :class="{ charging }" :style="{ '--portal-charge': charge }" @click="navigate">
    <div class="portal-copy">
      <p class="portal-kicker">继续向下滚动查看更多信息</p>
      <strong>{{ next.label }}</strong>
    </div>
    <div class="portal-action">
      <span>下一页</span>
      <span class="portal-arrow">————→</span>
      <div class="portal-progress" aria-hidden="true"><i :style="{ transform: `scaleX(${charge})` }"></i></div>
    </div>
    <div class="portal-crosses" aria-hidden="true"><span>+</span><span>+</span><span>+</span><span>+</span></div>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const charge = ref(0)
const charging = ref(false)
let resetTimer: number | undefined
let lastWheel = 0

const links = [
  { path: '/', label: 'HOME' },
  { path: '/about', label: '关于我' },
  { path: '/projects', label: 'PROJECTS' },
  { path: '/archives', label: 'WRITING' },
]
const next = computed(() => {
  const index = links.findIndex((item) => item.path === route.path)
  return links[(index + 1 + links.length) % links.length]
})

function navigate() {
  if (charging.value) return
  charge.value = 1
  charging.value = true
  window.setTimeout(() => {
    router.push(next.value.path)
    window.setTimeout(() => {
      charging.value = false
      charge.value = 0
    }, 280)
  }, 180)
}

function beginCharge() {
  if (charging.value) return
  charge.value = Math.min(1, charge.value + 0.22)
  if (charge.value >= 1) navigate()
  window.clearTimeout(resetTimer)
  resetTimer = window.setTimeout(() => { charge.value = 0 }, 900)
}

function onWheel(event: WheelEvent) {
  if (event.deltaY <= 0 || Date.now() - lastWheel < 90) return
  if (window.scrollY + window.innerHeight < document.documentElement.scrollHeight - 12) return
  lastWheel = Date.now()
  beginCharge()
}

onMounted(() => window.addEventListener('wheel', onWheel, { passive: true }))
onBeforeUnmount(() => {
  window.removeEventListener('wheel', onWheel)
  window.clearTimeout(resetTimer)
})
</script>

<style scoped>
.next-portal {
  position: relative;
  min-height: 460px;
  padding: 44px clamp(24px, 6vw, 88px) 58px;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  overflow: hidden;
  color: #fff;
  background: #141519;
  cursor: pointer;
  isolation: isolate;
  transform-origin: 78% 18%;
  transition: transform .18s cubic-bezier(.22,1,.36,1), clip-path .18s cubic-bezier(.22,1,.36,1);
}
.next-portal.charging { transform: rotate(-1.6deg) skewX(-2deg) scale(1.03); clip-path: polygon(0 0,100% 4%,97% 100%,3% 97%); }
.next-portal::before {
  content: '';
  position: absolute;
  inset: -25% -10% 0 44%;
  background: linear-gradient(135deg, transparent 0 48%, #1a2ffb 48.4% 50%, transparent 50.4%);
  opacity: .32;
  transform: translateX(calc(var(--portal-charge, 0) * -8%));
  transition: transform .4s ease;
  z-index: -1;
}
.portal-copy { display: flex; flex-direction: column; gap: 24px; }
.portal-kicker, .portal-action { font: 11px/1.35 'IBM Plex Mono', monospace; letter-spacing: .09em; text-transform: uppercase; color: #9a9eb2; }
.portal-copy strong { font: 400 clamp(58px, 12vw, 180px)/.8 'Space Grotesk', sans-serif; letter-spacing: -.08em; }
.portal-action { min-width: 220px; color: #fff; display: grid; gap: 14px; justify-items: end; }
.portal-arrow { color: #fff; font-size: 14px; }
.portal-progress { width: min(260px, 30vw); height: 2px; background: rgba(255,255,255,.26); overflow: hidden; }
.portal-progress i { display:block; width:100%; height:100%; background:#1a2ffb; transform-origin:left center; transition: transform .25s ease; }
.portal-crosses { position:absolute; inset: auto 6% 22px; display:flex; justify-content:space-between; color:#fff; font:18px/1 Arial, sans-serif; }
.portal-crosses span { transition: transform .35s ease; }
.charging .portal-crosses span { transform: rotate(45deg); }
@media (max-width: 700px) {
  .next-portal { min-height: 360px; padding: 34px 20px 52px; display: block; }
  .portal-action { margin-top: 34px; justify-items: start; }
  .portal-progress { width: 100%; }
  .portal-copy strong { font-size: clamp(52px, 18vw, 110px); }
}
</style>
