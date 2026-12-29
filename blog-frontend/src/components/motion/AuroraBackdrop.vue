<template>
  <div ref="rootEl" class="aurora-backdrop" :class="{ paused }" aria-hidden="true">
    <div class="aurora-orb orb-a"></div>
    <div class="aurora-orb orb-b"></div>
    <div class="aurora-orb orb-c"></div>
    <div class="aurora-grid"></div>
    <div class="aurora-grain"></div>
    <div class="aurora-fade"></div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'

const rootEl = ref<HTMLElement | null>(null)
const paused = ref(false)
let io: IntersectionObserver | null = null

onMounted(() => {
  if (!rootEl.value || typeof IntersectionObserver === 'undefined') return
  io = new IntersectionObserver(
    (entries) => {
      paused.value = !entries.some((e) => e.isIntersecting)
    },
    { threshold: 0.01 },
  )
  io.observe(rootEl.value)
})

onBeforeUnmount(() => {
  io?.disconnect()
  io = null
})
</script>

<style scoped>
.aurora-backdrop {
  position: absolute;
  inset: -40px 0 0 0;
  overflow: hidden;
  pointer-events: none;
  z-index: 0;
}

.aurora-orb {
  position: absolute;
  border-radius: 999px;
  filter: blur(72px);
  opacity: 0.56;
  will-change: transform;
  animation: auroraDrift 18s ease-in-out infinite alternate;
}

.aurora-backdrop.paused .aurora-orb {
  animation-play-state: paused;
}

.orb-a {
  width: 52vw;
  max-width: 680px;
  height: 360px;
  top: -120px;
  left: -8%;
  background: radial-gradient(circle at center, rgba(125, 179, 255, 0.58), rgba(191, 219, 254, 0) 70%);
}

.orb-b {
  width: 48vw;
  max-width: 620px;
  height: 340px;
  top: -80px;
  right: -6%;
  background: radial-gradient(circle at center, rgba(196, 181, 253, 0.52), rgba(245, 208, 254, 0) 70%);
  animation-delay: -6s;
  animation-duration: 22s;
}

.orb-c {
  width: 42vw;
  max-width: 520px;
  height: 280px;
  top: 40px;
  left: 30%;
  background: radial-gradient(circle at center, rgba(251, 207, 232, 0.42), rgba(254, 240, 248, 0) 70%);
  animation-delay: -11s;
  animation-duration: 25s;
}

[data-theme='dark'] .aurora-orb {
  opacity: 0.45;
}

[data-theme='dark'] .orb-a {
  background: radial-gradient(circle at center, rgba(41, 151, 255, 0.42), rgba(17, 24, 39, 0) 70%);
}

[data-theme='dark'] .orb-b {
  background: radial-gradient(circle at center, rgba(129, 140, 248, 0.36), rgba(30, 27, 75, 0) 70%);
}

[data-theme='dark'] .orb-c {
  background: radial-gradient(circle at center, rgba(192, 132, 252, 0.24), rgba(24, 24, 27, 0) 70%);
}

.aurora-grid {
  position: absolute;
  inset: 0;
  opacity: 0.26;
  background-image:
    linear-gradient(to right, rgba(15, 23, 42, 0.045) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(15, 23, 42, 0.045) 1px, transparent 1px);
  background-size: 56px 56px;
  mask-image: radial-gradient(ellipse 75% 70% at 50% 25%, #000 30%, transparent 100%);
  -webkit-mask-image: radial-gradient(ellipse 75% 70% at 50% 25%, #000 30%, transparent 100%);
}

[data-theme='dark'] .aurora-grid {
  opacity: 0.32;
  background-image:
    linear-gradient(to right, rgba(255, 255, 255, 0.05) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(255, 255, 255, 0.05) 1px, transparent 1px);
}

.aurora-grain {
  position: absolute;
  inset: 0;
  opacity: 0.35;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.88' numOctaves='2'/%3E%3CfeColorMatrix type='saturate' values='0'/%3E%3CfeComponentTransfer%3E%3CfeFuncA type='linear' slope='0.045'/%3E%3C/feComponentTransfer%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23n)'/%3E%3C/svg%3E");
}

.aurora-fade {
  position: absolute;
  inset: auto 0 0 0;
  height: 140px;
  background: linear-gradient(to bottom, transparent, var(--bg-primary));
}

@keyframes auroraDrift {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  50% {
    transform: translate3d(24px, 18px, 0) scale(1.06);
  }
  100% {
    transform: translate3d(-18px, 8px, 0) scale(0.98);
  }
}

@media (prefers-reduced-motion: reduce) {
  .aurora-orb {
    animation: none !important;
  }
}
</style>
