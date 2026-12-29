<template>
  <div class="lusion-home" :style="{ '--scene-progress': scrollProgress }">
    <section id="home-hero" class="act act-1">
      <p
        class="hero-title"
        :style="{
          transform: `translate3d(0, ${(-heroExitP * 48).toFixed(1)}px, 0)`,
          opacity: Math.max(0, 1 - heroExitP * 0.92).toFixed(3),
        }"
      >
        打造全栈系统、AI Agent 与实时交互体验的数字工作室
      </p>
      <div
        class="hero-frame"
        :style="{
          transform: `translate3d(0, ${(heroExitP * 26).toFixed(1)}px, 0) scale(${(1 - heroExitP * 0.045).toFixed(4)})`,
        }"
      >
        <HeroCrossPhysics />
      </div>
      <div
        class="hero-scroll"
        :style="{ opacity: Math.max(0, 1 - heroExitP * 1.4).toFixed(3) }"
      >
        <div class="hero-scroll-marks"><span>+</span><span>+</span></div>
        <span>SCROLL TO EXPLORE</span>
        <div class="hero-scroll-marks"><span>+</span><span>+</span></div>
      </div>
    </section>

    <section id="home-reel" class="act act-2">
      <RibbonStage />
      <div class="act-two-head">
        <div>
          <p class="eyebrow">01 — A DIGITAL PRACTICE</p>
          <h2>Bold Code,<br />Brought to Life</h2>
        </div>
        <div class="act-intro">
          <p>从 Java 后端到全栈系统，以 AI Agent、实时图形与精确的交互节奏，把复杂想法做成可以被感知的体验。</p>
          <router-link to="/about" class="round-cta">• ABOUT ME <span>→</span></router-link>
        </div>
      </div>
      <div ref="labStageEl" class="lab-stage">
        <div class="lab-window-crosses lab-window-crosses-top" aria-hidden="true">
          <span
            v-for="n in 5"
            :key="`top-${n}`"
            :style="{ transform: `rotate(${((1 - labEnterP) * -90).toFixed(1)}deg)` }"
          >+</span>
        </div>
        <div
          class="lab-window"
          :style="{
            transform: `perspective(1400px) rotateX(${((1 - labEnterP) * 14).toFixed(2)}deg) rotateZ(${((1 - labEnterP) * -2.2).toFixed(2)}deg) scale(${(0.86 + labEnterP * 0.14).toFixed(4)})`,
          }"
        >
          <div class="lab-noise"></div>
          <div class="lab-blue-veil" :style="{ opacity: ((1 - labEnterP) * 0.55).toFixed(3) }"></div>
          <div class="lab-window-title">
            ENTER
            <router-link to="/lab" aria-label="Enter lab"><span>▶</span></router-link>
            LAB
          </div>
        </div>
        <div class="lab-window-crosses lab-window-crosses-bottom" aria-hidden="true">
          <span
            v-for="n in 5"
            :key="`bottom-${n}`"
            :style="{ transform: `rotate(${((1 - labEnterP) * 90).toFixed(1)}deg)` }"
          >+</span>
        </div>
      </div>
    </section>

    <section id="home-featured" class="act act-3">
      <div class="section-head">
        <h2>Featured<br class="desktop-only" /> Work</h2>
        <p>精选互动实验、3D 展厅<br />与开源工程作品。</p>
      </div>
      <div class="work-grid">
        <router-link v-for="work in works" :key="work.title" :to="work.path" class="work-card">
          <div class="work-art">
            <img :src="work.cover" :alt="work.title" />
          </div>
          <div class="work-label">{{ work.meta }}</div>
          <h3 class="work-heading">
            <span class="work-arrow" aria-hidden="true">→</span>
            <span class="work-title-text">{{ work.title }}</span>
          </h3>
        </router-link>
      </div>
      <router-link to="/projects" class="round-cta see-all">• SEE ALL PROJECTS <span>→</span></router-link>
    </section>

    <section id="selected-writing" class="act act-4">
      <div class="writing-head">
        <h2>Selected Writing</h2>
        <router-link to="/archives">• ALL ARTICLES →</router-link>
      </div>
      <div v-if="articlesLoading" class="writing-empty">LOADING / CONNECTING TO API</div>
      <div v-else-if="!articles.length" class="writing-empty">暂无已发布文章。继续构建，稍后再来。</div>
      <div v-else class="writing-list">
        <router-link v-for="(article, index) in articles" :key="article.id" :to="`/articles/${article.slug}`" class="writing-row">
          <span class="writing-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <strong>{{ article.title }}</strong>
          <span class="writing-meta">{{ article.categoryName || 'ENGINEERING' }} · {{ formatDate(article.createTime) }}</span>
          <b>↗</b>
        </router-link>
      </div>
    </section>

    <section id="home-portal-bridge" ref="portalBridgeEl" class="portal-bridge" aria-hidden="true">
      <div
        class="portal-mint-arc"
        :style="{
          opacity: Math.max(0, (1 - portalExpandP * 0.92) * 0.85).toFixed(3),
          transform: `translate(-50%, ${(-portalExpandP * 60).toFixed(1)}px) rotate(${(-3 + portalExpandP * 3).toFixed(2)}deg) scale(${(0.92 + portalExpandP * 0.14).toFixed(3)})`,
        }"
      ></div>
      <div
        class="portal-dark-slab"
        :style="{
          borderRadius: `${((1 - portalExpandP) * 28).toFixed(1)}px`,
          transform: `perspective(1300px) rotateX(${((1 - portalExpandP) * 10).toFixed(2)}deg) rotateZ(${((1 - portalExpandP) * -2.5).toFixed(2)}deg) scaleX(${(0.74 + portalExpandP * 0.26).toFixed(4)})`,
        }"
      ></div>
    </section>

    <section id="home-goal" ref="goalEl" class="act act-5">
      <div class="act-5-stage">
        <div class="act-5-layer" :style="{ opacity: prismOpacity.toFixed(3) }">
          <DarkPrismStage :progress="goalP" />
        </div>
        <div class="act-5-layer" :style="{ opacity: tunnelOpacity.toFixed(3) }">
          <TunnelVortexStage :progress="goalP" />
        </div>
        <div
          class="goal-copy"
          :style="{
            opacity: copyOpacity.toFixed(3),
            transform: `scale(${copyScale.toFixed(4)})`,
            letterSpacing: `${copyTracking.toFixed(4)}em`,
            visibility: copyOpacity < 0.01 ? 'hidden' : 'visible',
          }"
        >
          <span>STEP INTO CODE</span>
          <span>AND LET YOUR</span>
          <span>IDEAS RUN WILD</span>
        </div>
        <div class="goal-meta" :style="{ opacity: Math.max(0, 1 - Math.max(0, (goalP - 0.78) * 5)).toFixed(3) }">
          <span>05 / 06</span>
          <span>{{ goalP > 0.76 ? 'VORTEX STAGE · ELECTRIC BLUE' : goalP > 0.42 ? 'TUNNEL STAGE · REALTIME' : 'PRISM STAGE · REALTIME' }}</span>
        </div>
      </div>
    </section>

    <StickerBurstCta />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import dayjs from 'dayjs'
import { articleApi } from '@/api'
import DarkPrismStage from '@/components/motion/DarkPrismStage.vue'
import HeroCrossPhysics from '@/components/motion/HeroCrossPhysics.vue'
import RibbonStage from '@/components/motion/RibbonStage.vue'
import TunnelVortexStage from '@/components/motion/TunnelVortexStage.vue'
import StickerBurstCta from '@/components/motion/StickerBurstCta.vue'
import { onScrollFrame } from '@/composables/useLusionScroll'
import { showcaseProjects } from '@/data/showcaseProjects'

interface ArticleSummary {
  id: number
  title: string
  slug: string
  categoryName?: string
  createTime: string
}

const labStageEl = ref<HTMLElement | null>(null)
const portalBridgeEl = ref<HTMLElement | null>(null)
const goalEl = ref<HTMLElement | null>(null)

const articles = ref<ArticleSummary[]>([])
const articlesLoading = ref(true)
const scrollProgress = ref(0)
const heroExitP = ref(0)
const labEnterP = ref(0)
const portalExpandP = ref(0)
const goalP = ref(0)

let offScrollFrame: (() => void) | undefined

const works = showcaseProjects.map((project) => ({
  path: `/projects/${project.slug}`,
  title: project.title,
  meta: project.stack.join(' · '),
  cover: project.cover,
}))

function clamp01(value: number) {
  return Math.max(0, Math.min(1, value))
}

function smoothstep(value: number) {
  const t = clamp01(value)
  return t * t * (3 - 2 * t)
}

function mixColor(amount: number) {
  const from = [240, 241, 250]
  const to = [0, 0, 0]
  const ch = (i: number) => Math.round(from[i] + (to[i] - from[i]) * amount)
  return `rgb(${ch(0)}, ${ch(1)}, ${ch(2)})`
}

// 4 strictly non-overlapping cinematic beats across #home-goal (360vh sticky)
const prismOpacity = computed(() => {
  if (goalP.value <= 0.28) return 1
  if (goalP.value >= 0.44) return 0
  return 1 - smoothstep((goalP.value - 0.28) / 0.16)
})

const tunnelOpacity = computed(() => {
  if (goalP.value <= 0.30) return 0
  if (goalP.value >= 0.46) return 1
  return smoothstep((goalP.value - 0.30) / 0.16)
})

const copyZoomT = computed(() => clamp01((goalP.value - 0.28) / 0.18))
const copyScale = computed(() => 1 + copyZoomT.value * copyZoomT.value * 3.5)
const copyTracking = computed(() => -0.07 + copyZoomT.value * 0.19)
const copyOpacity = computed(() => {
  if (goalP.value <= 0.28) return 1
  if (goalP.value >= 0.44) return 0
  return clamp01(1 - copyZoomT.value * 1.18)
})

function formatDate(value: string) {
  return value ? dayjs(value).format('YYYY-MM-DD') : '—'
}

function syncScenes(scrollY: number, docProgress: number) {
  const vh = Math.max(1, window.innerHeight)
  scrollProgress.value = docProgress

  heroExitP.value = clamp01(scrollY / (vh * 0.85))

  if (labStageEl.value) {
    const rect = labStageEl.value.getBoundingClientRect()
    const raw = (vh * 0.95 - rect.top) / (vh * 0.81)
    labEnterP.value = smoothstep(raw)
  }

  let darkness = 0
  if (portalBridgeEl.value) {
    const pRect = portalBridgeEl.value.getBoundingClientRect()
    const pRaw = (vh * 0.92 - pRect.top) / (vh * 0.86)
    portalExpandP.value = smoothstep(pRaw)
    darkness = portalExpandP.value
  }

  if (goalEl.value) {
    const gRect = goalEl.value.getBoundingClientRect()
    const span = Math.max(1, gRect.height - vh)
    goalP.value = clamp01(-gRect.top / span)
    if (gRect.top <= vh * 0.06) {
      darkness = 1
    }
  }

  document.documentElement.style.setProperty('--lusion-darkness', darkness.toFixed(3))
  document.documentElement.style.setProperty('--lusion-scene-bg', mixColor(darkness))
}

onMounted(async () => {
  offScrollFrame = onScrollFrame(({ scrollY, progress }) => {
    syncScenes(scrollY, progress)
  })
  try {
    const response = await articleApi.getList({ page: 1, size: 5 })
    if (response.data?.code === 200) articles.value = response.data.data?.list || []
  } catch {
    // Graceful offline state
  } finally {
    articlesLoading.value = false
  }
})

onUnmounted(() => {
  offScrollFrame?.()
  document.documentElement.style.removeProperty('--lusion-darkness')
  document.documentElement.style.removeProperty('--lusion-scene-bg')
})
</script>

<style scoped>
.lusion-home {
  --ink: #000;
  --paper: #f0f1fa;
  --blue: #1a2ffb;
  --mono: 'IBM Plex Mono', monospace;
  position: relative;
  overflow-x: clip;
  background: var(--lusion-scene-bg, var(--paper));
  color: var(--ink);
}

.act { position: relative; padding-inline: clamp(22px, 6vw, 88px); }
.act-1 { min-height: 100vh; padding-top: 110px; display: flex; flex-direction: column; align-items: center; justify-content: center; }
.hero-title {
  max-width: 680px;
  margin: 0 auto 40px;
  text-align: center;
  font-size: clamp(22px, 2.5vw, 38px);
  line-height: 1.12;
  font-weight: 400;
  letter-spacing: -0.045em;
  perspective: 700px;
  animation: hero-in 1s cubic-bezier(0.2, 0.75, 0.2, 1) both;
  will-change: transform, opacity;
}
.hero-frame {
  position: relative;
  width: min(1440px, calc(100vw - 96px));
  height: min(64vh, 680px);
  min-height: 430px;
  border-radius: 20px;
  overflow: hidden;
  background: #141519;
  box-shadow: 0 30px 70px rgba(20, 21, 25, 0.18);
  will-change: transform;
}
.hero-frame :deep(.cross-host) { height: 100%; }
.hero-scroll {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  width: min(1440px, calc(100vw - 96px));
  padding-top: 22px;
  font: 11px var(--mono);
  letter-spacing: 0.1em;
}
.hero-scroll-marks { display: flex; justify-content: space-between; width: 92px; }
.hero-scroll-marks span { font: 17px/1 Arial, sans-serif; transform: rotate(calc(var(--scene-progress) * 180deg)); }

.act-2 { min-height: 1650px; padding-top: 180px; }
.act-two-head { position: relative; z-index: 2; display: grid; grid-template-columns: minmax(0, 1.45fr) minmax(280px, 0.55fr); gap: 8vw; align-items: end; max-width: 1440px; margin: auto; }
.eyebrow { margin-bottom: 22px; font: 11px var(--mono); letter-spacing: 0.1em; }
.act-two-head h2 { font-size: clamp(54px, 10vw, 152px); line-height: 0.95; letter-spacing: -0.075em; font-weight: 400; }
.act-intro { max-width: 340px; padding-bottom: 12px; }
.act-intro p { font-size: clamp(17px, 1.5vw, 22px); line-height: 1.45; letter-spacing: -0.025em; }
.round-cta { display: inline-flex; align-items: center; gap: 22px; margin-top: 26px; padding: 13px 18px; border-radius: 999px; background: #fff; color: #000 !important; font: 11px var(--mono); letter-spacing: 0.08em; transition: background 0.25s, color 0.25s, transform 0.25s; }
.round-cta span { font: 20px Arial, sans-serif; }
.round-cta:hover { background: var(--blue); color: #fff !important; transform: translateX(4px); }

.lab-stage { position: relative; width: min(90vw, 1440px); margin: 210px auto 0; }
.lab-window {
  position: relative;
  z-index: 1;
  width: 100%;
  height: min(72vh, 760px);
  min-height: 480px;
  border-radius: 20px;
  overflow: hidden;
  background: radial-gradient(circle at 50% 45%, rgba(26, 47, 251, 0.62), transparent 28%), radial-gradient(circle at 24% 72%, #2c0f7a, transparent 35%), #060714;
  box-shadow: 0 30px 70px rgba(0, 0, 0, 0.18);
  transform-origin: center center;
  will-change: transform;
}
.lab-window::after { content: ''; position: absolute; inset: 0; background: radial-gradient(circle at 65% 38%, rgba(255, 255, 255, 0.12), transparent 24%), radial-gradient(circle at 20% 65%, rgba(26, 47, 251, 0.32), transparent 34%); mix-blend-mode: screen; animation: breathe 9s ease-in-out infinite alternate; pointer-events: none; }
.lab-blue-veil {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(135deg, #1a2ffb, rgba(26, 47, 251, 0.65));
  pointer-events: none;
  mix-blend-mode: color;
}
.lab-noise { position: absolute; inset: -20%; background: conic-gradient(from 30deg at 50% 50%, transparent, rgba(26, 47, 251, 0.7), transparent 30%, rgba(255, 255, 255, 0.25), transparent 55%); filter: blur(22px); animation: spin 12s linear infinite; }
.lab-window-title { position: absolute; z-index: 2; inset: 50% 0 auto; transform: translateY(-50%); text-align: center; color: #fff; font-size: clamp(42px, 8vw, 120px); letter-spacing: -0.07em; line-height: 0.9; }
.lab-window-title a { display: inline-flex; width: clamp(58px, 6vw, 84px); height: clamp(58px, 6vw, 84px); align-items: center; justify-content: center; vertical-align: middle; margin: 0 12px; border-radius: 999px; background: #fff; color: #000; transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1); }
.lab-window-title a span { margin-left: 4px; font: 25px Arial, sans-serif; }
.lab-window-title a:hover { transform: scale(1.12); }
.lab-window-crosses { position: absolute; z-index: 2; left: 0; right: 0; display: flex; justify-content: space-between; color: #000; font: 16px/1 Arial, sans-serif; opacity: 0.9; }
.lab-window-crosses span { display: inline-block; will-change: transform; }
.lab-window-crosses-top { top: -30px; }
.lab-window-crosses-bottom { bottom: -30px; }

.act-3 { padding-top: 170px; padding-bottom: 180px; max-width: 1600px; margin: auto; }
.section-head { display: flex; justify-content: space-between; align-items: end; margin-bottom: 64px; }
.section-head h2 { font-size: clamp(60px, 8vw, 122px); line-height: 0.95; font-weight: 400; letter-spacing: -0.075em; }
.section-head p { font-size: clamp(17px, 1.5vw, 22px); line-height: 1.35; text-align: right; }
.work-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 84px 28px; }
.work-card { display: block; color: #000 !important; }
.work-art { aspect-ratio: 16 / 10; border-radius: 18px; overflow: hidden; position: relative; background: #141519; transition: transform 0.55s cubic-bezier(0.22, 1, 0.36, 1); }
.work-art::after { content: ''; position: absolute; inset: 0; background: linear-gradient(135deg, rgba(26, 47, 251, 0.08), transparent 45%, rgba(0, 0, 0, 0.16)); pointer-events: none; }
.work-art img { display: block; width: 100%; height: 100%; object-fit: cover; filter: saturate(0.92) contrast(1.04); transition: transform 0.65s cubic-bezier(0.22, 1, 0.36, 1), filter 0.6s ease; }
.work-card:hover .work-art { transform: scale(1.025); }
.work-card:hover .work-art img { transform: scale(1.05); filter: saturate(1.08) contrast(1.06); }
.work-label { margin-top: 18px; font: 11px var(--mono); letter-spacing: 0.08em; }
.work-heading {
  margin-top: 9px;
  display: flex;
  align-items: center;
  font-size: clamp(25px, 2.6vw, 40px);
  line-height: 1.08;
  font-weight: 400;
  letter-spacing: -0.045em;
  overflow: hidden;
}
.work-arrow {
  display: inline-block;
  width: 0;
  opacity: 0;
  transform: translateX(-18px);
  transition: width 0.36s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.28s ease, transform 0.36s cubic-bezier(0.22, 1, 0.36, 1);
  color: var(--blue);
  flex-shrink: 0;
}
.work-title-text {
  display: inline-block;
  transition: transform 0.36s cubic-bezier(0.22, 1, 0.36, 1);
}
.work-card:hover .work-arrow {
  width: 1.1em;
  opacity: 1;
  transform: translateX(0);
}
.work-card:hover .work-title-text {
  transform: translateX(2px);
}
.see-all { margin: 90px auto 0; display: flex; width: max-content; }

.act-4 { padding-top: 120px; padding-bottom: 120px; background: transparent; }
.writing-head { max-width: 1440px; margin: auto; display: flex; justify-content: space-between; align-items: end; border-bottom: 1px solid color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 12%), #fff calc(var(--lusion-darkness, 0) * 14%)); padding-bottom: 28px; color: color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 100%), #fff); }
.writing-head h2 { font-size: clamp(62px, 8vw, 108px); line-height: 0.95; font-weight: 400; letter-spacing: -0.07em; }
.writing-head a { color: inherit; font: 11px var(--mono); letter-spacing: 0.08em; padding-bottom: 8px; }
.writing-list { max-width: 1440px; margin: auto; }
.writing-row { min-height: 102px; display: grid; grid-template-columns: 70px minmax(0, 1fr) 300px 28px; align-items: center; gap: 18px; color: color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 100%), #fff) !important; border-bottom: 1px solid color-mix(in srgb, #000 calc((1 - var(--lusion-darkness, 0)) * 12%), #fff calc(var(--lusion-darkness, 0) * 14%)); transition: background 0.25s, color 0.25s, padding 0.25s; }
.writing-row:hover { background: var(--blue); color: #fff !important; padding-inline: 18px; }
.writing-index, .writing-meta { font: 11px var(--mono); letter-spacing: 0.06em; }
.writing-row strong { font-size: clamp(20px, 2vw, 28px); font-weight: 400; letter-spacing: -0.03em; }
.writing-row b { font-size: 21px; font-weight: 400; }
.writing-meta { text-align: right; }
.writing-empty { max-width: 1440px; margin: 45px auto; font: 12px var(--mono); color: color-mix(in srgb, #4a4d5e calc((1 - var(--lusion-darkness, 0)) * 100%), #9a9eb2); letter-spacing: 0.08em; }

/* Expanding Dark 3D Portal bridge between Act 4 and Act 5 */
.portal-bridge {
  position: relative;
  height: 75vh;
  min-height: 460px;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  overflow: hidden;
  padding-top: 64px;
}
.portal-mint-arc {
  position: absolute;
  top: 28px;
  left: 50%;
  width: min(86vw, 1180px);
  height: 360px;
  border-radius: 50% 50% 0 0;
  border: 22px solid #5eead4;
  border-bottom: 0;
  box-shadow: 0 -10px 60px rgba(94, 234, 212, 0.25);
  pointer-events: none;
  will-change: transform, opacity;
}
.portal-dark-slab {
  position: relative;
  z-index: 1;
  width: 100%;
  height: 100%;
  background: #000;
  transform-origin: center bottom;
  box-shadow: 0 -20px 80px rgba(0, 0, 0, 0.35);
  will-change: transform, border-radius;
}

.act-5 {
  height: 360vh;
  min-height: 2400px;
  background: #000;
  color: #fff;
  padding-inline: 0;
  overflow: visible;
  margin-top: -1px;
}
.act-5-stage {
  position: sticky;
  top: 0;
  height: 100vh;
  min-height: 640px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background: #000;
}
.act-5-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
  will-change: opacity;
}
.goal-copy {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  font-size: clamp(42px, 6.8vw, 108px);
  line-height: 1.05;
  font-weight: 400;
  color: #fff;
  transform-origin: center center;
  will-change: transform, opacity, letter-spacing;
  pointer-events: none;
}
.goal-copy span:nth-child(2) { transform: translateX(-9%); }
.goal-copy span:nth-child(3) { transform: translateX(8%); }
.goal-meta {
  position: absolute;
  z-index: 3;
  left: 28px;
  right: 28px;
  bottom: 26px;
  display: flex;
  justify-content: space-between;
  color: #9a9eb2;
  font: 11px var(--mono);
  letter-spacing: 0.08em;
  pointer-events: none;
}

@keyframes hero-in {
  from { opacity: 0; transform: rotateX(16deg) skewY(4deg) translateY(34px); }
  to { opacity: 1; transform: rotateX(0) skewY(0) translateY(0); }
}

@keyframes spin { to { transform: rotate(360deg) scale(1.1); } }
@keyframes breathe { from { opacity: 0.55; transform: scale(0.98); } to { opacity: 0.95; transform: scale(1.04); } }

@media (max-width: 800px) {
  .act-1 { padding-top: 100px; }
  .hero-frame { width: calc(100vw - 32px); height: 56vh; min-height: 360px; }
  .hero-scroll { width: calc(100vw - 32px); }
  .hero-scroll-marks { width: 50px; }
  .act-2 { min-height: 1320px; padding-top: 120px; }
  .act-two-head { grid-template-columns: 1fr; gap: 40px; }
  .act-intro { max-width: 460px; }
  .lab-stage { width: calc(100vw - 32px); margin-top: 150px; }
  .lab-window { min-height: 420px; }
  .section-head { align-items: start; gap: 25px; }
  .section-head p { text-align: left; }
  .work-grid { grid-template-columns: 1fr; gap: 58px; }
  .writing-head h2 { font-size: 54px; }
  .writing-row { grid-template-columns: 38px minmax(0, 1fr) 24px; gap: 10px; min-height: 90px; }
  .writing-meta { grid-column: 2; text-align: left; font-size: 10px; }
  .writing-row b { grid-column: 3; grid-row: 1 / span 2; }
  .act-4 { padding-top: 80px; }
  .portal-bridge { height: 52vh; min-height: 340px; }
  .portal-mint-arc { border-width: 16px; height: 260px; }
  .act-5 { min-height: 2000px; }
  .act-5-stage { min-height: 580px; }
  .desktop-only { display: none; }
}

@media (prefers-reduced-motion: reduce) {
  .lab-noise, .lab-window::after, .hero-title { animation: none; }
  .work-art, .round-cta, .work-arrow, .work-title-text { transition: none; }
}
</style>
