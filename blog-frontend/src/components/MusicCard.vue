<template>
  <SpotlightCard
    to="/music"
    interactive
    padding="0"
    class="music-bento-card"
    aria-label="进入音乐书架页"
  >
    <div class="music-stage">
      <div v-if="displaySongs.length" class="mini-shelf">
        <div
          v-for="(s, i) in displaySongs"
          :key="s.id ?? i"
          class="mini-book"
          :class="{ featured: i === featured }"
        >
          <img v-if="s.cover" :src="s.cover" :alt="s.title" loading="lazy" />
          <span v-else class="mini-fallback">{{ s.title.slice(0, 1) }}</span>
          <span v-if="i === featured" class="mini-eq" aria-hidden="true">
            <i v-for="n in 3" :key="n" :style="{ animationDelay: (n - 1) * 0.18 + 's' }"></i>
          </span>
        </div>
      </div>
      <div v-else class="music-empty">
        <span class="empty-disc" aria-hidden="true">♪</span>
      </div>

      <Transition v-if="displaySongs.length" name="songfade" mode="out-in">
        <div class="featured-song" :key="featured">
          <span class="f-title">{{ featuredSong.title }}</span>
          <span class="f-artist">{{ featuredSong.artist || '收藏曲目' }}</span>
        </div>
      </Transition>
    </div>

    <div class="music-meta">
      <div>
        <p class="music-title">音乐书架</p>
        <p class="music-sub">{{ songs.length ? `${songs.length} 首收藏 · 支持歌词面板` : '专辑书墙与播放体验' }}</p>
      </div>
      <span class="music-go" aria-hidden="true">↗</span>
    </div>
  </SpotlightCard>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

interface Song {
  id?: number
  title: string
  artist?: string
  cover?: string
}

const songs = ref<Song[]>([])
const featured = ref(0)

const displaySongs = computed(() => songs.value.slice(0, 6))
const featuredSong = computed(
  () => displaySongs.value[featured.value] || { title: '', artist: '' },
)

let timer: number | null = null

onMounted(async () => {
  try {
    const res = await fetch('/api/v1/music/list')
    const body = await res.json()
    if (body?.code === 200 && Array.isArray(body.data)) {
      songs.value = body.data.map((m: any) => ({
        id: m.id,
        title: m.title || '未命名',
        artist: m.artist || '',
        cover: m.coverUrl || '',
      }))
    }
  } catch {
    // Use empty visual fallback
  }
  if (!window.matchMedia('(prefers-reduced-motion: reduce)').matches && displaySongs.value.length > 1) {
    timer = window.setInterval(() => {
      featured.value = (featured.value + 1) % displaySongs.value.length
    }, 2200)
  }
})

onBeforeUnmount(() => {
  if (timer !== null) window.clearInterval(timer)
})
</script>

<style scoped>
.music-bento-card {
  height: 100%;
  min-height: 296px;
}

.music-stage {
  position: relative;
  flex: 1;
  min-height: 212px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 16px;
  padding: 22px 20px 16px;
  background: linear-gradient(160deg, color-mix(in srgb, var(--bg-secondary) 72%, var(--card-bg)), var(--bg-primary));
  border-bottom: 1px solid var(--glass-ring);
}

.mini-shelf {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 74px));
  justify-content: center;
  gap: 12px;
}

.mini-book {
  position: relative;
  aspect-ratio: 2 / 3;
  border-radius: 5px;
  overflow: hidden;
  background: var(--bg-secondary);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.14);
  opacity: 0.78;
  transition:
    opacity 460ms ease,
    transform 520ms var(--ease-spring),
    box-shadow 460ms ease;
}

[data-theme='dark'] .mini-book {
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.48);
}

.mini-book img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.mini-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 700;
  color: var(--text-muted);
}

.mini-book.featured {
  opacity: 1;
  transform: translateY(-6px) scale(1.06);
  box-shadow:
    0 0 0 2.5px var(--card-bg),
    0 10px 24px rgba(0, 113, 227, 0.22);
  z-index: 2;
}

.mini-eq {
  position: absolute;
  right: 4px;
  bottom: 4px;
  display: flex;
  align-items: flex-end;
  gap: 2px;
  height: 11px;
  padding: 2.5px 4px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.62);
  backdrop-filter: blur(4px);
}

.mini-eq i {
  width: 2px;
  border-radius: 1px;
  background: #60a5fa;
  animation: miniEq 0.9s ease-in-out infinite;
  height: 30%;
}

@keyframes miniEq {
  0%, 100% { height: 26%; }
  50% { height: 100%; }
}

.music-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 140px;
}

.empty-disc {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 26px;
  color: var(--accent-color);
  background: var(--accent-soft);
  border: 1px solid var(--glass-spot-edge);
}

.featured-song {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 8px;
  min-height: 22px;
  text-align: center;
}

.f-title {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 62%;
}

.f-artist {
  font-size: 12px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.songfade-enter-active,
.songfade-leave-active {
  transition: opacity 320ms ease, transform 320ms ease;
}

.songfade-enter-from {
  opacity: 0;
  transform: translateY(4px);
}

.songfade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}

.music-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 16px 20px 18px;
}

.music-title {
  font-size: 15.5px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.3;
}

.music-sub {
  margin-top: 2px;
  font-size: 12.5px;
  color: var(--text-muted);
}

.music-go {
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

.music-bento-card:hover .music-go {
  transform: translate(2px, -2px);
  color: var(--accent-color);
  background: var(--accent-soft);
}

@media (prefers-reduced-motion: reduce) {
  .mini-book,
  .mini-eq i {
    transition: none !important;
    animation: none !important;
  }
}
</style>
