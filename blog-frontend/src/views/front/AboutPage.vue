<template>
  <div class="about-page">
    <!-- ACT I: Continuous Deep Space Black (#000000 / #050509) -->
    <div class="about-act-dark">
      <AboutParticleStage />

      <section class="dark-editorial-stage">
        <div class="about-inner editorial-grid">
          <div class="editorial-left">
            <div class="profile-meta-row">
              <div class="avatar"><img :src="avatarUrl" alt="咲来头像" /></div>
              <div>
                <span class="dark-kicker">PROFILE · ABOUT ME</span>
                <h2>咲来</h2>
                <p class="about-lead">
                  {{ description || 'CV 出身、正在转向全栈与 AI Agent 方向的开发者。这里记录学习笔记、项目实践和一些还没整理完的想法。' }}
                </p>
              </div>
            </div>

            <div class="focus-panel">
              <div class="focus-copy">
                <span class="dark-kicker">FOCUS / {{ String(focusIndex + 1).padStart(2, '0') }} — 04</span>
                <h3>{{ focusItems[focusIndex].title }}</h3>
                <p>{{ focusItems[focusIndex].copy }}</p>
              </div>
              <button
                class="focus-cursor"
                type="button"
                aria-label="切换个人方向"
                @click="focusIndex = (focusIndex + 1) % focusItems.length"
              >
                →
              </button>
            </div>

            <ul class="now-list">
              <li><strong>转型进行时</strong> — 从 Java 后端开发工程师转向全栈工程师</li>
              <li><strong>AI Agent 开发</strong> — 当前在做 Claude / Codex 的 Skills 开发</li>
              <li><strong>创意工程</strong> — 用 Three.js、GLSL 着色器与离线渲染管线打磨数字花园</li>
            </ul>
          </div>

          <div class="editorial-right">
            <InteractiveBadge3D />
            <p class="badge-tip">移动指针可交互倾斜 · 3D 金属磨砂工牌</p>
          </div>
        </div>
      </section>

      <section class="tech-marquee" aria-label="技术栈滚动展示">
        <div v-for="row in marqueeRows" :key="row" class="marquee-row" :class="{ reverse: row === 2 }">
          <span v-for="(item, itemIndex) in marqueeItemsDouble" :key="`${row}-${itemIndex}`">{{ item }}</span>
        </div>
      </section>

      <section class="dark-watermark-section">
        <div class="watermark-text" aria-hidden="true">CREATIVE<br />ENGINEER</div>
        <div class="about-inner watermark-foreground">
          <div class="stack-header">
            <span class="dark-kicker">TECH STACK · TOOLKIT</span>
            <h2>技术栈与工程体系</h2>
          </div>

          <div class="stack-dark-grid">
            <div v-for="group in stackGroups" :key="group.label" class="stack-dark-group">
              <p class="stack-dark-label">{{ group.label }}</p>
              <div class="stack-pills">
                <component
                  :is="t.href ? 'a' : 'span'"
                  v-for="t in group.items"
                  :key="t.name"
                  :href="t.href || undefined"
                  :target="t.href && t.href.startsWith('http') ? '_blank' : undefined"
                  :rel="t.href && t.href.startsWith('http') ? 'noopener' : undefined"
                  class="stack-pill-dark"
                  :class="{ clickable: !!t.href }"
                >
                  <svg v-if="t.icon" viewBox="0 0 24 24" aria-hidden="true"><path :d="techIconPaths[t.icon]" /></svg>
                  {{ t.name }}
                </component>
              </div>
            </div>
          </div>

          <div v-if="githubUser" class="dark-github-wrap">
            <GithubActivity :user="githubUser" />
          </div>

          <div v-if="content && !loading" class="dark-bio-card">
            <div class="dark-markdown markdown-body" v-html="sanitizedContent"></div>
          </div>
        </div>
      </section>
    </div>

    <!-- ACT II: Continuous Full-Bleed Electric Blue (#1A2FFB) -->
    <div class="about-act-blue">
      <section class="specialty-section">
        <div class="about-inner specialty-grid">
          <div class="specialty-intro">
            <span class="blue-kicker">CAPABILITIES · 04</span>
            <h2>把每一层技术<br />做成可感知的体验。</h2>
            <p class="specialty-hint">悬停或点击卡片翻面查看核心能力。</p>
          </div>
          <div class="specialty-cards">
            <article
              v-for="(item, index) in specialties"
              :key="item.title"
              class="specialty-card"
              :class="{ flipped: flippedIndex === index }"
              :style="{ '--i': index }"
              tabindex="0"
              role="button"
              :aria-pressed="flippedIndex === index"
              @click="toggleCard(index)"
              @keydown.enter.prevent="toggleCard(index)"
              @keydown.space.prevent="toggleCard(index)"
            >
              <div class="specialty-card-inner">
                <div class="specialty-back">
                  <span class="card-corner">0{{ index + 1 }}</span>
                  <div class="card-back-motif">+</div>
                  <span class="card-corner card-corner-br">0{{ index + 1 }}</span>
                </div>
                <div class="specialty-face">
                  <span class="card-corner">0{{ index + 1 }}</span>
                  <div class="face-body">
                    <strong>{{ item.title }}</strong>
                    <p>{{ item.copy }}</p>
                    <ul class="face-points">
                      <li v-for="pt in item.points" :key="pt">{{ pt }}</li>
                    </ul>
                  </div>
                  <span class="card-corner card-corner-br">{{ item.tag }}</span>
                </div>
              </div>
            </article>
          </div>
        </div>
      </section>

      <BlueParticleSea />
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DOMPurify from 'dompurify'
import { siteApi } from '@/api'
import { techIconPaths } from '@/data/techIcons'
import GithubActivity from '@/components/GithubActivity.vue'
import InteractiveBadge3D from '@/components/motion/InteractiveBadge3D.vue'
import AboutParticleStage from '@/components/motion/AboutParticleStage.vue'
import BlueParticleSea from '@/components/motion/BlueParticleSea.vue'
import avatarUrl from '@/assets/avatar.png'

const content = ref('')
const loading = ref(true)
const description = ref('')
const github = ref('')
const email = ref('')
const focusIndex = ref(0)
const flippedIndex = ref<number | null>(null)

const marqueeRows = [1, 2, 3]
const marqueeItems = [
  'VUE 3', 'TYPESCRIPT', 'THREE.JS', 'GLSL', 'JAVA', 'SPRING BOOT',
  'MYSQL', 'REDIS', 'DOCKER', 'CLAUDE CODE', 'CODEX', 'PLAYWRIGHT',
]
const marqueeItemsDouble = [...marqueeItems, ...marqueeItems]

const specialties = [
  {
    title: '后端架构',
    tag: 'BACKEND',
    copy: 'Spring Boot API、数据建模与可靠的业务系统。',
    points: ['RESTful API 与安全鉴权', 'MySQL / Redis 性能优化', 'Docker 自动化部署'],
  },
  {
    title: '前端交互',
    tag: 'FRONTEND',
    copy: 'Vue 3、TypeScript 与流畅的产品级界面。',
    points: ['组件架构与状态管理', '60fps 滚动与微交互', '响应式与无障碍体验'],
  },
  {
    title: 'AI Agent',
    tag: 'AGENT',
    copy: '把 Skills、工具调用和自动化流程变成生产力。',
    points: ['Claude / Codex 工作流', '多智能体编排与工具链', '端到端任务自动化'],
  },
  {
    title: '创意图形',
    tag: 'CREATIVE',
    copy: 'Three.js、GLSL、物理与声音组成的数字空间。',
    points: ['WebGL 实时着色器', '刚体物理与粒子系统', '程序化 Web Audio 反馈'],
  },
]

const focusItems = [
  { title: 'CV 视觉出身', copy: '从图像、空间和观察开始，持续把视觉经验带回工程。' },
  { title: 'Java 后端工程', copy: 'Spring Boot、数据建模与可靠的业务系统是长期积累。' },
  { title: '全栈与 AI Agent Skills', copy: '让工具调用、自动化流程和可复用能力真正进入日常工作。' },
  { title: 'Three.js 与创意图形', copy: '用 WebGL、GLSL、物理和声音创造可以被进入的数字空间。' },
]

function toggleCard(index: number) {
  flippedIndex.value = flippedIndex.value === index ? null : index
}

const sanitizedContent = computed(() => {
  const html = DOMPurify.sanitize(content.value, {
    USE_PROFILES: { html: true },
    FORBID_TAGS: ['form', 'input', 'button', 'style'],
    FORBID_ATTR: ['style'],
  })
  const doc = new DOMParser().parseFromString(html, 'text/html')
  doc.querySelectorAll('a[target="_blank"]').forEach((link) => {
    link.setAttribute('rel', 'noopener noreferrer')
  })
  return doc.body.innerHTML
})

const githubUser = computed(() => {
  const m = github.value.match(/github\.com\/([A-Za-z0-9-]+)/)
  return m ? m[1] : ''
})

interface StackItem { name: string; icon?: string; href?: string }
const stackGroups = computed<Array<{ label: string; items: StackItem[] }>>(() => [
  {
    label: '前端',
    items: [
      { name: 'Vue 3', icon: 'vue' },
      { name: 'Vue Router' },
      { name: 'Pinia' },
      { name: 'TypeScript', icon: 'ts' },
      { name: 'Vite', icon: 'vite' },
      { name: 'Three.js', icon: 'three' },
    ],
  },
  {
    label: '后端',
    items: [
      { name: 'Java', icon: 'java' },
      { name: 'Spring Boot', icon: 'spring' },
      { name: 'Spring Cloud' },
      { name: 'MyBatis-Plus' },
      { name: 'MySQL', icon: 'mysql' },
      { name: 'Redis', icon: 'redis' },
      { name: 'Docker', icon: 'docker' },
    ],
  },
  {
    label: 'AI 工具',
    items: [
      { name: 'Claude Code', icon: 'claude' },
      { name: 'Codex', icon: 'openai' },
      { name: 'Skills 开发' },
      { name: 'Python', icon: 'python' },
      { name: 'PyTorch', icon: 'pytorch' },
    ],
  },
  {
    label: '数据采集与联系',
    items: [
      { name: 'Scrapy', icon: 'scrapy' },
      { name: 'Playwright' },
      ...(github.value ? [{ name: 'GitHub', icon: 'github', href: github.value }] : []),
      ...(email.value ? [{ name: '邮箱', href: `mailto:${email.value}` }] : []),
    ],
  },
])

onMounted(async () => {
  try {
    const [aboutRes, configRes] = await Promise.all([siteApi.getAbout(), siteApi.getConfig()])
    if (aboutRes.data.code === 200) {
      content.value = aboutRes.data.data.content || ''
    }
    if (configRes.data.code === 200) {
      const config = configRes.data.data
      description.value = config.site_description || config.site_subtitle || ''
      github.value = config.social_github || ''
      email.value = config.social_email || ''
    }
  } catch {
    // Silent graceful fallback to real personal summary
    content.value = ''
    description.value = 'CV 出身、正在转向全栈与 AI Agent 方向的开发者。这里记录学习笔记、项目实践和一些还没整理完的想法。'
  }
  loading.value = false
})
</script>

<style scoped>
.about-page {
  width: 100%;
  overflow-x: clip;
  background: #000;
}

.about-inner {
  max-width: 1320px;
  margin: 0 auto;
  padding-inline: clamp(22px, 5vw, 64px);
}

/* ACT I — Continuous Deep Space Black */
.about-act-dark {
  background: #000;
  color: #fff;
}

.dark-kicker {
  display: inline-block;
  font: 500 11px/1.2 'IBM Plex Mono', monospace;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: #9a9eb2;
}

.dark-editorial-stage {
  background: linear-gradient(180deg, #000 0%, #05060b 100%);
  padding: clamp(80px, 10vw, 130px) 0 clamp(60px, 8vw, 100px);
}

.editorial-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.35fr) minmax(260px, 0.75fr);
  gap: clamp(36px, 6vw, 84px);
  align-items: center;
}

.editorial-left {
  display: flex;
  flex-direction: column;
  gap: 44px;
}

.profile-meta-row {
  display: flex;
  gap: 24px;
  align-items: center;
}

.profile-meta-row h2 {
  margin-top: 8px;
  font: 400 clamp(28px, 3vw, 40px)/1.1 'Space Grotesk', sans-serif;
  letter-spacing: -0.04em;
  color: #ffffff !important;
}

.avatar {
  width: 84px;
  height: 84px;
  border-radius: 50%;
  overflow: hidden;
  flex: none;
  border: 2px solid rgba(255, 255, 255, 0.2);
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.about-lead {
  margin-top: 10px;
  font-size: 16px;
  line-height: 1.65;
  color: #b8bdd0;
  max-width: 52ch;
}

.focus-panel {
  position: relative;
  padding: 36px 0;
  border-top: 1px solid rgba(255, 255, 255, 0.12);
  border-bottom: 1px solid rgba(255, 255, 255, 0.12);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
}

.focus-copy h3 {
  margin: 16px 0 12px;
  font: 400 clamp(36px, 5.2vw, 72px)/1.08 'Space Grotesk', sans-serif;
  letter-spacing: -0.055em;
  color: #ffffff !important;
}

.focus-copy p {
  font-size: clamp(16px, 1.5vw, 20px);
  line-height: 1.5;
  color: #c6cadb;
  max-width: 40ch;
}

.focus-cursor {
  flex: none;
  width: clamp(84px, 9vw, 128px);
  height: clamp(84px, 9vw, 128px);
  border: 0;
  border-radius: 50%;
  background: #1a2ffb;
  color: #fff;
  font-size: 40px;
  cursor: pointer;
  transition: transform 0.35s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.35s ease;
}

.focus-cursor:hover {
  transform: scale(1.1) rotate(-10deg);
  box-shadow: 0 0 0 14px rgba(26, 47, 251, 0.22);
}

.now-list {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 12px;
}

.now-list li {
  font-size: 14.5px;
  line-height: 1.65;
  color: #a3a8bd;
  padding-left: 16px;
  position: relative;
}

.now-list li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #1a2ffb;
}

.now-list strong {
  color: #ffffff;
  font-weight: 500;
}

.editorial-right {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.badge-tip {
  text-align: center;
  font: 11px 'IBM Plex Mono', monospace;
  color: #888da3;
}

.tech-marquee {
  width: 100%;
  overflow: hidden;
  background: #000;
  color: #fff;
  padding: 48px 0;
  display: grid;
  gap: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.marquee-row {
  display: flex;
  gap: 28px;
  width: max-content;
  animation: marquee-left 30s linear infinite;
}

.marquee-row.reverse {
  animation-name: marquee-right;
}

.marquee-row span {
  font: 400 clamp(24px, 3vw, 44px)/1 'Space Grotesk', sans-serif;
  letter-spacing: -0.05em;
  white-space: nowrap;
  color: #fff;
}

.marquee-row span::after {
  content: '✦';
  color: #1a2ffb;
  margin-left: 28px;
}

@keyframes marquee-left {
  from { transform: translateX(0); }
  to { transform: translateX(-50%); }
}

@keyframes marquee-right {
  from { transform: translateX(-50%); }
  to { transform: translateX(0); }
}

.dark-watermark-section {
  position: relative;
  overflow: hidden;
  background: #05060b;
  padding: clamp(90px, 11vw, 150px) 0;
}

.watermark-text {
  position: absolute;
  top: 40px;
  left: 50%;
  transform: translateX(-50%);
  text-align: center;
  font: 400 clamp(84px, 16vw, 240px)/0.86 'Space Grotesk', sans-serif;
  letter-spacing: -0.07em;
  color: rgba(255, 255, 255, 0.04);
  white-space: nowrap;
  pointer-events: none;
  user-select: none;
}

.watermark-foreground {
  position: relative;
  z-index: 1;
}

.stack-header h2 {
  margin-top: 12px;
  font: 400 clamp(36px, 5vw, 68px)/1.05 'Space Grotesk', sans-serif;
  letter-spacing: -0.05em;
  color: #ffffff !important;
}

.stack-dark-grid {
  margin-top: 48px;
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 28px;
}

.stack-dark-group {
  padding: 28px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.1);
}

.stack-dark-label {
  font: 500 11.5px 'IBM Plex Mono', monospace;
  letter-spacing: 0.1em;
  color: #9a9eb2;
  margin-bottom: 16px;
}

.stack-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.stack-pill-dark {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 14px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  font: 500 12.5px 'IBM Plex Mono', monospace;
  color: #eef0f7;
  transition: transform 0.25s ease, background 0.22s ease, border-color 0.22s ease;
}

.stack-pill-dark.clickable:hover {
  background: #1a2ffb;
  border-color: #1a2ffb;
  color: #fff;
  transform: translateY(-2px);
}

.stack-pill-dark svg {
  width: 15px;
  height: 15px;
  fill: currentColor;
  opacity: 0.85;
  flex-shrink: 0;
}

.dark-github-wrap,
.dark-bio-card {
  margin-top: 32px;
  padding: 28px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.04);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: #d7dbe8;
}

.dark-markdown {
  color: #d7dbe8;
}

/* ACT II — Continuous Full-Bleed Electric Blue (#1A2FFB) */
.about-act-blue {
  background: #1a2ffb;
  color: #fff;
}

.specialty-section {
  padding: clamp(96px, 12vw, 150px) 0 clamp(60px, 8vw, 100px);
  background: #1a2ffb;
  color: #fff;
}

.specialty-grid {
  display: grid;
  grid-template-columns: minmax(260px, 0.82fr) minmax(0, 1.18fr);
  gap: clamp(36px, 6vw, 84px);
  align-items: center;
}

.blue-kicker {
  display: inline-block;
  font: 500 11px/1.2 'IBM Plex Mono', monospace;
  letter-spacing: 0.12em;
  text-transform: uppercase;
  color: rgba(255, 255, 255, 0.78) !important;
}

.specialty-section h2 {
  margin-top: 18px;
  font: 400 clamp(40px, 5.4vw, 76px)/1.08 'Space Grotesk', sans-serif;
  letter-spacing: -0.055em;
  color: #ffffff !important;
}

.specialty-hint {
  margin-top: 20px;
  font: 12px 'IBM Plex Mono', monospace;
  letter-spacing: 0.04em;
  color: rgba(255, 255, 255, 0.78);
}

.specialty-cards {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 18px;
  perspective: 1200px;
}

.specialty-card {
  min-height: 270px;
  background: transparent;
  border: 0;
  padding: 0;
  cursor: pointer;
  transform: rotate(calc((var(--i) - 1.5) * 2deg));
  transition: transform 0.4s cubic-bezier(0.22, 1, 0.36, 1);
}

.specialty-card:hover,
.specialty-card:focus-visible,
.specialty-card.flipped {
  transform: rotate(0deg) translateY(-6px);
  outline: none;
}

.specialty-card-inner {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 270px;
  transform-style: preserve-3d;
  transition: transform 0.65s cubic-bezier(0.22, 1, 0.36, 1);
}

.specialty-card:hover .specialty-card-inner,
.specialty-card:focus-visible .specialty-card-inner,
.specialty-card.flipped .specialty-card-inner {
  transform: rotateY(180deg);
}

.specialty-back,
.specialty-face {
  position: absolute;
  inset: 0;
  padding: 22px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  border-radius: 14px;
  backface-visibility: hidden;
}

.specialty-back {
  background: #0d1699;
  color: #fff;
  border: 1px solid rgba(255, 255, 255, 0.42);
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.08) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.08) 1px, transparent 1px);
  background-size: 28px 28px;
}

.card-back-motif {
  align-self: center;
  font: 300 72px/1 'Space Grotesk', sans-serif;
  color: #fff;
}

.specialty-face {
  background: #ffffff;
  color: #111115;
  transform: rotateY(180deg);
  box-shadow: 0 24px 60px rgba(0, 0, 0, 0.22);
}

.card-corner {
  font: 500 11px/1 'IBM Plex Mono', monospace;
  letter-spacing: 0.08em;
  opacity: 0.7;
}

.card-corner-br {
  align-self: flex-end;
  transform: rotate(180deg);
}

.face-body strong {
  display: block;
  font: 500 28px/1.15 'Space Grotesk', sans-serif;
  letter-spacing: -0.04em;
  color: #111115;
}

.face-body p {
  margin-top: 8px;
  font-size: 13.5px;
  line-height: 1.5;
  color: #4a4d5e;
}

.face-points {
  margin: 12px 0 0;
  padding-left: 16px;
  font: 12px/1.6 'IBM Plex Mono', monospace;
  color: #1a2ffb;
}

@media (max-width: 920px) {
  .editorial-grid,
  .specialty-grid,
  .stack-dark-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .profile-meta-row,
  .focus-panel {
    flex-direction: column;
    align-items: flex-start;
  }
  .specialty-cards {
    grid-template-columns: 1fr;
  }
}

@media (prefers-reduced-motion: reduce) {
  .marquee-row { animation: none; }
  .specialty-card-inner, .specialty-card { transition: none; }
}
</style>
