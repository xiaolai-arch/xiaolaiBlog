<template>
  <div
    class="case-page"
    :style="{
      '--case-bg': project.theme,
      '--case-accent': project.accent,
      '--case-ink': isLightTheme ? '#101116' : '#fff',
    }"
  >
    <header class="case-top">
      <router-link to="/projects" class="back-pill">← 返回</router-link>
      <span>{{ String(index + 1).padStart(2, '0') }} / {{ String(showcaseProjects.length).padStart(2, '0') }}</span>
    </header>

    <main
      ref="track"
      class="case-track"
      @pointerdown="onPointerDown"
      @pointermove="onPointerMove"
      @pointerup="onPointerUp"
      @pointercancel="onPointerUp"
    >
      <section class="case-panel case-intro">
        <p class="case-kicker">CASE STUDY / {{ project.slug }}</p>
        <h1>{{ project.title }}</h1>
        <h2>{{ project.subtitle }}</h2>
        <p class="case-description">{{ project.description }}</p>
        <div class="case-meta">
          <span v-for="item in project.stack" :key="item">{{ item }}</span>
        </div>
        <div class="case-actions">
          <router-link class="case-button" :to="project.href">打开体验 ↗</router-link>
          <a v-if="project.github" class="case-button secondary" :href="project.github" target="_blank" rel="noopener">GitHub ↗</a>
        </div>
      </section>

      <section class="case-panel case-image">
        <img :src="project.cover" :alt="project.title" />
      </section>

      <section class="case-panel case-note">
        <p>SELECTED DETAILS</p>
        <strong>{{ projectDetail.heading }}</strong>
        <ul class="case-highlights">
          <li v-for="item in projectDetail.items" :key="item">{{ item }}</li>
        </ul>
      </section>

      <section class="case-panel case-next" @click="goNext">
        <p>继续浏览</p>
        <strong>{{ nextProject.title }} ↗</strong>
        <div class="next-charge"><i :style="{ transform: `scaleX(${edgeCharge})` }"></i></div>
        <small>滚动到底部继续充能 · 点击立即进入</small>
      </section>
    </main>

    <aside class="case-progress">
      <span>{{ String(index + 1).padStart(2, '0') }}</span>
      <i :style="{ transform: `scaleY(${progress})` }"></i>
      <span>{{ String(showcaseProjects.length).padStart(2, '0') }}</span>
    </aside>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { nextShowcaseProject, showcaseProjects } from '@/data/showcaseProjects'

const route = useRoute()
const router = useRouter()
const track = ref<HTMLElement | null>(null)
const progress = ref(0)
const edgeCharge = ref(0)
const downX = ref<number | null>(null)
const targetScrollLeft = ref(0)
let raf = 0
let edgeChargeTarget = 0
let lastEdgeInput = 0
let navigationPending = false
let navigationTimer: number | undefined

const project = computed(() => showcaseProjects.find((item) => item.slug === route.params.slug) || showcaseProjects[0])
const index = computed(() => Math.max(0, showcaseProjects.findIndex((item) => item.slug === project.value.slug)))
const nextProject = computed(() => nextShowcaseProject(project.value.slug))
const isLightTheme = computed(() => ['xiaolai-blog', 'polaroid-archive'].includes(project.value.slug))

const projectDetail = computed(() => ({
  '3d-gallery': {
    heading: '把光线、材质与画作放进一间可漫游的房间。',
    items: ['空间相机与碰撞体', 'PMREM 影棚环境反射', '本地高清艺术图像'],
  },
  'creative-lab': {
    heading: '让物理、声音和着色器拥有自己的节奏。',
    items: ['GLSL 流体与粒子实验', 'Web Audio 交互反馈', '可暂停的实时渲染舞台'],
  },
  'xiaolai-blog': {
    heading: '一套能持续生长的个人知识系统。',
    items: ['Spring Boot API 与 MySQL', 'Vue 3、TypeScript 与 Vite', 'AI Agent Skills 工作流'],
  },
  'polaroid-archive': {
    heading: '把声影、胶片和记忆收进轻盈的档案盒。',
    items: ['交互式胶片画幅', '图片与音频懒加载', '移动端触控浏览'],
  },
}[project.value.slug] || { heading: '工程与视觉在这里汇合。', items: project.value.stack }))

watch(
  () => route.params.slug,
  () => {
    targetScrollLeft.value = 0
    edgeCharge.value = 0
    edgeChargeTarget = 0
    lastEdgeInput = 0
    navigationPending = false
    window.clearTimeout(navigationTimer)
    navigationTimer = undefined
    progress.value = 0
    if (track.value) {
      track.value.scrollLeft = 0
    }
  },
)

function updateProgress() {
  const el = track.value
  if (!el) return
  const max = Math.max(1, el.scrollWidth - el.clientWidth)
  progress.value = el.scrollLeft / max
}

function animateScroll() {
  const el = track.value
  if (el) {
    const next = el.scrollLeft + (targetScrollLeft.value - el.scrollLeft) * 0.14
    if (Math.abs(next - el.scrollLeft) > 0.2) el.scrollLeft = next
    updateProgress()
  }
  // Keep the charge animation on the same RAF as the horizontal inertia so it
  // never jumps between wheel events or fights a CSS transition.
  if (edgeChargeTarget > 0 && lastEdgeInput && performance.now() - lastEdgeInput > 1100) {
    edgeChargeTarget = Math.max(0, edgeChargeTarget - 0.018)
  }
  edgeCharge.value += (edgeChargeTarget - edgeCharge.value) * 0.16
  if (Math.abs(edgeChargeTarget - edgeCharge.value) < 0.001) edgeCharge.value = edgeChargeTarget
  raf = requestAnimationFrame(animateScroll)
}

function onWheel(event: WheelEvent) {
  if (window.innerWidth < 800) return
  const el = track.value
  if (!el) return
  event.preventDefault()
  const max = Math.max(0, el.scrollWidth - el.clientWidth)
  targetScrollLeft.value = Math.max(0, Math.min(max, targetScrollLeft.value + event.deltaY + event.deltaX))
  if (targetScrollLeft.value >= max - 8 && event.deltaY > 0) {
    const now = performance.now()
    const impulse = Math.min(0.18, Math.max(0.012, Math.abs(event.deltaY) / 4200))
    edgeChargeTarget = Math.min(1, edgeChargeTarget + impulse)
    lastEdgeInput = now
    if (edgeChargeTarget >= 1 && !navigationPending && navigationTimer === undefined) {
      navigationTimer = window.setTimeout(() => {
        navigationTimer = undefined
        goNext()
      }, 180)
    }
  } else if (event.deltaY < 0) {
    edgeChargeTarget = Math.max(0, edgeChargeTarget - 0.08)
    lastEdgeInput = performance.now()
    window.clearTimeout(navigationTimer)
    navigationTimer = undefined
  }
}

function onPointerDown(event: PointerEvent) {
  downX.value = event.clientX
  track.value?.setPointerCapture(event.pointerId)
}

function onPointerMove(event: PointerEvent) {
  if (downX.value === null || !track.value) return
  const el = track.value
  const max = Math.max(0, el.scrollWidth - el.clientWidth)
  targetScrollLeft.value = Math.max(0, Math.min(max, targetScrollLeft.value - (event.clientX - downX.value)))
  if (targetScrollLeft.value < max - 8) {
    edgeChargeTarget = 0
    edgeCharge.value = Math.max(0, edgeCharge.value - 0.08)
    window.clearTimeout(navigationTimer)
    navigationTimer = undefined
  }
  downX.value = event.clientX
}

function onPointerUp() {
  downX.value = null
}

function onKeydown(event: KeyboardEvent) {
  const el = track.value
  if (!el) return
  const max = Math.max(0, el.scrollWidth - el.clientWidth)
  if (event.key === 'ArrowRight') targetScrollLeft.value = Math.min(max, targetScrollLeft.value + window.innerWidth)
  if (event.key === 'ArrowLeft') {
    targetScrollLeft.value = Math.max(0, targetScrollLeft.value - window.innerWidth)
    edgeChargeTarget = 0
    window.clearTimeout(navigationTimer)
    navigationTimer = undefined
  }
}

function goNext() {
  if (navigationPending) return
  navigationPending = true
  router.push(`/projects/${nextProject.value.slug}`)
}

onMounted(() => {
  const el = track.value
  if (!el) return
  targetScrollLeft.value = el.scrollLeft
  el.addEventListener('wheel', onWheel, { passive: false })
  el.addEventListener('scroll', updateProgress, { passive: true })
  window.addEventListener('keydown', onKeydown)
  updateProgress()
  raf = requestAnimationFrame(animateScroll)
})

onBeforeUnmount(() => {
  const el = track.value
  el?.removeEventListener('wheel', onWheel)
  el?.removeEventListener('scroll', updateProgress)
  window.removeEventListener('keydown', onKeydown)
  if (raf) cancelAnimationFrame(raf)
  window.clearTimeout(navigationTimer)
})
</script>

<style scoped>
.case-page {
  min-height: 100vh;
  background: var(--case-bg);
  color: var(--case-ink);
  overflow: hidden;
  transition: background-color 0.55s cubic-bezier(0.22, 1, 0.36, 1), color 0.4s ease;
}
.case-top { position: fixed; z-index: 5; inset: 22px 28px auto; display: flex; justify-content: flex-end; align-items: center; font: 11px 'IBM Plex Mono', monospace; letter-spacing: 0.08em; }
.back-pill { position: absolute; left: 50%; transform: translateX(-50%); background: #fff; border-radius: 999px; padding: 12px 18px; color: #000 !important; box-shadow: 0 8px 24px rgba(0, 0, 0, 0.12); }
.case-track { display: flex; height: 100vh; overflow-x: auto; overflow-y: hidden; scrollbar-width: none; cursor: grab; overscroll-behavior: none; }
.case-track:active { cursor: grabbing; }
.case-track::-webkit-scrollbar { display: none; }
.case-panel { flex: 0 0 100vw; height: 100vh; padding: clamp(100px, 12vh, 160px) clamp(28px, 8vw, 120px); display: flex; flex-direction: column; justify-content: center; }
.case-intro { max-width: 760px; }
.case-kicker, .case-note p, .case-next p, .case-next small { font: 11px 'IBM Plex Mono', monospace; letter-spacing: 0.1em; }
.case-intro h1, .case-intro h2 { color: var(--case-ink) !important; }
.case-intro h1 { font: 400 clamp(48px, 7.5vw, 112px) / 1.06 'Space Grotesk', sans-serif; letter-spacing: -0.04em; margin: 28px 0; }
.case-intro h2 { font: 400 clamp(24px, 3vw, 44px) / 1.1 'Space Grotesk', sans-serif; max-width: 620px; }
.case-description { max-width: 520px; margin-top: 28px; font-size: 18px; line-height: 1.5; }
.case-meta { display: flex; flex-wrap: wrap; gap: 9px; margin-top: 28px; font: 11px 'IBM Plex Mono', monospace; letter-spacing: 0.08em; }
.case-meta span { border: 1px solid currentColor; border-radius: 999px; padding: 7px 10px; }
.case-actions { display: flex; gap: 10px; margin-top: 30px; }
.case-button { background: #fff; color: #000 !important; border-radius: 999px; padding: 13px 18px; font: 11px 'IBM Plex Mono', monospace; }
.case-button.secondary { background: transparent; color: inherit !important; border: 1px solid currentColor; }
.case-image { align-items: center; justify-content: center; }
.case-image img { width: min(76vw, 1100px); height: min(66vh, 700px); object-fit: cover; border-radius: 20px; box-shadow: 0 30px 80px rgba(0, 0, 0, 0.2); }
.case-note { gap: 28px; }
.case-note strong { max-width: 760px; font: 400 clamp(48px, 6.8vw, 108px) / 1.05 'Space Grotesk', sans-serif; letter-spacing: -0.04em; color: var(--case-ink); }
.case-highlights { display: grid; gap: 12px; margin: 0; padding: 0; list-style: none; max-width: 560px; font: 14px 'IBM Plex Mono', monospace; letter-spacing: 0.03em; }
.case-highlights li { border-bottom: 1px solid color-mix(in srgb, currentColor 35%, transparent); padding: 12px 0; }
.case-next { background: var(--case-accent); color: #fff; cursor: pointer; transition: background-color 0.55s cubic-bezier(0.22, 1, 0.36, 1); }
.case-next strong { font: 400 clamp(54px, 8vw, 128px) / 1.02 'Space Grotesk', sans-serif; letter-spacing: -0.05em; margin-top: 28px; }
.case-next small { margin-top: 30px; opacity: 0.85; }
.next-charge { width: min(480px, 70vw); height: 3px; background: rgba(255, 255, 255, 0.3); margin-top: 38px; overflow: hidden; }
.next-charge i { display: block; width: 100%; height: 100%; background: #fff; transform-origin: left center; transition: none; will-change: transform; }
.case-progress { position: fixed; z-index: 6; right: 20px; top: 50%; height: 180px; transform: translateY(-50%); display: flex; flex-direction: column; align-items: center; justify-content: space-between; font: 10px 'IBM Plex Mono', monospace; }
.case-progress i { width: 2px; height: 120px; background: currentColor; transform-origin: top; opacity: 0.55; }

@media (max-width: 800px) {
  .case-track { display: block; overflow-y: auto; overflow-x: hidden; height: auto; }
  .case-panel { height: auto; min-height: 100vh; padding: 120px 24px 80px; }
  .case-image img { width: 100%; height: 50vh; }
  .case-progress { display: none; }
  .case-intro h1 { font-size: clamp(48px, 16vw, 84px); }
}
</style>
