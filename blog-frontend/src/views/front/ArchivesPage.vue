<template>
  <div class="archives-page apple-container-narrow">
    <header class="apple-page-head archives-head">
      <span class="editorial-kicker">Writing Archive</span>
      <div class="head-row">
        <h1>归档</h1>
        <span class="count-pill">共 {{ totalCount }} 篇</span>
      </div>
      <p>按时间线整理的全部公开文章，支持年份筛选与本地阅读进度标记。</p>
    </header>

    <div v-if="years.length > 1" class="year-filter" role="tablist" aria-label="按年份筛选">
      <button
        type="button"
        class="year-pill"
        :class="{ active: activeYear === 'ALL' }"
        @click="activeYear = 'ALL'"
      >
        全部
      </button>
      <button
        v-for="y in years"
        :key="y"
        type="button"
        class="year-pill"
        :class="{ active: activeYear === y }"
        @click="activeYear = y"
      >
        {{ y }}
      </button>
    </div>

    <div v-if="loading" class="apple-state-card">加载中...</div>
    <div v-else-if="!totalCount" class="apple-state-card">暂无已发布的文章。</div>
    <div v-else class="archive-groups">
      <SpotlightCard
        v-for="(articles, ym) in filteredArchives"
        :key="ym"
        class="archive-month"
        padding="26px 30px"
      >
        <div class="month-head">
          <h2>{{ ym }}</h2>
          <span class="month-count">{{ articles.length }} 篇</span>
        </div>
        <ul class="archive-list">
          <li v-for="article in articles" :key="article.id" class="archive-row">
            <router-link :to="`/articles/${article.slug}`" class="archive-link">
              <span class="archive-date">{{ formatDate(article.createTime) }}</span>
              <span class="archive-title">{{ article.title }}</span>
              <span v-if="readMap[article.slug]" class="read-badge">已读</span>
              <span class="archive-chevron" aria-hidden="true">›</span>
            </router-link>
          </li>
        </ul>
      </SpotlightCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import dayjs from 'dayjs'
import { articleApi } from '@/api'
import { accountKey } from '@/utils/accountStorage'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const archives = ref<Record<string, any[]>>({})
const loading = ref(true)
const activeYear = ref<string>('ALL')
const readMap = ref<Record<string, boolean>>({})

try {
  readMap.value = JSON.parse(localStorage.getItem(accountKey('articles:read')) || '{}')
} catch {
  readMap.value = {}
}

const totalCount = computed(() =>
  Object.values(archives.value).reduce((sum, list) => sum + list.length, 0),
)

const years = computed(() => {
  const set = new Set(Object.keys(archives.value).map((ym) => ym.slice(0, 4)))
  return Array.from(set).sort((a, b) => b.localeCompare(a))
})

const filteredArchives = computed(() => {
  if (activeYear.value === 'ALL') return archives.value
  const out: Record<string, any[]> = {}
  for (const [ym, list] of Object.entries(archives.value)) {
    if (ym.startsWith(activeYear.value)) out[ym] = list
  }
  return out
})

onMounted(async () => {
  try {
    const res = await articleApi.getArchives()
    if (res.data.code === 200) {
      archives.value = res.data.data.archives || {}
    }
  } catch {
    // Empty state fallback
  }
  loading.value = false
})

function formatDate(d: string) {
  return dayjs(d).format('MM-DD')
}
</script>

<style scoped>
.head-row {
  margin-top: 8px;
  display: flex;
  align-items: baseline;
  gap: 14px;
  flex-wrap: wrap;
}

.count-pill {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  background: var(--glass-bg);
  border: 1px solid var(--glass-ring);
  padding: 5px 14px;
  border-radius: 999px;
  box-shadow: var(--glass-highlight);
}

.year-filter {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 24px;
}

.year-pill {
  padding: 7px 16px;
  border-radius: 999px;
  border: 1px solid var(--glass-ring);
  background: var(--card-bg);
  color: var(--text-secondary);
  font-family: var(--font-mono);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: all 220ms var(--ease-spring);
}

.year-pill:hover {
  color: var(--accent-color);
  border-color: var(--glass-spot-edge);
}

.year-pill.active {
  background: var(--accent-color);
  border-color: var(--accent-color);
  color: #ffffff;
  box-shadow: var(--apple-shadow-btn);
}

.archive-groups {
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.month-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding-bottom: 14px;
  border-bottom: 1px solid var(--border-color);
  margin-bottom: 6px;
}

.month-head h2 {
  font-family: var(--font-mono);
  font-size: 19px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.month-count {
  font-size: 12.5px;
  color: var(--text-muted);
}

.archive-list {
  list-style: none;
}

.archive-row + .archive-row {
  border-top: 1px solid var(--border-color);
}

.archive-link {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 14px 6px;
  margin: 0 -6px;
  border-radius: 12px;
  color: var(--text-primary);
  transition: background-color 180ms ease, color 220ms ease, transform 240ms var(--ease-spring);
}

.archive-link:hover {
  background: color-mix(in srgb, var(--text-primary) 4%, transparent);
  color: var(--accent-color);
  transform: translateX(3px);
}

.archive-date {
  font-family: var(--font-mono);
  font-size: 12.5px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
  min-width: 50px;
  flex-shrink: 0;
}

.archive-title {
  flex: 1;
  font-size: 15.5px;
  font-weight: 500;
  line-height: 1.45;
}

.read-badge {
  font-size: 11px;
  font-weight: 500;
  color: #16a34a;
  background: rgba(52, 199, 89, 0.14);
  padding: 2px 9px;
  border-radius: 999px;
  flex-shrink: 0;
}

.archive-chevron {
  font-size: 18px;
  color: var(--text-muted);
  transition: color 220ms ease, transform 220ms ease;
}

.archive-link:hover .archive-chevron {
  color: var(--accent-color);
  transform: translateX(2px);
}

@media (max-width: 768px) {
  .archive-link {
    gap: 12px;
  }
}
</style>
