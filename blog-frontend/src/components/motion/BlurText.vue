<template>
  <component :is="as" class="blur-text" :class="as === 'span' ? 'is-inline' : 'is-block'" :aria-label="text">
    <span
      v-for="(seg, idx) in segments"
      :key="idx"
      class="blur-seg"
      :class="{ ready: started }"
      :style="{ transitionDelay: `${delay + idx * stepMs}ms` }"
      aria-hidden="true"
    >{{ seg === ' ' ? '\u00A0' : seg }}</span>
  </component>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onBeforeUnmount } from 'vue'

const props = withDefaults(defineProps<{
  text: string
  delay?: number
  stepMs?: number
  as?: 'h1' | 'h2' | 'p' | 'span'
}>(), {
  delay: 0,
  stepMs: 42,
  as: 'span',
})

const segments = computed(() => Array.from(props.text))
const started = ref(false)
let rafId: number | null = null

onMounted(() => {
  if (typeof window === 'undefined') {
    started.value = true
    return
  }
  if (window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) {
    started.value = true
    return
  }
  rafId = window.requestAnimationFrame(() => {
    rafId = window.requestAnimationFrame(() => {
      started.value = true
      rafId = null
    })
  })
})

onBeforeUnmount(() => {
  if (rafId !== null) window.cancelAnimationFrame(rafId)
})
</script>

<style scoped>
.blur-text.is-block {
  display: block;
}

.blur-text.is-inline {
  display: inline-block;
}

.blur-seg {
  display: inline-block;
  opacity: 0;
  filter: blur(8px);
  transform: translate3d(0, 10px, 0);
  transition:
    opacity 520ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1)),
    filter 520ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1)),
    transform 520ms var(--ease-spring, cubic-bezier(0.22, 1, 0.36, 1));
  will-change: opacity, filter, transform;
}

.blur-seg.ready {
  opacity: 1;
  filter: blur(0);
  transform: translate3d(0, 0, 0);
}

@media (prefers-reduced-motion: reduce) {
  .blur-seg {
    opacity: 1 !important;
    filter: none !important;
    transform: none !important;
    transition: none !important;
  }
}
</style>
