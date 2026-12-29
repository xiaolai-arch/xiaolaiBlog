<template>
  <SpotlightCard
    to="/film"
    interactive
    padding="0"
    class="film-bento-card"
    aria-label="进入胶片图集页"
  >
    <div class="film-stage">
      <div class="film-sprockets top" aria-hidden="true">
        <i v-for="n in 9" :key="'t' + n"></i>
      </div>

      <div v-if="photos.length" class="film-stack">
        <div
          v-for="(p, i) in previewPhotos"
          :key="p.id ?? i"
          class="film-frame"
          :class="`pos-${i}`"
        >
          <img :src="p.url" :alt="p.title || p.originalName || '胶片照片'" loading="lazy" />
        </div>
      </div>
      <div v-else class="film-placeholder" aria-hidden="true">
        <span class="ph-ring"></span>
        <span class="ph-label">35MM FILM</span>
      </div>

      <div class="film-sprockets bottom" aria-hidden="true">
        <i v-for="n in 9" :key="'b' + n"></i>
      </div>
    </div>

    <div class="film-meta">
      <div>
        <p class="film-title">胶片图集</p>
        <p class="film-sub">{{ total > 0 ? `${total} 张影像 · 滚动式显影` : '滚动驱动沉浸式相册' }}</p>
      </div>
      <span class="film-go" aria-hidden="true">↗</span>
    </div>
  </SpotlightCard>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { galleryApi } from '@/api'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

interface FilmPhoto {
  id?: number
  url: string
  title?: string | null
  originalName?: string
}

const photos = ref<FilmPhoto[]>([])
const total = ref(0)

const previewPhotos = computed(() => photos.value.slice(0, 3))

onMounted(async () => {
  try {
    const res = await galleryApi.getImages({ page: 1, size: 6 })
    if (res.data?.code === 200) {
      photos.value = res.data.data?.list || []
      total.value = res.data.data?.total ?? photos.value.length
    }
  } catch {
    // Graceful placeholder fallback
  }
})
</script>

<style scoped>
.film-bento-card {
  height: 100%;
  min-height: 296px;
}

.film-stage {
  position: relative;
  flex: 1;
  min-height: 212px;
  padding: 26px 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: linear-gradient(155deg, #1b1b1f 0%, #26252c 55%, #161619 100%);
}

.film-sprockets {
  position: absolute;
  left: 14px;
  right: 14px;
  display: flex;
  justify-content: space-between;
  pointer-events: none;
  opacity: 0.28;
}

.film-sprockets.top {
  top: 10px;
}

.film-sprockets.bottom {
  bottom: 10px;
}

.film-sprockets i {
  width: 12px;
  height: 7px;
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.7);
}

.film-stack {
  position: relative;
  width: 100%;
  height: 164px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.film-frame {
  position: absolute;
  width: 124px;
  height: 152px;
  border-radius: 10px;
  padding: 5px 5px 14px;
  background: rgba(255, 255, 255, 0.94);
  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.42);
  transition: transform 460ms var(--ease-spring), opacity 320ms ease;
  overflow: hidden;
}

.film-frame img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 6px;
  display: block;
}

.film-frame.pos-0 {
  transform: translate3d(-44px, 6px, 0) rotate(-10deg) scale(0.92);
  z-index: 1;
}

.film-frame.pos-1 {
  transform: translate3d(0, -4px, 0) rotate(-1deg) scale(1);
  z-index: 3;
}

.film-frame.pos-2 {
  transform: translate3d(44px, 8px, 0) rotate(9deg) scale(0.92);
  z-index: 2;
}

.film-bento-card:hover .film-frame.pos-0 {
  transform: translate3d(-66px, 0, 0) rotate(-15deg) scale(0.95);
}

.film-bento-card:hover .film-frame.pos-1 {
  transform: translate3d(0, -10px, 0) rotate(0deg) scale(1.04);
}

.film-bento-card:hover .film-frame.pos-2 {
  transform: translate3d(66px, 2px, 0) rotate(14deg) scale(0.95);
}

.film-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  color: rgba(255, 255, 255, 0.65);
}

.ph-ring {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  border: 1.5px solid rgba(255, 255, 255, 0.35);
  box-shadow: inset 0 0 0 6px rgba(255, 255, 255, 0.08);
}

.ph-label {
  font-family: var(--font-mono);
  font-size: 11px;
  letter-spacing: 0.16em;
}

.film-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 20px 18px;
}

.film-title {
  font-size: 15.5px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.3;
}

.film-sub {
  margin-top: 2px;
  font-size: 12.5px;
  color: var(--text-muted);
}

.film-go {
  width: 30px;
  height: 30px;
  border-radius: 999px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  color: var(--text-secondary);
  background: var(--bg-primary);
  border: 1px solid var(--glass-ring);
  flex-shrink: 0;
  transition: transform 240ms var(--ease-spring), color 220ms ease, background-color 220ms ease;
}

.film-bento-card:hover .film-go {
  transform: translate(2px, -2px);
  color: var(--accent-color);
  background: var(--accent-soft);
}

@media (prefers-reduced-motion: reduce) {
  .film-frame {
    transition: none !important;
  }
  .film-bento-card:hover .film-frame.pos-0,
  .film-bento-card:hover .film-frame.pos-1,
  .film-bento-card:hover .film-frame.pos-2 {
    transform: none !important;
  }
}
</style>
