<template>
  <div class="front-layout apple-surface" :class="{ 'menu-is-open': menuOpen }">
    <div v-if="showPreloader" id="preloader" class="preloader" aria-label="Loading">
      <div class="preloader-mark" :style="preloaderMarkStyle"><i></i><b></b></div>
      <div class="preloader-odometer" aria-hidden="true">
        <span v-for="(digit, index) in odometerDigits" :key="index">
          <i :style="{ transform: `translateY(-${digit * 10}%)` }">
            <b v-for="n in 10" :key="n">{{ n - 1 }}</b>
          </i>
        </span>
      </div>
    </div>

    <header v-if="route.name !== 'ProjectDetail'" id="header" class="hud-header">
      <router-link to="/" class="hud-logo" aria-label="Xiaolai home">XIAOLAI</router-link>
      <div class="hud-actions">
        <button class="hud-sound" :class="{ active: soundOn }" type="button" aria-label="Toggle sound" @click="toggleSound">
          <svg viewBox="0 0 32 20" aria-hidden="true">
            <path :d="soundOn ? 'M1 10 C4 2 7 18 10 10 S16 2 19 10 S25 18 31 10' : 'M1 10 H31'" />
          </svg>
        </button>
        <button class="hud-search" type="button" @click="openPalette">
          <span class="search-label">SEARCH <span class="hide-mobile">⌘K</span></span>
          <span class="search-icon" aria-hidden="true">⌕</span>
          <em>•</em>
        </button>
        <button class="hud-menu-button" type="button" :aria-expanded="menuOpen" @click="toggleMenu">
          {{ menuOpen ? 'CLOSE' : 'MENU' }}
          <span class="menu-dots" :class="{ cross: menuOpen }">••</span>
        </button>
      </div>
    </header>

    <div v-if="route.name !== 'ProjectDetail'" class="scroll-indicator" aria-hidden="true">
      <span :style="{ transform: `scaleY(${scrollProgress})` }"></span>
    </div>

    <div v-if="menuOpen" class="menu-scrim" @click="menuOpen = false"></div>
    <Transition name="menu-pop">
      <aside v-if="menuOpen" class="header-menu" data-lenis-prevent aria-label="Site menu">
        <nav class="menu-card menu-nav-card">
          <router-link v-for="item in primaryNav" :key="item.path" :to="item.path" @click="menuOpen = false">
            <span>{{ item.label }}</span><b aria-hidden="true">→</b>
          </router-link>
        </nav>
        <form class="menu-card menu-search-card" @submit.prevent="submitSearch">
          <label for="menu-search">Search articles</label>
          <div>
            <input id="menu-search" v-model="menuQuery" type="search" placeholder="Type to explore" />
            <button type="submit" aria-label="Search">→</button>
          </div>
        </form>
        <router-link to="/lab" class="menu-card labs-card" @click="menuOpen = false">
          <span class="labs-mark">✦</span><strong>LABS</strong><b>→</b>
        </router-link>
      </aside>
    </Transition>

    <CommandPalette v-model="showPalette" />

    <div class="route-curtain" :class="`is-${curtainPhase}`" aria-hidden="true">
      <span>LOADING</span>
    </div>

    <main class="site-main" :class="{ 'is-inner-page': !isHome, 'is-case-page': route.name === 'ProjectDetail', 'is-about-page': route.name === 'About' }">
      <router-view v-slot="{ Component, route: viewRoute }">
        <component :is="Component" :key="viewRoute.fullPath" />
      </router-view>
    </main>

    <footer v-if="route.name !== 'ProjectDetail'" ref="footerEl" class="site-footer">
      <div class="footer-rule"></div>
      <div class="footer-grid">
        <div class="footer-col-brand">
          <router-link to="/" class="footer-brand">XIAOLAI</router-link>
          <p class="footer-meta">{{ localTime }} · CHINA</p>
          <div class="footer-socials">
            <a v-if="social.github" :href="social.github" target="_blank" rel="noopener">GITHUB ↗</a>
            <a v-if="social.email" :href="`mailto:${social.email}`">EMAIL ↗</a>
            <a href="/feed.xml">RSS ↗</a>
          </div>
        </div>
        <nav class="footer-nav" aria-label="Footer navigation">
          <router-link to="/">HOME</router-link>
          <router-link to="/about">ABOUT</router-link>
          <router-link to="/projects">PROJECTS</router-link>
          <router-link to="/archives">WRITING</router-link>
          <router-link to="/lab">LABS</router-link>
        </nav>
        <div class="footer-col-action">
          <form class="footer-search" @submit.prevent="submitFooterSearch">
            <label for="footer-search-input">探索归档与文章</label>
            <div class="footer-search-row">
              <input id="footer-search-input" v-model="footerQuery" type="search" placeholder="输入关键词搜索..." />
              <button type="submit" aria-label="搜索">→</button>
            </div>
          </form>
          <button type="button" class="back-to-top" aria-label="返回顶部" @click="handleBackToTop">↑</button>
        </div>
      </div>
    </footer>
    <NextPagePortal v-if="route.name !== 'ArticleDetail' && route.name !== 'ProjectDetail'" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { siteApi } from '@/api'
import CommandPalette from '@/components/motion/CommandPalette.vue'
import NextPagePortal from '@/components/motion/NextPagePortal.vue'
import {
  destroySmoothScroll,
  initSmoothScroll,
  onScrollFrame,
  pauseSmoothScroll,
  resumeSmoothScroll,
  scrollToInstant,
  scrollToTop,
} from '@/composables/useLusionScroll'
import {
  playChime,
  playClick,
  setSynthAudioEnabled,
} from '@/utils/synthAudio'
import '@/assets/styles/apple-front.scss'

const route = useRoute()
const router = useRouter()
const footerEl = ref<HTMLElement | null>(null)
const menuOpen = ref(false)
const showPalette = ref(false)
const soundOn = ref(false)
const preloaderSeen =
  typeof window !== 'undefined' && sessionStorage.getItem('xiaolai-preloader-seen') === '1'
const showPreloader = ref(!preloaderSeen)
const progress = ref(0)
const curtainPhase = ref<'idle' | 'covering' | 'revealing'>('idle')
const scrollProgress = ref(0)
const localTime = ref('00:00:00')
const menuQuery = ref('')
const footerQuery = ref('')
const social = ref<Record<string, string>>({})
const primaryNav = [
  { label: 'HOME', path: '/' },
  { label: 'WRITING', path: '/archives' },
  { label: 'PROJECTS', path: '/projects' },
  { label: 'ABOUT', path: '/about' },
]
const isHome = computed(() => route.name === 'Home')
const preloaderMarkStyle = computed(() => ({
  transform: `rotate(${progress.value * 1.8}deg) scale(${1 + progress.value / 140})`,
}))

let clockTimer: number | undefined
let preloaderTimer: number | undefined
let revealTimer: number | undefined
let removeBeforeEach: (() => void) | undefined
let removeAfterEach: (() => void) | undefined
let offScrollFrame: (() => void) | undefined

const odometerDigits = computed(() => {
  const value = Math.round(progress.value)
  return [Math.floor(value / 100) % 10, Math.floor(value / 10) % 10, value % 10]
})

const STANDALONE_ROUTES = new Set(['Gallery3D', 'Film', 'MusicLibrary', 'ToyPolaroid', 'AdminLogin', 'Dashboard'])

function updateClock() {
  localTime.value = new Date().toLocaleTimeString('en-GB', { hour12: false })
}

function syncScrollPause() {
  if (menuOpen.value || showPalette.value || route.name === 'ProjectDetail') {
    pauseSmoothScroll()
  } else {
    resumeSmoothScroll()
  }
}

function syncNonHomeDarkness() {
  if (route.name === 'Home') return
  if (route.name === 'About') {
    const footerTop = footerEl.value?.getBoundingClientRect().top ?? window.innerHeight * 2
    const t = Math.max(0, Math.min(1, (footerTop - 20) / 100))
    document.documentElement.style.setProperty('--lusion-darkness', t.toFixed(3))
    document.documentElement.style.removeProperty('--lusion-scene-bg')
  } else {
    document.documentElement.style.setProperty('--lusion-darkness', '0')
    document.documentElement.style.removeProperty('--lusion-scene-bg')
  }
}

function toggleSound() {
  soundOn.value = !soundOn.value
  setSynthAudioEnabled(soundOn.value)
  if (soundOn.value) playChime()
}

function openPalette() {
  showPalette.value = true
  if (soundOn.value) playClick()
}

function toggleMenu() {
  menuOpen.value = !menuOpen.value
  if (soundOn.value) playChime()
}

function submitSearch() {
  const query = menuQuery.value.trim()
  if (query) router.push({ path: '/search', query: { q: query } })
  menuOpen.value = false
}

function submitFooterSearch() {
  const query = footerQuery.value.trim()
  if (query) {
    router.push({ path: '/search', query: { q: query } })
    footerQuery.value = ''
  }
}

function handleBackToTop() {
  if (soundOn.value) playClick()
  scrollToTop(false)
}

function onKeydown(event: KeyboardEvent) {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 'k') {
    event.preventDefault()
    showPalette.value = !showPalette.value
  }
}

watch([menuOpen, showPalette, () => route.name], () => {
  syncScrollPause()
})

watch(() => route.fullPath, () => {
  menuOpen.value = false
  syncNonHomeDarkness()
})

onMounted(async () => {
  document.body.classList.add('apple-front-body', 'lusion-body')
  updateClock()
  clockTimer = window.setInterval(updateClock, 1000)
  window.addEventListener('keydown', onKeydown)

  initSmoothScroll()
  syncScrollPause()
  offScrollFrame = onScrollFrame(({ progress: docProgress }) => {
    scrollProgress.value = docProgress
    syncNonHomeDarkness()
  })

  removeBeforeEach = router.beforeEach(async (to, from) => {
    if (to.path === from.path) return true
    if (to.path.startsWith('/admin') || from.path.startsWith('/admin')) return true
    if (STANDALONE_ROUTES.has(String(to.name)) || STANDALONE_ROUTES.has(String(from.name))) return true
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return true

    window.clearTimeout(revealTimer)
    curtainPhase.value = 'covering'
    await new Promise((resolve) => window.setTimeout(resolve, 220))
    return true
  })

  removeAfterEach = router.afterEach((to, from) => {
    if (to.path === from.path) return
    scrollToInstant(0)
    syncNonHomeDarkness()
    if (curtainPhase.value === 'covering') {
      window.clearTimeout(revealTimer)
      revealTimer = window.setTimeout(() => {
        curtainPhase.value = 'revealing'
        revealTimer = window.setTimeout(() => {
          curtainPhase.value = 'idle'
        }, 360)
      }, 60)
    }
  })

  if (showPreloader.value) {
    const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (reducedMotion) {
      progress.value = 100
      showPreloader.value = false
      sessionStorage.setItem('xiaolai-preloader-seen', '1')
    } else {
      const duration = 1200
      const start = performance.now()
      const tick = (now: number) => {
        progress.value = Math.min(100, Math.round(((now - start) / duration) * 100))
        if (progress.value < 100) {
          preloaderTimer = requestAnimationFrame(tick)
        } else {
          sessionStorage.setItem('xiaolai-preloader-seen', '1')
          window.setTimeout(() => { showPreloader.value = false }, 220)
        }
      }
      preloaderTimer = requestAnimationFrame(tick)
    }
  }

  try {
    const response = await siteApi.getConfig()
    if (response.data?.code === 200) {
      social.value = {
        github: response.data.data?.social_github || '',
        email: response.data.data?.social_email || '',
      }
    }
  } catch {
    // The shell remains usable without the optional site config API.
  }
})

onUnmounted(() => {
  document.body.classList.remove('apple-front-body', 'lusion-body')
  window.clearInterval(clockTimer)
  if (preloaderTimer) cancelAnimationFrame(preloaderTimer)
  window.clearTimeout(revealTimer)
  window.removeEventListener('keydown', onKeydown)
  removeBeforeEach?.()
  removeAfterEach?.()
  offScrollFrame?.()
  destroySmoothScroll()
  setSynthAudioEnabled(false)
})
</script>

<style scoped>
.front-layout {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background: var(--lusion-scene-bg, #f0f1fa);
  color: #000;
}

.hud-header {
  position: fixed;
  inset: 0 0 auto;
  z-index: 120;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 22px 28px;
  pointer-events: none;
}

.hud-header > * { pointer-events: auto; }

.hud-logo {
  color: color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 100%), #fff calc(var(--lusion-darkness, 0) * 100%)) !important;
  mix-blend-mode: normal;
  font: 500 21px/1 'Space Grotesk', 'Arial', sans-serif;
  letter-spacing: 0.12em;
}

.hud-actions { display: flex; gap: 10px; align-items: center; }

.hud-actions button {
  height: 45px;
  border: 0;
  cursor: pointer;
  font: 500 11px/1 'IBM Plex Mono', monospace;
  letter-spacing: 0.06em;
  transition: background 0.25s, transform 0.25s;
}

.hud-sound {
  width: 45px;
  border-radius: 50%;
  background: #e4e6ef;
  color: #000;
  padding: 11px 8px;
}

.hud-sound svg { width: 100%; height: 100%; fill: none; stroke: currentColor; stroke-width: 1.5; }
.hud-search, .hud-menu-button { border-radius: 999px; padding: 0 17px; }
.hud-search { background: #2b2e3a; color: #fff; }
.hud-search:hover { background: #1a2ffb; }
.hud-search em { font-style: normal; margin-left: 8px; color: #8f95ad; }
.search-icon { display: none; }
.hud-menu-button { background: #e4e6ef; color: #000; min-width: 104px; }
.menu-dots { display: inline-block; letter-spacing: -3px; margin-left: 8px; transition: transform 0.35s; }
.menu-dots.cross { transform: rotate(45deg); letter-spacing: -4px; }

.scroll-indicator {
  position: fixed;
  z-index: 100;
  right: 12px;
  top: 50%;
  width: 3px;
  height: 140px;
  transform: translateY(-50%);
  background: color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 10%), #fff calc(var(--lusion-darkness, 0) * 16%));
}

.scroll-indicator span {
  display: block;
  height: 100%;
  transform-origin: top;
  background: color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 100%), #fff calc(var(--lusion-darkness, 0) * 100%));
}

.menu-scrim { position: fixed; z-index: 110; inset: 0; background: rgba(12, 13, 18, 0.16); backdrop-filter: blur(5px); }
.header-menu { position: fixed; z-index: 130; right: 28px; top: 78px; width: min(380px, calc(100vw - 32px)); display: grid; gap: 10px; max-height: calc(100vh - 96px); overflow-y: auto; }
.menu-card { border-radius: 12px; box-shadow: 0 18px 50px rgba(0, 0, 0, 0.15); }
.menu-nav-card, .menu-search-card { background: #fff; padding: 8px; }
.menu-nav-card a { height: 62px; display: flex; align-items: center; justify-content: space-between; padding: 0 18px; color: #000 !important; font-size: 24px; letter-spacing: -0.04em; border-radius: 8px; transition: background 0.2s, color 0.2s, padding 0.2s; }
.menu-nav-card a:hover { background: #1a2ffb; color: #fff !important; padding-inline: 23px; }
.menu-nav-card a b { opacity: 0; transition: opacity 0.2s, transform 0.2s; font-weight: 400; }
.menu-nav-card a:hover b { opacity: 1; transform: translateX(4px); }
.menu-search-card { padding: 18px; }
.menu-search-card label { display: block; margin-bottom: 12px; font: 11px/1 'IBM Plex Mono', monospace; text-transform: uppercase; letter-spacing: 0.1em; }
.menu-search-card div { display: flex; background: #f0f1fa; border-radius: 6px; overflow: hidden; }
.menu-search-card input { min-width: 0; flex: 1; border: 0; outline: 0; background: transparent; padding: 13px; font: 15px 'Space Grotesk', sans-serif; }
.menu-search-card button { width: 50px; border: 0; background: transparent; font-size: 22px; cursor: pointer; }
.labs-card { height: 88px; padding: 0 20px; display: flex; align-items: center; gap: 14px; background: #000; color: #fff !important; }
.labs-mark { font-size: 18px; color: #1a2ffb; }
.labs-card strong { font: 400 30px/1 'Space Grotesk', sans-serif; letter-spacing: -0.04em; }
.labs-card b { margin-left: auto; font-size: 22px; font-weight: 400; transition: transform 0.2s; }
.labs-card:hover b { transform: translateX(5px); }

.site-main {
  flex: 1 0 auto;
  min-height: 70vh;
}
.site-main.is-inner-page { min-height: calc(100vh - 180px); padding-top: 108px; padding-bottom: 84px; }
.site-main.is-about-page { padding-top: 0; padding-bottom: 0; min-height: 100vh; background: #000; }
.site-main.is-case-page { min-height: 100vh; padding: 0; }

.site-footer {
  background: #f0f1fa;
  color: #000;
  padding: 44px clamp(24px, 6vw, 88px) 52px;
}
.footer-rule { height: 1px; background: rgba(0, 0, 0, 0.12); }
.footer-grid {
  display: grid;
  grid-template-columns: minmax(220px, 1.1fr) minmax(180px, 0.7fr) minmax(260px, 1.2fr);
  gap: 32px;
  padding-top: 34px;
  align-items: start;
}
.footer-brand { color: #000 !important; font: 500 22px/1 'Space Grotesk', sans-serif; letter-spacing: 0.12em; }
.footer-meta { margin-top: 14px; color: #4a4d5e; font: 11px 'IBM Plex Mono', monospace; letter-spacing: 0.08em; }
.footer-socials { margin-top: 22px; display: flex; flex-wrap: wrap; gap: 14px 18px; }
.footer-socials a, .footer-nav a { color: #000; font: 11px 'IBM Plex Mono', monospace; letter-spacing: 0.08em; }
.footer-socials a:hover, .footer-nav a:hover { color: #1a2ffb; }
.footer-nav { display: flex; flex-direction: column; gap: 12px; }
.footer-col-action { display: flex; align-items: flex-end; justify-content: space-between; gap: 20px; }
.footer-search { flex: 1; max-width: 340px; }
.footer-search label { display: block; margin-bottom: 12px; font: 400 clamp(22px, 2.2vw, 30px)/1.1 'Space Grotesk', sans-serif; letter-spacing: -0.04em; color: #000; }
.footer-search-row { display: flex; align-items: center; background: #e4e6ef; border-radius: 10px; overflow: hidden; padding: 0 4px 0 14px; }
.footer-search-row input { flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; padding: 13px 0; font: 14px 'Space Grotesk', sans-serif; color: #000; }
.footer-search-row button { width: 42px; height: 42px; border: 0; background: transparent; color: #000; font-size: 20px; cursor: pointer; transition: transform 0.2s ease, color 0.2s ease; }
.footer-search-row button:hover { transform: translateX(3px); color: #1a2ffb; }
.back-to-top {
  flex: none;
  width: 52px;
  height: 52px;
  border: 0;
  border-radius: 50%;
  background: #000;
  color: #fff;
  font: 22px/1 Arial, sans-serif;
  cursor: pointer;
  transition: background 0.25s ease, transform 0.25s cubic-bezier(0.22, 1, 0.36, 1);
}
.back-to-top:hover { background: #1a2ffb; transform: translateY(-3px); }

.preloader { position: fixed; z-index: 999; inset: 0; background: #000; color: #fff; overflow: hidden; }
.preloader-odometer { position: absolute; left: 24px; bottom: 10px; display: flex; gap: .01em; height: clamp(72px, 13vw, 160px); overflow: hidden; font: 400 clamp(72px, 13vw, 160px) / .9 'Space Grotesk', sans-serif; letter-spacing: -.08em; }
.preloader-odometer > span { display: block; overflow: hidden; height: 100%; }
.preloader-odometer > span > i { display: flex; flex-direction: column; font-style: normal; transition: transform .16s cubic-bezier(.2,.75,.2,1); }
.preloader-odometer b { display: block; height: 1em; font-weight: 400; }
.preloader-mark { position: absolute; top: 50%; left: 50%; width: 110px; height: 110px; transform-origin: center; translate: -50% -50%; }
.preloader-mark i, .preloader-mark b { position: absolute; display: block; background: #fff; }
.preloader-mark i { width: 28px; height: 110px; left: 0; top: 0; }
.preloader-mark b { width: 84px; height: 28px; left: 0; bottom: 0; }

.menu-pop-enter-active, .menu-pop-leave-active { transition: opacity 0.22s, transform 0.32s cubic-bezier(0.2, 0.75, 0.2, 1); }
.menu-pop-enter-from, .menu-pop-leave-to { opacity: 0; transform: translateY(-12px) scale(0.97); }

/* Unified route curtain wipe */
.route-curtain {
  position: fixed;
  inset: 0;
  z-index: 998;
  display: grid;
  place-items: center;
  background: #000;
  color: #fff;
  pointer-events: none;
  clip-path: inset(100% 0 0 0);
  opacity: 0;
  will-change: clip-path, opacity;
}
.route-curtain span {
  font: 500 15px 'IBM Plex Mono', monospace;
  letter-spacing: 0.28em;
}
.route-curtain.is-covering {
  opacity: 1;
  clip-path: inset(0 0 0 0);
  transition: clip-path 0.22s cubic-bezier(0.76, 0, 0.24, 1);
}
.route-curtain.is-revealing {
  opacity: 1;
  clip-path: inset(0 0 100% 0);
  transition: clip-path 0.34s cubic-bezier(0.76, 0, 0.24, 1);
}

@media (max-width: 820px) {
  .footer-grid { grid-template-columns: 1fr; gap: 28px; }
  .footer-col-action { align-items: center; }
  .footer-search { max-width: none; }
}

@media (max-width: 640px) {
  .hud-header { padding: 16px 14px; }
  .hud-logo { font-size: 17px; }
  .hud-actions { gap: 6px; }
  .hud-actions button { height: 40px; }
  .hud-sound { width: 40px; }
  .hud-search { width: 40px; padding: 0; }
  .hud-search .search-label, .hud-search em { display: none; }
  .hud-search .search-icon { display: inline; font: 22px/1 Arial, sans-serif; }
  .hud-menu-button { min-width: 86px; padding-inline: 12px; }
  .header-menu { right: 14px; top: 68px; }
  .scroll-indicator { right: 5px; }
}
</style>
