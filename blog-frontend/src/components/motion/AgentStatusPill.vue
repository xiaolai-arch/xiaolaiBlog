<template>
  <router-link :to="to" class="agent-pill" :aria-label="`当前状态：${current.label}`">
    <span class="pulse-dot" :class="current.tone" aria-hidden="true"></span>
    <span class="pill-prefix">{{ current.prefix }}</span>
    <span class="pill-sep" aria-hidden="true">·</span>
    <Transition name="pill-swap" mode="out-in">
      <span :key="activeIndex" class="pill-label">{{ current.label }}</span>
    </Transition>
    <span class="pill-arrow" aria-hidden="true">↗</span>
  </router-link>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'

interface StatusItem {
  prefix: string
  label: string
  tone: 'blue' | 'green'
}

const props = withDefaults(defineProps<{
  to?: string
  items?: StatusItem[]
}>(), {
  to: '/about',
  items: () => [
    { prefix: 'BUILDING', label: 'AI Agent & Skills 开发中', tone: 'blue' },
    { prefix: 'LEARNING', label: 'Java 后端 → 全栈工程', tone: 'green' },
    { prefix: 'LAB', label: 'Three.js Shaders & Web Audio', tone: 'blue' },
  ],
})

const activeIndex = ref(0)
const current = computed(() => props.items[activeIndex.value] || props.items[0])
let timer: number | null = null

onMounted(() => {
  if (typeof window === 'undefined' || props.items.length < 2) return
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) return
  timer = window.setInterval(() => {
    activeIndex.value = (activeIndex.value + 1) % props.items.length
  }, 3600)
})

onBeforeUnmount(() => {
  if (timer !== null) window.clearInterval(timer)
})
</script>

<style scoped>
.agent-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 6px 14px 6px 11px;
  border-radius: 999px;
  background: var(--glass-bg);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-highlight), 0 6px 20px rgba(15, 23, 42, 0.05);
  backdrop-filter: saturate(180%) blur(18px);
  -webkit-backdrop-filter: saturate(180%) blur(18px);
  color: var(--text-secondary) !important;
  font-size: 12.5px;
  line-height: 1;
  text-decoration: none;
  max-width: 100%;
  transition:
    transform 260ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1)),
    border-color 260ms ease,
    background-color 260ms ease;
}

.agent-pill:hover {
  transform: translateY(-1px);
  border-color: var(--glass-spot-edge);
  background: var(--glass-bg-strong);
  color: var(--text-primary) !important;
}

.pulse-dot {
  position: relative;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
}

.pulse-dot.blue {
  background: var(--accent-color);
  box-shadow: 0 0 0 3px var(--accent-soft);
}

.pulse-dot.green {
  background: #34c759;
  box-shadow: 0 0 0 3px rgba(52, 199, 89, 0.18);
}

.pulse-dot::after {
  content: '';
  position: absolute;
  inset: -4px;
  border-radius: 50%;
  border: 1.5px solid currentColor;
  opacity: 0;
  animation: dotRipple 2.4s ease-out infinite;
}

.pulse-dot.blue::after {
  color: var(--accent-color);
}

.pulse-dot.green::after {
  color: #34c759;
}

@keyframes dotRipple {
  0% {
    transform: scale(0.7);
    opacity: 0.7;
  }
  100% {
    transform: scale(1.7);
    opacity: 0;
  }
}

.pill-prefix {
  font-family: var(--font-mono);
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--accent-color);
  flex-shrink: 0;
}

.pill-sep {
  color: var(--text-muted);
}

.pill-label {
  color: var(--text-primary);
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pill-arrow {
  color: var(--text-muted);
  font-size: 12px;
  transition: transform 220ms ease, color 220ms ease;
}

.agent-pill:hover .pill-arrow {
  transform: translate(2px, -1px);
  color: var(--accent-color);
}

.pill-swap-enter-active,
.pill-swap-leave-active {
  transition: opacity 220ms ease, transform 220ms ease;
}

.pill-swap-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.pill-swap-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

@media (prefers-reduced-motion: reduce) {
  .pulse-dot::after {
    animation: none !important;
  }
}
</style>
