<template>
  <div class="projects-page">
    <div class="projects-inner">
      <section class="showcase-intro">
        <div>
          <span class="editorial-kicker">SELECTED WORK / 04</span>
          <h1>PROJECTS <sup>↘</sup></h1>
        </div>
        <p>把工程、图形和交互放进可以被进入的作品。</p>
      </section>

      <div class="showcase-grid">
        <router-link v-for="project in showcaseProjects" :key="project.slug" :to="`/projects/${project.slug}`" class="showcase-card">
          <div class="showcase-image" :style="{ background: project.theme }">
            <img :src="project.cover" :alt="project.title" />
          </div>
          <div class="showcase-meta">
            <span>{{ project.stack.join(' · ') }}</span>
          </div>
          <h3 class="showcase-heading">
            <span class="showcase-arrow" aria-hidden="true">→</span>
            <span class="showcase-title-text">{{ project.title }}</span>
          </h3>
        </router-link>
      </div>

      <section class="oss-section">
        <div class="oss-head">
          <div>
            <span class="editorial-kicker">OPEN SOURCE ARCHIVE</span>
            <h2>开源仓库</h2>
          </div>
          <div v-if="categories.length > 1" class="cat-filter" role="tablist" aria-label="按分类筛选项目">
            <button
              type="button"
              class="filter-pill"
              :class="{ active: activeCategory === 'ALL' }"
              @click="activeCategory = 'ALL'"
            >
              全部
            </button>
            <button
              v-for="cat in categories"
              :key="cat"
              type="button"
              class="filter-pill"
              :class="{ active: activeCategory === cat }"
              @click="activeCategory = cat"
            >
              {{ cat }}
            </button>
          </div>
        </div>

        <div v-if="loading" class="oss-empty">加载中...</div>
        <div v-else class="oss-list">
          <article v-for="(p, idx) in filteredProjects" :key="p.name" class="oss-row">
            <span class="oss-index">{{ String(idx + 1).padStart(2, '0') }}</span>
            <div class="oss-main">
              <div class="oss-title-line">
                <a class="repo-name" :href="p.url" target="_blank" rel="noopener">{{ p.name }}</a>
                <span v-if="p.badge" class="repo-badge">{{ p.badge }}</span>
                <span v-if="p.category" class="repo-cat">{{ p.category }}</span>
              </div>
              <p class="repo-desc">{{ p.desc }}</p>
              <div v-if="p.tags && p.tags.length" class="repo-tags">
                <span v-for="(t, i) in p.tags" :key="i">{{ t }}</span>
              </div>
            </div>
            <div class="oss-meta">
              <span class="lang"><i :style="{ background: langColor(p.language) }"></i>{{ p.language || '其他' }}</span>
              <span class="repo-updated">{{ p.pushedAt }}</span>
              <a class="repo-github" :href="p.url" target="_blank" rel="noopener">GitHub ↗</a>
            </div>
          </article>
        </div>

        <p class="note">
          语言 / 更新时间为 GitHub API 数据（{{ updatedAt }} 抓取），项目介绍为手动整理。
          <a v-if="user" :href="user.html_url" target="_blank" rel="noopener">去 GitHub 看全部仓库 ↗</a>
        </p>
      </section>
    </div>

    <PhysicsCtaPile />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PhysicsCtaPile from '@/components/motion/PhysicsCtaPile.vue'
import { showcaseProjects } from '@/data/showcaseProjects'

interface Project {
  name: string
  desc: string
  category: string
  badge: string
  featured: boolean
  tags: string[]
  highlights: string[]
  url: string
  language: string
  stars: number
  forks: number
  pushedAt: string
}

const loading = ref(true)
const projects = ref<Project[]>([])
const user = ref<{ login: string; html_url: string } | null>(null)
const updatedAt = ref('')
const activeCategory = ref('ALL')

const categories = computed(() => {
  const set = new Set(projects.value.map((p) => p.category).filter(Boolean))
  return [...set]
})

const filteredProjects = computed(() => {
  if (activeCategory.value === 'ALL') return projects.value
  return projects.value.filter((p) => p.category === activeCategory.value)
})

const LANG_COLORS: Record<string, string> = {
  Java: '#b07219',
  Vue: '#41b883',
  JavaScript: '#f1e05a',
  TypeScript: '#3178c6',
  Python: '#3572A5',
  'Vim Script': '#199f4b',
  HTML: '#e34c26',
  CSS: '#563d7c',
  Shell: '#89e051',
  Go: '#00ADD8',
}

function langColor(lang: string) {
  return LANG_COLORS[lang] || '#86868b'
}

onMounted(async () => {
  try {
    const res = await fetch('/data/github/projects.json')
    const data = await res.json()
    user.value = data.user || null
    updatedAt.value = data.updatedAt || ''
    projects.value = data.projects || []
  } catch {
    // Graceful empty state
  }
  loading.value = false
})
</script>

<style scoped>
.projects-page {
  width: 100%;
  overflow-x: clip;
}

.projects-inner {
  max-width: 1440px;
  margin: 0 auto;
  padding: 0 clamp(22px, 5vw, 72px);
}

.showcase-intro {
  margin: 0 0 58px;
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  gap: 24px;
}

.showcase-intro h1 {
  margin-top: 14px;
  font: 400 clamp(68px, 11.5vw, 168px) / 0.9 'Space Grotesk', sans-serif;
  letter-spacing: -0.075em;
  color: #000;
}

.showcase-intro h1 sup {
  font: 400 0.3em 'Space Grotesk', sans-serif;
  vertical-align: top;
  color: #1a2ffb;
}

.showcase-intro p {
  max-width: 240px;
  font-size: 16px;
  line-height: 1.45;
  color: #4a4d5e;
}

.showcase-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 72px 28px;
  margin-bottom: 120px;
}

.showcase-card {
  display: block;
  color: #000 !important;
}

.showcase-image {
  aspect-ratio: 16 / 10;
  border-radius: 18px;
  overflow: hidden;
}

.showcase-image img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.6s cubic-bezier(0.22, 1, 0.36, 1);
}

.showcase-card:hover .showcase-image img {
  transform: scale(1.045);
}

.showcase-meta {
  margin-top: 16px;
  font: 11px 'IBM Plex Mono', monospace;
  letter-spacing: 0.08em;
  color: #4a4d5e;
}

.showcase-heading {
  margin-top: 9px;
  display: flex;
  align-items: center;
  font: 400 clamp(26px, 2.8vw, 42px) / 1.08 'Space Grotesk', sans-serif;
  letter-spacing: -0.045em;
  overflow: hidden;
}

.showcase-arrow {
  display: inline-block;
  width: 0;
  opacity: 0;
  color: #1a2ffb;
  transform: translateX(-18px);
  transition: width 0.34s cubic-bezier(0.22, 1, 0.36, 1), opacity 0.28s ease, transform 0.34s cubic-bezier(0.22, 1, 0.36, 1);
  flex-shrink: 0;
}

.showcase-title-text {
  display: inline-block;
  transition: transform 0.34s cubic-bezier(0.22, 1, 0.36, 1);
}

.showcase-card:hover .showcase-arrow {
  width: 1.1em;
  opacity: 1;
  transform: translateX(0);
}

.showcase-card:hover .showcase-title-text {
  transform: translateX(2px);
}

/* Editorial hairline Open Source Archive */
.oss-section {
  padding: 20px 0 90px;
}

.oss-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 20px;
  padding-bottom: 24px;
  border-bottom: 1px solid rgba(0, 0, 0, 0.12);
}

.oss-head h2 {
  margin-top: 10px;
  font: 400 clamp(38px, 5vw, 68px) / 1 'Space Grotesk', sans-serif;
  letter-spacing: -0.055em;
  color: #000;
}

.cat-filter {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.filter-pill {
  padding: 7px 16px;
  border-radius: 999px;
  border: 1px solid rgba(0, 0, 0, 0.14);
  background: transparent;
  color: #4a4d5e;
  font: 500 12px 'IBM Plex Mono', monospace;
  cursor: pointer;
  transition: all 0.22s ease;
}

.filter-pill:hover {
  color: #000;
  border-color: #000;
}

.filter-pill.active {
  background: #000;
  border-color: #000;
  color: #fff;
}

.oss-empty {
  padding: 48px 0;
  font: 12px 'IBM Plex Mono', monospace;
  color: #74788b;
}

.oss-list {
  display: grid;
}

.oss-row {
  display: grid;
  grid-template-columns: 56px minmax(0, 1fr) 220px;
  gap: 24px;
  padding: 28px 0;
  border-bottom: 1px solid rgba(0, 0, 0, 0.12);
  align-items: start;
  transition: background 0.22s ease, padding-inline 0.22s ease;
}

.oss-row:hover {
  background: rgba(26, 47, 251, 0.04);
  padding-inline: 14px;
}

.oss-index {
  font: 11px 'IBM Plex Mono', monospace;
  letter-spacing: 0.08em;
  color: #74788b;
  padding-top: 6px;
}

.oss-title-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.repo-name {
  font: 400 clamp(22px, 2.2vw, 30px) / 1.15 'Space Grotesk', sans-serif;
  letter-spacing: -0.03em;
  color: #000 !important;
}

.repo-name:hover {
  color: #1a2ffb !important;
}

.repo-badge {
  font: 500 10.5px 'IBM Plex Mono', monospace;
  color: #fff;
  background: #1a2ffb;
  border-radius: 999px;
  padding: 3px 10px;
}

.repo-cat {
  font: 11px 'IBM Plex Mono', monospace;
  color: #4a4d5e;
  border: 1px solid rgba(0, 0, 0, 0.14);
  border-radius: 999px;
  padding: 2px 10px;
}

.repo-desc {
  margin-top: 8px;
  font-size: 14.5px;
  line-height: 1.65;
  color: #4a4d5e;
  max-width: 68ch;
}

.repo-tags {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  font: 11px 'IBM Plex Mono', monospace;
  color: #74788b;
}

.repo-tags span::after {
  content: '·';
  margin-left: 8px;
  opacity: 0.5;
}

.repo-tags span:last-child::after {
  content: '';
  margin-left: 0;
}

.oss-meta {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
  font: 11.5px 'IBM Plex Mono', monospace;
  color: #74788b;
  padding-top: 6px;
}

.lang {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #000;
}

.lang i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  display: inline-block;
}

.repo-github {
  color: #1a2ffb !important;
  font-weight: 500;
}

.note {
  margin-top: 26px;
  font: 12px/1.7 'IBM Plex Mono', monospace;
  color: #74788b;
}

.note a {
  color: #1a2ffb !important;
  margin-left: 6px;
}

@media (max-width: 820px) {
  .showcase-grid {
    grid-template-columns: 1fr;
    gap: 52px;
  }
  .showcase-intro {
    display: block;
  }
  .showcase-intro p {
    margin-top: 20px;
  }
  .oss-row {
    grid-template-columns: 1fr;
    gap: 12px;
  }
  .oss-meta {
    flex-direction: row;
    align-items: center;
    justify-content: flex-start;
    gap: 16px;
  }
}
</style>
