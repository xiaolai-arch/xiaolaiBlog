<template>
  <main class="series-page apple-container-narrow">
    <header class="apple-page-head">
      <span class="editorial-kicker">Series · Guided Reading</span>
      <h1>文章系列</h1>
      <p>按顺序阅读同一主题的文章。阅读记录保存在当前浏览器。</p>
    </header>

    <div v-if="error" class="apple-card error-card" role="alert">
      <p>{{ error }}</p>
      <button type="button" class="apple-btn-primary" @click="load">重试</button>
    </div>

    <template v-else>
      <section v-if="names.length" class="apple-card controls-card">
        <div class="controls-top">
          <el-select v-model="selected" placeholder="选择系列" class="series-select" @change="selectSeries">
            <el-option v-for="name in names" :key="name" :value="name" :label="name" />
          </el-select>
          <span v-if="articles.length" class="progress-badge">
            已读 {{ readCount }} / {{ articles.length }}
          </span>
        </div>

        <div v-if="articles.length" class="progress-track" aria-hidden="true">
          <div class="progress-fill" :style="{ width: progressPct + '%' }"></div>
        </div>
      </section>

      <div v-if="loading" class="apple-state-card">加载中…</div>
      <div v-else-if="!names.length" class="apple-state-card">
        还没有公开的文章系列，可以先去 <router-link to="/archives">文章归档</router-link> 看看。
      </div>
      <SpotlightCard v-else-if="articles.length" class="list-card" padding="14px 26px">
        <ol class="series-list">
          <li v-for="(a, idx) in articles" :key="a.id" class="series-row">
            <router-link :to="`/articles/${a.slug}`" class="series-link">
              <span class="series-num">{{ String(idx + 1).padStart(2, '0') }}</span>
              <span class="series-title">{{ a.title }}</span>
              <span v-if="read[a.slug]" class="read-pill">已读</span>
              <span class="series-chevron" aria-hidden="true">›</span>
            </router-link>
          </li>
        </ol>
      </SpotlightCard>
      <div v-else class="apple-state-card">该系列暂无公开文章。</div>
    </template>
  </main>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { articleApi } from '@/api'
import { accountKey } from '@/utils/accountStorage'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const route = useRoute(), router = useRouter()
const names = ref<string[]>([]), articles = ref<any[]>([]), selected = ref(''), error = ref(''), loading = ref(false)
const read = ref<Record<string, boolean>>({})
try { read.value = JSON.parse(localStorage.getItem(accountKey('articles:read')) || '{}') } catch {}

const readCount = computed(() => articles.value.filter(a => read.value[a.slug]).length)
const progressPct = computed(() => (articles.value.length ? Math.round((readCount.value / articles.value.length) * 100) : 0))

let generation = 0
async function loadArticles() {
  const current = ++generation
  articles.value = []
  if (!selected.value) return
  loading.value = true
  error.value = ''
  try {
    const res = await articleApi.seriesArticles(selected.value)
    if (current === generation) articles.value = res.data.data || []
  } catch {
    if (current === generation) error.value = '系列加载失败'
  } finally {
    if (current === generation) loading.value = false
  }
}

function selectSeries() {
  router.replace({ query: { name: selected.value } })
}

async function load() {
  error.value = ''
  try {
    names.value = (await articleApi.series()).data.data || []
    selected.value = typeof route.query.name === 'string' && route.query.name ? route.query.name : names.value[0] || ''
    await loadArticles()
  } catch {
    error.value = '系列加载失败'
  }
}

watch(() => route.query.name, () => {
  const next = typeof route.query.name === 'string' && route.query.name ? route.query.name : names.value[0] || ''
  if (next !== selected.value) {
    selected.value = next
    void loadArticles()
  }
})

onMounted(load)
</script>

<style scoped>
.series-page h1 {
  margin-top: 8px;
}

.error-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.controls-card {
  padding: 24px 28px;
  margin-bottom: 24px;
}

.controls-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.series-select {
  min-width: 260px;
  flex: 1;
  max-width: 420px;
}

.progress-badge {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-secondary);
  font-variant-numeric: tabular-nums;
}

.progress-track {
  margin-top: 16px;
  height: 4px;
  border-radius: 999px;
  background: var(--bg-primary);
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: var(--accent-color);
  transition: width 500ms var(--apple-ease);
}

.list-card {
  width: 100%;
}

.series-list {
  list-style: none;
}

.series-row + .series-row {
  border-top: 1px solid var(--border-color);
}

.series-link {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px 4px;
  color: var(--text-primary);
  transition: color 300ms var(--apple-ease), transform 300ms var(--apple-ease);
}

.series-link:hover {
  color: var(--accent-color);
  transform: translateX(3px);
}

.series-num {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
  min-width: 28px;
}

.series-title {
  flex: 1;
  font-size: 16px;
  font-weight: 500;
  line-height: 1.45;
}

.read-pill {
  font-size: 12px;
  font-weight: 500;
  color: #1f7a38;
  background: rgba(52, 199, 89, 0.14);
  padding: 3px 10px;
  border-radius: 999px;
}

.apple-surface[data-theme='dark'] .read-pill {
  color: #34c759;
}

.series-chevron {
  font-size: 18px;
  color: var(--text-muted);
}

.series-link:hover .series-chevron {
  color: var(--accent-color);
}

@media (max-width: 768px) {
  .series-select {
    min-width: 0;
    max-width: none;
    width: 100%;
  }
}
</style>
