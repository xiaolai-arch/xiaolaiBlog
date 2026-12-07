<template>
  <div class="archives-page apple-container-narrow">
    <header class="apple-page-head archives-head">
      <div class="head-row">
        <h1>归档</h1>
        <span class="count-pill">共 {{ count }} 篇</span>
      </div>
      <p>按时间线整理的全部公开文章。</p>
    </header>

    <div v-if="loading" class="apple-state-card">加载中...</div>
    <div v-else-if="!count" class="apple-state-card">暂无已发布的文章。</div>
    <div v-else class="archive-groups">
      <section v-for="(articles, ym) in archives" :key="ym" class="apple-card archive-month">
        <div class="month-head">
          <h2>{{ ym }}</h2>
          <span class="month-count">{{ articles.length }} 篇</span>
        </div>
        <ul class="archive-list">
          <li v-for="article in articles" :key="article.id" class="archive-row">
            <router-link :to="`/articles/${article.slug}`" class="archive-link">
              <span class="archive-date">{{ formatDate(article.createTime) }}</span>
              <span class="archive-title">{{ article.title }}</span>
              <span class="archive-chevron" aria-hidden="true">›</span>
            </router-link>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { articleApi } from '@/api'
import dayjs from 'dayjs'

const archives = ref<Record<string, any[]>>({})
const loading = ref(true)
const count = computed(() => Object.values(archives.value).reduce((sum, list) => sum + list.length, 0))

onMounted(async () => {
  try {
    const res = await articleApi.getArchives()
    if (res.data.code === 200) {
      archives.value = res.data.data.archives || {}
    }
  } catch (_) {}
  loading.value = false
})

function formatDate(d: string) { return dayjs(d).format('MM-DD') }
</script>

<style scoped>
.head-row {
  display: flex;
  align-items: baseline;
  gap: 14px;
  flex-wrap: wrap;
}

.count-pill {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  background: var(--card-bg);
  padding: 5px 14px;
  border-radius: 999px;
  box-shadow: var(--apple-shadow-rest);
}

.archive-groups {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.archive-month {
  padding: 28px 32px;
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
  font-size: 20px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.month-count {
  font-size: 13px;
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
  gap: 18px;
  padding: 14px 4px;
  color: var(--text-primary);
  transition: color 300ms var(--apple-ease), transform 300ms var(--apple-ease);
}

.archive-link:hover {
  color: var(--accent-color);
  transform: translateX(3px);
}

.archive-date {
  font-size: 13px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
  min-width: 46px;
  flex-shrink: 0;
}

.archive-title {
  flex: 1;
  font-size: 15.5px;
  font-weight: 500;
  line-height: 1.45;
}

.archive-chevron {
  font-size: 18px;
  color: var(--text-muted);
  transition: color 300ms var(--apple-ease), transform 300ms var(--apple-ease);
}

.archive-link:hover .archive-chevron {
  color: var(--accent-color);
  transform: translateX(2px);
}

@media (max-width: 768px) {
  .archive-month {
    padding: 22px 20px;
  }

  .archive-link {
    gap: 12px;
  }
}
</style>
