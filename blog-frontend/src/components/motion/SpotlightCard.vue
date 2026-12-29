<template>
  <component
    :is="resolvedTag"
    ref="cardEl"
    v-bind="linkAttrs"
    class="spotlight-card"
    :class="{ interactive, hovering }"
    :style="cardStyle"
    @pointermove="onPointerMove"
    @pointerenter="onPointerEnter"
    @pointerleave="onPointerLeave"
  >
    <span class="spotlight-glow" aria-hidden="true"></span>
    <span class="spotlight-edge" aria-hidden="true"></span>
    <div class="spotlight-inner" :style="{ padding }">
      <slot />
    </div>
  </component>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { RouterLink, type RouteLocationRaw } from 'vue-router'

const props = withDefaults(defineProps<{
  tag?: string
  to?: RouteLocationRaw
  href?: string
  target?: string
  rel?: string
  interactive?: boolean
  padding?: string
}>(), {
  tag: 'div',
  interactive: false,
  padding: '24px',
})

const cardEl = ref<HTMLElement | { $el?: HTMLElement } | null>(null)
const spotX = ref('50%')
const spotY = ref('50%')
const hovering = ref(false)

const resolvedTag = computed(() => {
  if (props.to) return RouterLink
  if (props.href) return 'a'
  return props.tag
})

const linkAttrs = computed(() => {
  if (props.to) return { to: props.to }
  if (props.href) return { href: props.href, target: props.target, rel: props.rel }
  return {}
})

const cardStyle = computed(() => ({
  '--spot-x': spotX.value,
  '--spot-y': spotY.value,
}))

function resolveEl(): HTMLElement | null {
  const val = cardEl.value
  if (!val) return null
  if (val instanceof HTMLElement) return val
  return val.$el instanceof HTMLElement ? val.$el : null
}

function onPointerEnter(e: PointerEvent) {
  if (e.pointerType !== 'mouse') return
  hovering.value = true
  onPointerMove(e)
}

function onPointerMove(e: PointerEvent) {
  if (e.pointerType !== 'mouse') return
  const el = resolveEl()
  if (!el) return
  const rect = el.getBoundingClientRect()
  spotX.value = `${Math.round(e.clientX - rect.left)}px`
  spotY.value = `${Math.round(e.clientY - rect.top)}px`
}

function onPointerLeave() {
  hovering.value = false
}
</script>

<style scoped>
.spotlight-card {
  position: relative;
  display: block;
  border-radius: var(--apple-radius-bento, 26px);
  background: var(--card-bg);
  border: 1px solid var(--glass-ring);
  box-shadow: var(--glass-highlight), var(--apple-shadow-rest);
  overflow: hidden;
  isolation: isolate;
  color: var(--text-primary);
  text-decoration: none;
  transition:
    transform 420ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1)),
    box-shadow 420ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1)),
    border-color 320ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1));
}

.spotlight-card.interactive {
  cursor: pointer;
}

.spotlight-card.interactive:hover {
  transform: translateY(-3px);
  border-color: var(--glass-spot-edge);
  box-shadow: var(--glass-highlight), var(--apple-shadow-hover);
}

.spotlight-card.interactive:active {
  transform: translateY(-1px) scale(0.992);
}

.spotlight-glow {
  position: absolute;
  inset: 0;
  pointer-events: none;
  z-index: 0;
  opacity: 0;
  background: radial-gradient(
    360px circle at var(--spot-x, 50%) var(--spot-y, 50%),
    var(--glass-spot, rgba(0, 113, 227, 0.1)),
    transparent 65%
  );
  transition: opacity 280ms ease;
}

.spotlight-edge {
  position: absolute;
  inset: 0;
  border-radius: inherit;
  padding: 1px;
  pointer-events: none;
  z-index: 1;
  opacity: 0;
  background: radial-gradient(
    260px circle at var(--spot-x, 50%) var(--spot-y, 50%),
    var(--glass-spot-edge, rgba(0, 113, 227, 0.24)),
    transparent 60%
  );
  mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  mask-composite: exclude;
  -webkit-mask: linear-gradient(#000 0 0) content-box, linear-gradient(#000 0 0);
  -webkit-mask-composite: xor;
  transition: opacity 280ms ease;
}

.spotlight-card.hovering .spotlight-glow,
.spotlight-card.hovering .spotlight-edge {
  opacity: 1;
}

.spotlight-inner {
  position: relative;
  z-index: 2;
  height: 100%;
  display: flex;
  flex-direction: column;
}

@media (prefers-reduced-motion: reduce) {
  .spotlight-card.interactive:hover,
  .spotlight-card.interactive:active {
    transform: none !important;
  }
  .spotlight-glow,
  .spotlight-edge {
    display: none;
  }
}
</style>
