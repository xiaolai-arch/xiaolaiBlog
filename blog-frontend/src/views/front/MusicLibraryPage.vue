<template>
  <div class="ml-page apple-surface" :data-theme="themeStore.isDark ? 'dark' : 'light'">
    <!-- 统一液态玻璃顶栏 -->
    <header class="ml-top-wrap">
      <div class="ml-top glass-panel">
        <router-link to="/" class="ml-back">← 回首页</router-link>
        <span class="ml-brand">音乐书架</span>
        <button
          type="button"
          class="ml-theme-btn"
          :aria-label="themeStore.isDark ? '切换为浅色模式' : '切换为深色模式'"
          @click="themeStore.toggle()"
        >
          <el-icon><component :is="themeStore.isDark ? 'Sunny' : 'Moon'" /></el-icon>
        </button>
      </div>
    </header>

    <div class="ml-shelf-wrap">
      <div class="ml-head">
        <div>
          <span class="editorial-kicker">Audio Library</span>
          <div class="ml-head-row">
            <h1 class="ml-title">我喜欢的音乐</h1>
            <span class="editorial-pill">{{ songs.length }} 首</span>
          </div>
        </div>
      </div>

      <div v-if="loading" class="ml-empty">加载中…</div>
      <div v-else-if="!songs.length" class="ml-empty apple-state-card">
        <p>书架还是空的</p>
        <p class="sub">后台「音乐」里上传后展示在这里</p>
      </div>
      <div v-else class="ml-shelf">
        <button
          v-for="(s, i) in songs"
          :key="s.id ?? i"
          type="button"
          class="ml-book"
          :class="{ playing: i === current && barLifted }"
          :aria-label="`播放 ${s.title}`"
          @click="playAt(i)"
        >
          <div class="ml-cover">
            <img v-if="s.cover" :src="s.cover" :alt="s.title" loading="lazy" />
            <span v-else class="ml-cover-fallback">{{ s.title.slice(0, 1) }}</span>
            <span v-if="i === current && barLifted" class="ml-playing-badge" :class="{ paused: !playing }">
              <i v-for="n in 3" :key="n" :style="{ animationDelay: (n - 1) * 0.18 + 's' }"></i>
            </span>
          </div>
          <div class="ml-meta">
            <p class="ml-book-title">{{ s.title }}</p>
            <p class="ml-book-artist">{{ s.artist || '未知歌手' }}</p>
            <p class="ml-book-extra">{{ fmt(s.duration) }}</p>
          </div>
        </button>
      </div>
    </div>

    <!-- 液态玻璃歌词抽屉 -->
    <Transition name="lyrics-slide">
      <aside v-if="showLyrics && songs.length" class="ml-lyrics-drawer glass-panel" aria-label="歌词面板">
        <div class="lyrics-head">
          <div class="lyrics-song">
            <strong>{{ cur.title }}</strong>
            <span>{{ cur.artist || '未知歌手' }}</span>
          </div>
          <button type="button" class="lyrics-close" aria-label="收起歌词" @click="showLyrics = false">×</button>
        </div>
        <div ref="lyricsBodyEl" class="lyrics-body">
          <template v-if="parsedLyrics.isLrc">
            <p
              v-for="(line, idx) in parsedLyrics.lines"
              :key="idx"
              class="lyric-line"
              :class="{ active: idx === activeLyricIndex }"
              @click="seekTo(line.time)"
            >
              {{ line.text || '···' }}
            </p>
          </template>
          <pre v-else-if="parsedLyrics.plain" class="lyric-plain">{{ parsedLyrics.plain }}</pre>
          <p v-else class="lyric-empty">当前曲目暂无歌词。</p>
        </div>
      </aside>
    </Transition>

    <!-- 底部悬浮液态玻璃播放条 -->
    <div v-if="songs.length" class="ml-bar glass-panel" :class="{ lifted: barLifted }">
      <img v-if="cur.cover" class="ml-bar-cover" :src="cur.cover" alt="" />
      <div v-else class="ml-bar-cover ml-bar-cover-empty">♪</div>
      <div class="ml-bar-info">
        <p class="ml-bar-title">{{ cur.title }}</p>
        <p class="ml-bar-artist">{{ cur.artist || '未知歌手' }}</p>
      </div>
      <button type="button" class="ml-ctrl" aria-label="上一首" :disabled="songs.length < 2" @click="skip(-1)">‹</button>
      <button type="button" class="ml-play" :aria-label="playing ? '暂停' : '播放'" @click="togglePlay">
        <svg v-if="!playing" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
          <path d="M8 5.14v13.72c0 .8.87 1.3 1.56.9l11-6.86a1.05 1.05 0 0 0 0-1.8l-11-6.86A1.05 1.05 0 0 0 8 5.14Z" />
        </svg>
        <svg v-else viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
          <rect x="6" y="4" width="4" height="16" rx="1.4" />
          <rect x="14" y="4" width="4" height="16" rx="1.4" />
        </svg>
      </button>
      <button type="button" class="ml-ctrl" aria-label="下一首" :disabled="songs.length < 2" @click="skip(1)">›</button>
      <span class="ml-time">{{ fmt(curTime) }}</span>
      <div class="ml-progress" ref="progressEl" @click="seek">
        <div class="ml-p-fill" :style="{ width: pct + '%' }"></div>
      </div>
      <span class="ml-time">{{ fmt(curDuration || cur.duration) }}</span>
      <button
        type="button"
        class="ml-lyric-btn"
        :class="{ active: showLyrics }"
        aria-label="切换歌词"
        @click="showLyrics = !showLyrics"
      >
        词
      </button>
    </div>

    <audio ref="audioEl" preload="none" @loadedmetadata="onMeta" @ended="onEnded"></audio>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { useThemeStore } from '@/stores/theme'
import '@/assets/styles/apple-front.scss'

interface Song {
  id?: number
  title: string
  artist?: string
  album?: string
  audio: string
  cover?: string
  lyrics?: string
  duration?: number
}

interface LrcLine {
  time: number
  text: string
}

const themeStore = useThemeStore()
const songs = ref<Song[]>([])
const loading = ref(true)
const current = ref(0)
const playing = ref(false)
const curTime = ref(0)
const curDuration = ref(0)
const barLifted = ref(false)
const showLyrics = ref(false)
const audioEl = ref<HTMLAudioElement | null>(null)
const progressEl = ref<HTMLElement | null>(null)
const lyricsBodyEl = ref<HTMLElement | null>(null)

const cur = computed<Song>(() => songs.value[current.value] || { title: '', artist: '', audio: '', duration: 0 })
const pct = computed(() => (curDuration.value > 0 ? Math.min(100, (curTime.value / curDuration.value) * 100) : 0))

const parsedLyrics = computed<{ isLrc: boolean; lines: LrcLine[]; plain: string }>(() => {
  const raw = (cur.value.lyrics || '').trim()
  if (!raw) return { isLrc: false, lines: [], plain: '' }
  const lrcRe = /\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?\]/g
  const lines: LrcLine[] = []
  for (const row of raw.split(/\r?\n/)) {
    const matches = [...row.matchAll(lrcRe)]
    if (!matches.length) continue
    const text = row.replace(lrcRe, '').trim()
    for (const m of matches) {
      const min = Number(m[1])
      const sec = Number(m[2])
      const frac = m[3] ? Number(m[3].padEnd(3, '0')) / 1000 : 0
      lines.push({ time: min * 60 + sec + frac, text })
    }
  }
  if (lines.length) {
    lines.sort((a, b) => a.time - b.time)
    return { isLrc: true, lines, plain: '' }
  }
  return { isLrc: false, lines: [], plain: raw }
})

const activeLyricIndex = computed(() => {
  if (!parsedLyrics.value.isLrc) return -1
  const list = parsedLyrics.value.lines
  let idx = 0
  for (let i = 0; i < list.length; i++) {
    if (list[i].time <= curTime.value + 0.15) idx = i
    else break
  }
  return idx
})

watch(activeLyricIndex, (idx) => {
  if (!showLyrics.value || idx < 0 || !lyricsBodyEl.value) return
  const el = lyricsBodyEl.value.querySelectorAll<HTMLElement>('.lyric-line')[idx]
  el?.scrollIntoView({ behavior: 'smooth', block: 'center' })
})

function fmt(s?: number) {
  if (!s || !isFinite(s) || s < 0) s = 0
  const m = Math.floor(s / 60)
  const sec = Math.floor(s % 60)
  return `${m}:${sec.toString().padStart(2, '0')}`
}

function loadSong(i: number, autoplay: boolean) {
  const a = audioEl.value
  if (!a || !songs.value.length) return
  current.value = ((i % songs.value.length) + songs.value.length) % songs.value.length
  curTime.value = 0
  curDuration.value = cur.value.duration || 0
  a.src = cur.value.audio
  if (autoplay) {
    a.play().then(() => (playing.value = true)).catch(() => (playing.value = false))
    barLifted.value = true
  }
}

function playAt(i: number) {
  if (i === current.value && audioEl.value?.src) {
    void togglePlay()
    return
  }
  loadSong(i, true)
}

async function togglePlay() {
  const a = audioEl.value
  if (!a || !a.src) {
    loadSong(current.value, true)
    return
  }
  if (a.paused) {
    try {
      await a.play()
      playing.value = true
      barLifted.value = true
    } catch {
      playing.value = false
    }
  } else {
    a.pause()
    playing.value = false
  }
}

function skip(dir: 1 | -1) {
  loadSong(current.value + dir, playing.value || !!audioEl.value?.src)
}

function onMeta() {
  const d = audioEl.value?.duration
  if (d && isFinite(d)) curDuration.value = d
}

function onEnded() {
  playing.value = false
  loadSong(current.value + 1, true)
}

function seek(e: MouseEvent) {
  const el = progressEl.value
  const a = audioEl.value
  if (!el || !a || curDuration.value <= 0) return
  const rect = el.getBoundingClientRect()
  const ratio = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width))
  a.currentTime = ratio * curDuration.value
  curTime.value = ratio * curDuration.value
}

function seekTo(sec: number) {
  const a = audioEl.value
  if (!a || !a.src) return
  a.currentTime = sec
  curTime.value = sec
}

let rafId: number | null = null
function frame() {
  rafId = requestAnimationFrame(frame)
  const a = audioEl.value
  if (a && !a.paused) curTime.value = a.currentTime
}

onMounted(async () => {
  try {
    const res = await fetch('/api/v1/music/list')
    const body = await res.json()
    if (body?.code === 200 && Array.isArray(body.data)) {
      songs.value = body.data.map((m: any) => ({
        id: m.id,
        title: m.title || '未命名',
        artist: m.artist || '',
        album: m.album || '',
        audio: m.audioUrl,
        cover: m.coverUrl || '',
        lyrics: m.lyrics || '',
        duration: m.duration || 0,
      }))
    }
  } catch {
    // Ignore
  }
  loading.value = false
  loadSong(0, false)
  rafId = requestAnimationFrame(frame)
})

onBeforeUnmount(() => {
  if (rafId !== null) cancelAnimationFrame(rafId)
  audioEl.value?.pause()
})
</script>

<style scoped>
.ml-page {
  min-height: 100vh;
  padding: 0 24px 160px;
}

.ml-top-wrap {
  position: sticky;
  top: 0;
  z-index: 25;
  padding-top: 12px;
}

.ml-top {
  max-width: 1140px;
  height: 54px;
  margin: 0 auto;
  padding: 0 18px;
  border-radius: 999px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.ml-back {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--text-secondary) !important;
}

.ml-back:hover {
  color: var(--accent-color) !important;
}

.ml-brand {
  font-family: var(--font-mono);
  font-size: 12.5px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: var(--text-primary);
}

.ml-theme-btn {
  width: 34px;
  height: 34px;
  border-radius: 999px;
  border: 0;
  background: transparent;
  color: var(--text-secondary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.ml-theme-btn:hover {
  color: var(--text-primary);
  background: color-mix(in srgb, var(--text-primary) 6%, transparent);
}

.ml-shelf-wrap {
  max-width: 1080px;
  margin: 0 auto;
}

.ml-head {
  padding: 44px 0 36px;
}

.ml-head-row {
  margin-top: 6px;
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.ml-title {
  font-size: clamp(28px, 4vw, 38px);
  font-weight: 600;
}

.ml-shelf {
  display: grid;
  grid-template-columns: repeat(4, 152px);
  justify-content: space-between;
  row-gap: 120px;
  padding-top: 8px;
}

@media (min-width: 1024px) {
  .ml-shelf {
    grid-template-columns: repeat(5, 160px);
  }
}

.ml-book {
  position: relative;
  border: none;
  background: transparent;
  padding: 0;
  cursor: pointer;
  aspect-ratio: 2 / 3;
}

.ml-cover {
  position: absolute;
  inset: 0;
  border-radius: 8px;
  overflow: hidden;
  background: var(--bg-secondary);
  border: 1px solid var(--glass-ring);
  box-shadow: var(--apple-shadow-rest);
  transition: transform 360ms var(--ease-spring), box-shadow 360ms ease;
}

.ml-book:hover .ml-cover,
.ml-book:focus-visible .ml-cover {
  transform: translateY(-12px) scale(1.03);
  box-shadow: var(--apple-shadow-hover);
}

.ml-cover img {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.ml-cover-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 34px;
  font-weight: 700;
  color: var(--text-muted);
}

.ml-playing-badge {
  position: absolute;
  right: 8px;
  bottom: 8px;
  display: flex;
  align-items: flex-end;
  gap: 2px;
  height: 13px;
  padding: 3px 5px;
  border-radius: 999px;
  background: rgba(15, 23, 42, 0.65);
  backdrop-filter: blur(6px);
}

.ml-playing-badge i {
  width: 2.5px;
  border-radius: 1px;
  background: #60a5fa;
  animation: mlEq 0.9s ease-in-out infinite;
  height: 30%;
}

.ml-playing-badge.paused i {
  animation-play-state: paused;
}

@keyframes mlEq {
  0%, 100% { height: 26%; }
  50% { height: 100%; }
}

.ml-meta {
  position: absolute;
  top: calc(100% + 10px);
  left: 50%;
  transform: translateX(-50%);
  width: 164px;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  gap: 2px;
  opacity: 0.78;
  transition: opacity 240ms ease;
}

.ml-book:hover .ml-meta,
.ml-book.playing .ml-meta {
  opacity: 1;
}

.ml-book-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.ml-book-artist {
  font-size: 12.5px;
  color: var(--text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  max-width: 100%;
}

.ml-book-extra {
  font-family: var(--font-mono);
  font-size: 11.5px;
  color: var(--text-muted);
}

.ml-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 280px;
  gap: 6px;
  color: var(--text-muted);
}

.ml-empty .sub {
  font-size: 13px;
}

/* Lyrics drawer */
.ml-lyrics-drawer {
  position: fixed;
  right: 24px;
  bottom: 104px;
  width: min(360px, calc(100vw - 32px));
  max-height: min(56vh, 460px);
  border-radius: 24px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  z-index: 35;
}

.lyrics-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 14px 18px;
  border-bottom: 1px solid var(--border-color);
}

.lyrics-song {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.lyrics-song strong {
  font-size: 14.5px;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.lyrics-song span {
  font-size: 12px;
  color: var(--text-muted);
}

.lyrics-close {
  border: 0;
  background: var(--bg-primary);
  color: var(--text-secondary);
  width: 28px;
  height: 28px;
  border-radius: 999px;
  font-size: 16px;
  cursor: pointer;
}

.lyrics-body {
  padding: 18px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.lyric-line {
  font-size: 14px;
  line-height: 1.55;
  color: var(--text-muted);
  cursor: pointer;
  transition: color 200ms ease, transform 200ms ease;
}

.lyric-line:hover {
  color: var(--text-primary);
}

.lyric-line.active {
  color: var(--accent-color);
  font-size: 15.5px;
  font-weight: 600;
  transform: translateX(4px);
}

.lyric-plain {
  white-space: pre-wrap;
  font-family: var(--font-body);
  font-size: 14px;
  line-height: 1.8;
  color: var(--text-secondary);
}

.lyric-empty {
  text-align: center;
  padding: 36px 0;
  color: var(--text-muted);
  font-size: 13.5px;
}

.lyrics-slide-enter-active,
.lyrics-slide-leave-active {
  transition: opacity 220ms ease, transform 260ms var(--ease-spring);
}

.lyrics-slide-enter-from,
.lyrics-slide-leave-to {
  opacity: 0;
  transform: translateY(14px) scale(0.98);
}

/* Liquid glass player bar */
.ml-bar {
  position: fixed;
  left: 50%;
  bottom: 20px;
  transform: translate(-50%, 140%);
  display: flex;
  align-items: center;
  gap: 12px;
  width: min(760px, calc(100vw - 28px));
  padding: 10px 16px;
  border-radius: 999px;
  transition: transform 500ms var(--ease-spring);
  z-index: 30;
}

.ml-bar.lifted {
  transform: translate(-50%, 0);
}

.ml-bar-cover {
  flex: none;
  width: 42px;
  height: 42px;
  border-radius: 50%;
  object-fit: cover;
}

.ml-bar-cover-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--bg-secondary);
  color: var(--text-muted);
}

.ml-bar-info {
  flex: 1;
  min-width: 0;
}

.ml-bar-title {
  font-size: 13.5px;
  font-weight: 600;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ml-bar-artist {
  font-size: 12px;
  color: var(--text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ml-ctrl {
  flex: none;
  width: 30px;
  height: 30px;
  border: 0;
  border-radius: 50%;
  background: transparent;
  color: var(--text-secondary);
  font-size: 20px;
  cursor: pointer;
}

.ml-ctrl:hover:not(:disabled) {
  color: var(--text-primary);
}

.ml-ctrl:disabled {
  opacity: 0.3;
  cursor: default;
}

.ml-play {
  flex: none;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 50%;
  background: var(--accent-color);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: var(--apple-shadow-btn);
}

.ml-play svg {
  width: 16px;
  height: 16px;
}

.ml-time {
  flex: none;
  font-family: var(--font-mono);
  font-size: 11px;
  color: var(--text-muted);
  min-width: 32px;
  text-align: center;
}

.ml-progress {
  position: relative;
  flex: none;
  width: 118px;
  height: 14px;
  display: flex;
  align-items: center;
  cursor: pointer;
}

.ml-progress::before {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  height: 3px;
  border-radius: 999px;
  background: var(--border-color);
}

.ml-p-fill {
  position: absolute;
  left: 0;
  height: 3px;
  border-radius: 999px;
  background: var(--accent-color);
}

.ml-lyric-btn {
  flex: none;
  width: 32px;
  height: 32px;
  border-radius: 999px;
  border: 1px solid var(--glass-ring);
  background: var(--bg-primary);
  color: var(--text-secondary);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 200ms ease;
}

.ml-lyric-btn.active {
  background: var(--accent-color);
  border-color: var(--accent-color);
  color: #ffffff;
}

@media (max-width: 680px) {
  .ml-page {
    padding: 0 16px 150px;
  }

  .ml-shelf {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    column-gap: 14px;
    row-gap: 96px;
  }

  .ml-meta {
    width: 100%;
  }

  .ml-progress,
  .ml-time {
    display: none;
  }

  .ml-lyrics-drawer {
    right: 14px;
    left: 14px;
    width: auto;
  }
}
</style>
