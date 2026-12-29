<template>
  <div class="tags-page apple-container-narrow">
    <header class="apple-page-head">
      <span class="editorial-kicker">Taxonomy · Tags</span>
      <div class="head-row">
        <h1>标签</h1>
        <span v-if="!loading" class="count-pill">{{ tags.length }} 个</span>
      </div>
      <p>按关键字快速筛选相关技术文章。</p>
    </header>

    <div v-if="loading" class="apple-state-card">加载中...</div>
    <div v-else-if="!tags.length" class="apple-state-card">暂无标签。</div>
    <SpotlightCard v-else class="tag-card" padding="30px 32px">
      <div class="tag-cloud">
        <router-link
          v-for="tag in tags"
          :key="tag.id"
          :to="`/tags/${tag.slug}`"
          class="tag-pill"
        >
          <span>#{{ tag.name }}</span>
          <span class="count">{{ tag.articleCount || 0 }}</span>
        </router-link>
      </div>
    </SpotlightCard>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { tagApi } from '@/api'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

const tags = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const res = await tagApi.getList()
    if (res.data.code === 200) tags.value = res.data.data
  } catch (_) {}
  loading.value = false
})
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

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.tag-pill {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 18px;
  border-radius: 999px;
  background: var(--bg-primary);
  color: var(--text-primary);
  font-size: 14.5px;
  font-weight: 500;
  transition:
    background-color 300ms var(--apple-ease),
    color 300ms var(--apple-ease),
    transform 300ms var(--apple-ease);
}

.tag-pill:hover {
  background: var(--accent-color);
  color: #ffffff;
  transform: translateY(-2px);
}

.tag-pill:active {
  transform: scale(0.96);
}

.count {
  font-size: 12.5px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
  transition: color 300ms var(--apple-ease);
}

.tag-pill:hover .count {
  color: rgba(255, 255, 255, 0.85);
}
</style>
