<template>
  <div class="categories-page apple-container">
    <header class="apple-page-head">
      <span class="editorial-kicker">Taxonomy · Categories</span>
      <h1>分类</h1>
      <p>按主题浏览站内的全部文章目录。</p>
    </header>

    <div v-if="loading" class="apple-state-card">加载中...</div>
    <div v-else-if="!categories.length" class="apple-state-card">暂无分类。</div>
    <div v-else class="category-grid">
      <SpotlightCard
        v-for="cat in categories"
        :key="cat.id"
        :to="`/categories/${cat.slug}`"
        interactive
        padding="28px 30px"
        class="category-card"
      >
        <div class="cat-top">
          <h2>{{ cat.name }}</h2>
          <span class="count-pill">{{ cat.articleCount || 0 }} 篇</span>
        </div>
        <p class="desc">{{ cat.description || '浏览该分类下的全部公开文章。' }}</p>
        <span class="cat-more">查看文章 ›</span>
      </SpotlightCard>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { categoryApi } from '@/api'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const categories = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const res = await categoryApi.getList()
    if (res.data.code === 200) categories.value = res.data.data
  } catch (_) {}
  loading.value = false
})
</script>

<style scoped>
.categories-page h1 {
  margin-top: 8px;
}

.category-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.category-card {
  height: 100%;
}

.category-card :deep(.spotlight-inner) {
  gap: 12px;
}

.cat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.cat-top h2 {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
}

.count-pill {
  flex-shrink: 0;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--text-secondary);
  background: var(--bg-primary);
  padding: 4px 12px;
  border-radius: 999px;
}

.desc {
  font-size: 14.5px;
  line-height: 1.6;
  color: var(--text-muted);
  flex: 1;
}

.cat-more {
  margin-top: 4px;
  font-size: 14px;
  font-weight: 500;
  color: var(--accent-color);
}

@media (max-width: 768px) {
  .category-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}
</style>
