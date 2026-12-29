<template>
  <main class="search-page apple-container-narrow">
    <header class="apple-page-head">
      <span class="editorial-kicker">Search · Full Text</span>
      <h1>搜索文章</h1>
      <p>支持标题与正文检索，也可按分类与标签筛选。</p>
    </header>

    <section class="apple-card search-panel">
      <form class="search-controls" @submit.prevent="apply">
        <el-input v-model="input" maxlength="256" placeholder="搜索标题和正文" clearable aria-label="搜索词" />
        <el-select v-model="category" clearable placeholder="全部分类" aria-label="分类">
          <el-option v-for="c in categories" :key="c.id" :value="c.slug" :label="c.name" />
        </el-select>
        <el-select v-model="tag" clearable placeholder="全部标签" aria-label="标签">
          <el-option v-for="t in tags" :key="t.id" :value="t.slug" :label="t.name" />
        </el-select>
        <el-button native-type="submit" type="primary" class="search-btn">搜索</el-button>
      </form>
    </section>

    <div v-if="loading" class="apple-state-card" role="status">搜索中…</div>
    <div v-else-if="error" class="apple-state-card error-state" role="alert">
      <p>{{ error }}</p>
      <button type="button" class="apple-btn-primary" @click="search">重试</button>
    </div>
    <div v-else-if="!articles.length" class="apple-state-card">
      没有找到匹配文章。试试更短的关键词，或清除分类和标签筛选。
      <router-link to="/archives">浏览文章归档</router-link>
    </div>
    <template v-else>
      <p class="result-meta">共 {{ total }} 篇文章 · 正文也参与搜索</p>
      <div class="result-list">
        <SpotlightCard
          v-for="a in articles"
          :key="a.id"
          :to="`/articles/${a.slug}`"
          interactive
          padding="24px 28px"
          class="result-card"
        >
          <div class="card-meta">
            <span>{{ dayjs(a.createTime).format('YYYY-MM-DD') }}</span>
            <span class="cat-pill">{{ a.categoryName || '未分类' }}</span>
          </div>
          <h2 class="result-title">
            <template v-for="(part, i) in highlight(a.title, keyword)" :key="i">
              <mark v-if="part.match">{{ part.text }}</mark>
              <template v-else>{{ part.text }}</template>
            </template>
          </h2>
          <p class="result-summary">
            <template v-for="(part, i) in highlight(a.summary || '打开文章阅读全文', keyword)" :key="i">
              <mark v-if="part.match">{{ part.text }}</mark>
              <template v-else>{{ part.text }}</template>
            </template>
          </p>
        </SpotlightCard>
      </div>
      <div class="pagination" v-if="total > 10">
        <el-pagination :current-page="page" :page-size="10" :total="total" layout="prev, pager, next" background small @current-change="changePage" />
      </div>
    </template>
  </main>
</template>

<script setup lang="ts">
import { ref, watch, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { articleApi, categoryApi, tagApi } from '@/api'
import { highlight } from '@/utils/searchHighlight'
import dayjs from 'dayjs'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const route = useRoute(), router = useRouter()
const input = ref(''), keyword = ref(''), category = ref(''), tag = ref(''), page = ref(1)
const articles = ref<any[]>([]), categories = ref<any[]>([]), tags = ref<any[]>([]), loading = ref(false), error = ref(''), total = ref(0)
let generation = 0

function apply() {
  router.push({ query: { q: input.value.trim(), category: category.value || undefined, tag: tag.value || undefined } })
}

function changePage(p: number) {
  router.push({ query: { ...route.query, page: p } })
}

async function search() {
  const current = ++generation
  input.value = keyword.value = String(route.query.q || '').trim()
  category.value = String(route.query.category || '')
  tag.value = String(route.query.tag || '')
  page.value = Math.max(1, Number(route.query.page) || 1)
  loading.value = true
  error.value = ''
  articles.value = []
  try {
    const res = await articleApi.getList({ page: page.value, size: 10, keyword: keyword.value, category: category.value, tag: tag.value })
    if (current === generation) {
      articles.value = res.data.data.list
      total.value = res.data.data.total
    }
  } catch {
    if (current === generation) error.value = '搜索失败，请稍后重试'
  } finally {
    if (current === generation) loading.value = false
  }
}

watch(() => route.fullPath, search, { immediate: true })
onMounted(async () => {
  const res = await Promise.allSettled([categoryApi.getList(), tagApi.getList()])
  if (res[0].status === 'fulfilled') categories.value = res[0].value.data.data
  if (res[1].status === 'fulfilled') tags.value = res[1].value.data.data
})
</script>

<style scoped>
.search-page h1 {
  margin-top: 8px;
}

.search-panel {
  padding: 22px 24px;
  margin-bottom: 24px;
}

.search-controls {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}

.search-controls .el-input {
  flex: 1 1 240px;
}

.search-controls .el-select {
  width: 160px;
}

.search-btn {
  min-height: 44px;
  padding: 0 24px;
}

.error-state p {
  margin-bottom: 16px;
}

.result-meta {
  font-size: 13.5px;
  color: var(--text-muted);
  margin: 0 0 16px 4px;
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.result-card {
  width: 100%;
}

.result-card :deep(.spotlight-inner) {
  gap: 10px;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}

.cat-pill {
  font-size: 12px;
  color: var(--accent-color);
  background: rgba(0, 113, 227, 0.1);
  padding: 2px 10px;
  border-radius: 999px;
  font-weight: 500;
}

.result-title {
  font-size: 21px;
  font-weight: 600;
  line-height: 1.35;
  color: var(--text-primary);
}

.result-summary {
  font-size: 15px;
  line-height: 1.6;
  color: var(--text-secondary);
}

mark {
  background: rgba(0, 113, 227, 0.14);
  color: var(--accent-color);
  border-radius: 4px;
  padding: 0 3px;
}

.pagination {
  display: flex;
  justify-content: center;
  padding: 36px 0 8px;
}

@media (max-width: 768px) {
  .search-controls .el-select,
  .search-btn {
    width: 100%;
  }

  .result-card {
    padding: 22px 20px;
  }
}
</style>
