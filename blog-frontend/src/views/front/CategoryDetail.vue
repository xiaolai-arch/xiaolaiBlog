<template>
  <div class="category-detail apple-container-narrow">
    <header class="apple-page-head">
      <router-link to="/categories" class="back-link">‹ 全部分类</router-link>
      <div class="head-row">
        <h1>{{ category?.name || '分类' }}</h1>
        <span v-if="!loading" class="count-pill">{{ total }} 篇</span>
      </div>
      <p v-if="category?.description">{{ category.description }}</p>
    </header>

    <div v-if="loading" class="apple-state-card">加载中...</div>
    <div v-else-if="!articles.length" class="apple-state-card">该分类下暂无公开文章。</div>
    <template v-else>
      <div class="article-list">
        <SpotlightCard
          v-for="article in articles"
          :key="article.id"
          :to="`/articles/${article.slug}`"
          interactive
          padding="26px 30px"
          class="article-card-item"
        >
          <div class="card-meta">
            <span class="date">{{ formatDate(article.createTime) }}</span>
          </div>
          <h2 class="card-title">{{ article.title }}</h2>
          <p v-if="article.summary" class="card-summary">{{ article.summary }}</p>
          <span class="read-more">阅读全文 ›</span>
        </SpotlightCard>
      </div>

      <div class="pagination" v-if="total > size">
        <el-pagination
          v-model:current-page="page"
          :page-size="size"
          :total="total"
          layout="prev, pager, next"
          @current-change="onPageChange"
          background
          small
        />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { articleApi, categoryApi } from '@/api'
import dayjs from 'dayjs'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const route = useRoute()
const articles = ref<any[]>([])
const category = ref<any>(null)
const loading = ref(true)
const page = ref(1)
const size = ref(10)
const total = ref(0)

onMounted(async () => {
  await loadCategory()
  await loadArticles()
})

watch(() => route.params.slug, () => { page.value = 1; loadCategory(); loadArticles() })

async function loadCategory() {
  try {
    const res = await categoryApi.getList()
    if (res.data.code === 200) {
      category.value = res.data.data.find((c: any) => c.slug === route.params.slug)
    }
  } catch (_) {}
}

async function loadArticles() {
  loading.value = true
  try {
    const res = await articleApi.getList({ page: page.value, size: size.value, category: route.params.slug })
    if (res.data.code === 200) {
      articles.value = res.data.data.list
      total.value = res.data.data.total
    }
  } catch (_) {}
  loading.value = false
}

function onPageChange(p: number) {
  page.value = p
  loadArticles()
  window.scrollTo(0, 0)
}

function formatDate(d: string) { return dayjs(d).format('YYYY-MM-DD') }
</script>

<style scoped>
.back-link {
  display: inline-block;
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 500;
  color: var(--accent-color);
}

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
  background: var(--glass-bg);
  border: 1px solid var(--glass-ring);
  padding: 5px 14px;
  border-radius: 999px;
  box-shadow: var(--glass-highlight);
}

.article-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.article-card-item {
  width: 100%;
}

.article-card-item :deep(.spotlight-inner) {
  gap: 10px;
}

.card-meta {
  font-size: 13px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}

.card-title {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
  color: var(--text-primary);
}

.card-summary {
  color: var(--text-secondary);
  font-size: 15px;
  line-height: 1.6;
}

.read-more {
  margin-top: 4px;
  font-size: 14px;
  font-weight: 500;
  color: var(--accent-color);
}

.pagination {
  display: flex;
  justify-content: center;
  padding: 36px 0 8px;
}

@media (max-width: 768px) {
  .article-card-item {
    padding: 22px 20px;
  }
}
</style>
