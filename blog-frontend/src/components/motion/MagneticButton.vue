<template>
  <span
    ref="wrapEl"
    class="magnetic-wrap"
    :style="transformStyle"
    @pointermove="onMove"
    @pointerleave="onLeave"
  >
    <slot />
  </span>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'

const props = withDefaults(defineProps<{
  strength?: number
}>(), {
  strength: 0.22,
})

const wrapEl = ref<HTMLElement | null>(null)
const tx = ref(0)
const ty = ref(0)
const enabled = ref(false)

onMounted(() => {
  if (typeof window === 'undefined') return
  const fine = window.matchMedia?.('(pointer: fine)').matches
  const reduced = window.matchMedia?.('(prefers-reduced-motion: reduce)').matches
  enabled.value = Boolean(fine && !reduced)
})

const transformStyle = computed(() => ({
  transform: `translate3d(${tx.value.toFixed(2)}px, ${ty.value.toFixed(2)}px, 0)`,
}))

function onMove(e: PointerEvent) {
  if (!enabled.value || e.pointerType !== 'mouse' || !wrapEl.value) return
  const rect = wrapEl.value.getBoundingClientRect()
  const dx = e.clientX - (rect.left + rect.width / 2)
  const dy = e.clientY - (rect.top + rect.height / 2)
  tx.value = Math.max(-10, Math.min(10, dx * props.strength))
  ty.value = Math.max(-8, Math.min(8, dy * props.strength))
}

function onLeave() {
  tx.value = 0
  ty.value = 0
}
</script>

<style scoped>
.magnetic-wrap {
  display: inline-flex;
  transition: transform 340ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1));
  will-change: transform;
}

@media (prefers-reduced-motion: reduce) {
  .magnetic-wrap {
    transform: none !important;
    transition: none !important;
  }
}
</style>
