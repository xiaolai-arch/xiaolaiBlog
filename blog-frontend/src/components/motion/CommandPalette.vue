<template>
  <Teleport to="body">
    <Transition name="cmd-fade">
      <div
        v-if="modelValue"
        class="cmd-backdrop"
        :data-theme="themeStore.isDark ? 'dark' : 'light'"
        @click.self="close"
      >
        <div
          class="cmd-panel"
          role="dialog"
          aria-modal="true"
          aria-label="全站命令搜索"
          @keydown="onKeydown"
        >
          <div class="cmd-input-row">
            <svg class="cmd-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
              <circle cx="11" cy="11" r="7" />
              <path d="m20 20-3.5-3.5" stroke-linecap="round" />
            </svg>
            <input
              ref="inputEl"
              v-model="query"
              type="text"
              class="cmd-input"
              placeholder="搜索文章，或跳转到任意页面…"
              autocomplete="off"
              spellcheck="false"
            />
            <button type="button" class="cmd-esc" @click="close">ESC</button>
          </div>

          <div class="cmd-body">
            <div v-if="searching" class="cmd-hint">检索文章中…</div>

            <template v-else>
              <div v-if="articleItems.length" class="cmd-group">
                <div class="cmd-group-title">匹配文章</div>
                <button
                  v-for="(item, idx) in articleItems"
                  :key="item.id"
                  type="button"
                  class="cmd-item"
                  :class="{ active: activeIndex === idx }"
                  @mouseenter="activeIndex = idx"
                  @click="runItem(item)"
                >
                  <span class="cmd-item-badge">文</span>
                  <span class="cmd-item-main">
                    <span class="cmd-item-title">{{ item.title }}</span>
                    <span v-if="item.subtitle" class="cmd-item-sub">{{ item.subtitle }}</span>
                  </span>
                  <span class="cmd-item-arrow" aria-hidden="true">↵</span>
                </button>
              </div>

              <div v-if="commandItems.length" class="cmd-group">
                <div class="cmd-group-title">{{ query.trim() ? '相关页面与操作' : '快速跳转' }}</div>
                <button
                  v-for="(item, cIdx) in commandItems"
                  :key="item.id"
                  type="button"
                  class="cmd-item"
                  :class="{ active: activeIndex === articleItems.length + cIdx }"
                  @mouseenter="activeIndex = articleItems.length + cIdx"
                  @click="runItem(item)"
                >
                  <span class="cmd-item-badge cmd-item-badge-nav">{{ item.icon }}</span>
                  <span class="cmd-item-main">
                    <span class="cmd-item-title">{{ item.title }}</span>
                    <span v-if="item.subtitle" class="cmd-item-sub">{{ item.subtitle }}</span>
                  </span>
                  <span class="cmd-item-hint">{{ item.hint }}</span>
                </button>
              </div>

              <div v-if="!flatItems.length" class="cmd-hint">
                未找到直接匹配项，按 <strong>Enter</strong> 前往全文搜索「{{ query.trim() }}」
              </div>
            </template>
          </div>

          <div class="cmd-foot">
            <span><kbd>↑</kbd><kbd>↓</kbd> 选择</span>
            <span><kbd>↵</kbd> 打开</span>
            <span><kbd>ESC</kbd> 关闭</span>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup lang="ts">
import { computed, ref, watch, nextTick, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { articleApi } from '@/api'
import { useThemeStore } from '@/stores/theme'

interface PaletteItem {
  id: string
  title: string
  subtitle?: string
  icon: string
  hint?: string
  keywords?: string
  action: () => void
}

const props = defineProps<{
  modelValue: boolean
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void
}>()

const router = useRouter()
const themeStore = useThemeStore()
const inputEl = ref<HTMLInputElement | null>(null)
const query = ref('')
const activeIndex = ref(0)
const searching = ref(false)
const articleResults = ref<any[]>([])
let debounceTimer: number | null = null
let requestSeq = 0

function close() {
  emit('update:modelValue', false)
}

function go(path: string) {
  close()
  void router.push(path)
}

const baseCommands = computed<PaletteItem[]>(() => [
  { id: 'home', title: '首页', subtitle: 'Bento 总览与最新动态', icon: '⌂', hint: '/', keywords: 'home index shouye', action: () => go('/') },
  { id: 'archives', title: '文章归档', subtitle: '按时间线浏览全部文章', icon: '✎', hint: '/archives', keywords: 'blog articles archive wenzhang', action: () => go('/archives') },
  { id: 'series', title: '文章系列', subtitle: '成体系阅读专题文章', icon: '≡', hint: '/series', keywords: 'series xilie', action: () => go('/series') },
  { id: 'categories', title: '分类目录', subtitle: '按主题筛选文章', icon: '◫', hint: '/categories', keywords: 'category fenlei', action: () => go('/categories') },
  { id: 'tags', title: '标签云', subtitle: '按关键词索引文章', icon: '#', hint: '/tags', keywords: 'tag biaoqian', action: () => go('/tags') },
  { id: 'projects', title: '开源项目', subtitle: 'GitHub 精选仓库与亮点', icon: '⌘', hint: '/projects', keywords: 'project github xiangmu', action: () => go('/projects') },
  { id: 'lab', title: '创意实验室', subtitle: 'Three.js 程序化材质 · 物理游乐场', icon: '◈', hint: '/lab', keywords: 'lab shader three physics audio shiyanshi', action: () => go('/lab') },
  { id: 'gallery3d', title: '3D 美术馆', subtitle: '沉浸式步入式展厅', icon: '◩', hint: '/gallery/3d', keywords: '3d gallery museum meishuguan', action: () => go('/gallery/3d') },
  { id: 'gallery', title: '我的图库', subtitle: '光影瞬间与分类灯箱', icon: '◰', hint: '/gallery', keywords: 'art gallery photo tuku', action: () => go('/gallery') },
  { id: 'music', title: '音乐书架', subtitle: '收藏专辑与歌词播放', icon: '♪', hint: '/music', keywords: 'music song yinyue', action: () => go('/music') },
  { id: 'film', title: '胶片图集', subtitle: '滚动驱动沉浸式相册', icon: '◉', hint: '/film', keywords: 'film camera jiaopian', action: () => go('/film') },
  { id: 'polaroid', title: '拍立得工作室', subtitle: '定制拍立得机身与成像', icon: '▭', hint: '/toys/polaroid', keywords: 'polaroid toy pailide', action: () => go('/toys/polaroid') },
  { id: 'sketchbook', title: '数字速写本', subtitle: '轻量画板与 PNG 导出', icon: '✎', hint: '/toys/sketchbook', keywords: 'sketchbook draw suxieben', action: () => go('/toys/sketchbook') },
  { id: 'about', title: '关于我', subtitle: '技术栈、活跃度与 3D 工牌', icon: '◉', hint: '/about', keywords: 'about profile guanyu', action: () => go('/about') },
  { id: 'changelog', title: '更新日志', subtitle: '网站历次改版与演进记录', icon: '↺', hint: '/changelog', keywords: 'changelog update rizhi', action: () => go('/changelog') },
  {
    id: 'theme',
    title: themeStore.isDark ? '切换为浅色模式' : '切换为深色模式',
    subtitle: '实时切换全站视觉主题',
    icon: themeStore.isDark ? '☀' : '☾',
    hint: 'Theme',
    keywords: 'theme dark light zhuti',
    action: () => {
      themeStore.toggle()
      close()
    },
  },
])

const commandItems = computed<PaletteItem[]>(() => {
  const kw = query.value.trim().toLowerCase()
  if (!kw) return baseCommands.value.slice(0, 10)
  return baseCommands.value.filter((item) =>
    `${item.title} ${item.subtitle || ''} ${item.hint || ''} ${item.keywords || ''}`.toLowerCase().includes(kw),
  )
})

const articleItems = computed<PaletteItem[]>(() =>
  articleResults.value.map((a) => ({
    id: `article-${a.id}`,
    title: a.title,
    subtitle: a.categoryName || a.summary || '',
    icon: '文',
    action: () => go(`/articles/${a.slug}`),
  })),
)

const flatItems = computed(() => [...articleItems.value, ...commandItems.value])

function runItem(item: PaletteItem) {
  item.action()
}

function onKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape') {
    e.preventDefault()
    close()
    return
  }
  if (e.key === 'ArrowDown') {
    e.preventDefault()
    if (flatItems.value.length) activeIndex.value = (activeIndex.value + 1) % flatItems.value.length
    return
  }
  if (e.key === 'ArrowUp') {
    e.preventDefault()
    if (flatItems.value.length) activeIndex.value = (activeIndex.value - 1 + flatItems.value.length) % flatItems.value.length
    return
  }
  if (e.key === 'Enter') {
    e.preventDefault()
    const target = flatItems.value[activeIndex.value]
    if (target) {
      runItem(target)
    } else if (query.value.trim()) {
      const q = query.value.trim()
      close()
      void router.push({ name: 'Search', query: { q } })
    }
  }
}

watch(() => props.modelValue, async (open) => {
  if (open) {
    query.value = ''
    articleResults.value = []
    activeIndex.value = 0
    searching.value = false
    document.body.style.overflow = 'hidden'
    await nextTick()
    inputEl.value?.focus()
  } else {
    document.body.style.overflow = ''
    if (debounceTimer !== null) {
      window.clearTimeout(debounceTimer)
      debounceTimer = null
    }
  }
})

watch(query, (val) => {
  activeIndex.value = 0
  if (debounceTimer !== null) window.clearTimeout(debounceTimer)
  const kw = val.trim()
  if (!kw) {
    articleResults.value = []
    searching.value = false
    return
  }
  searching.value = true
  const seq = ++requestSeq
  debounceTimer = window.setTimeout(async () => {
    try {
      const res = await articleApi.getList({ page: 1, size: 6, keyword: kw })
      if (seq === requestSeq && res.data?.code === 200) {
        articleResults.value = res.data.data?.list || []
      }
    } catch {
      if (seq === requestSeq) articleResults.value = []
    } finally {
      if (seq === requestSeq) searching.value = false
    }
  }, 220)
})

onBeforeUnmount(() => {
  if (debounceTimer !== null) window.clearTimeout(debounceTimer)
  document.body.style.overflow = ''
})
</script>

<style scoped>
.cmd-backdrop {
  position: fixed;
  inset: 0;
  z-index: 1200;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: min(14vh, 112px) 16px 24px;
  background: rgba(15, 23, 42, 0.34);
  backdrop-filter: blur(10px);
  -webkit-backdrop-filter: blur(10px);
  --cmd-bg: rgba(255, 255, 255, 0.88);
  --cmd-border: rgba(255, 255, 255, 0.82);
  --cmd-line: rgba(15, 23, 42, 0.08);
  --cmd-text: #1d1d1f;
  --cmd-muted: #6e6e73;
  --cmd-hover: rgba(0, 113, 227, 0.09);
  --cmd-accent: #0071e3;
}

.cmd-backdrop[data-theme='dark'] {
  background: rgba(0, 0, 0, 0.56);
  --cmd-bg: rgba(22, 22, 26, 0.88);
  --cmd-border: rgba(255, 255, 255, 0.12);
  --cmd-line: rgba(255, 255, 255, 0.08);
  --cmd-text: #f5f5f7;
  --cmd-muted: #a1a1aa;
  --cmd-hover: rgba(41, 151, 255, 0.16);
  --cmd-accent: #2997ff;
}

.cmd-panel {
  width: min(620px, 100%);
  border-radius: 24px;
  background: var(--cmd-bg);
  border: 1px solid var(--cmd-border);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.18), 0 28px 80px rgba(0, 0, 0, 0.24);
  backdrop-filter: saturate(180%) blur(28px);
  -webkit-backdrop-filter: saturate(180%) blur(28px);
  overflow: hidden;
  color: var(--cmd-text);
  font-family: -apple-system, BlinkMacSystemFont, 'SF Pro Text', 'PingFang SC', system-ui, sans-serif;
}

.cmd-input-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border-bottom: 1px solid var(--cmd-line);
}

.cmd-icon {
  width: 20px;
  height: 20px;
  color: var(--cmd-muted);
  flex-shrink: 0;
}

.cmd-input {
  flex: 1;
  min-width: 0;
  border: 0;
  outline: 0;
  background: transparent;
  font-size: 16px;
  color: var(--cmd-text);
}

.cmd-input::placeholder {
  color: var(--cmd-muted);
}

.cmd-esc {
  border: 1px solid var(--cmd-line);
  background: transparent;
  color: var(--cmd-muted);
  border-radius: 8px;
  padding: 3px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11px;
  cursor: pointer;
}

.cmd-body {
  max-height: min(56vh, 420px);
  overflow-y: auto;
  padding: 10px;
}

.cmd-group + .cmd-group {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px solid var(--cmd-line);
}

.cmd-group-title {
  padding: 4px 10px 6px;
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--cmd-muted);
}

.cmd-item {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border: 0;
  border-radius: 14px;
  background: transparent;
  color: var(--cmd-text);
  text-align: left;
  cursor: pointer;
  transition: background-color 140ms ease;
}

.cmd-item.active {
  background: var(--cmd-hover);
}

.cmd-item-badge {
  width: 30px;
  height: 30px;
  border-radius: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 600;
  background: rgba(0, 113, 227, 0.12);
  color: var(--cmd-accent);
  flex-shrink: 0;
}

.cmd-item-badge-nav {
  background: rgba(128, 128, 140, 0.14);
  color: var(--cmd-text);
}

.cmd-item-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.cmd-item-title {
  font-size: 14.5px;
  font-weight: 500;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cmd-item-sub {
  font-size: 12px;
  color: var(--cmd-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.cmd-item-hint,
.cmd-item-arrow {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 11.5px;
  color: var(--cmd-muted);
  flex-shrink: 0;
}

.cmd-hint {
  padding: 28px 16px;
  text-align: center;
  font-size: 13.5px;
  color: var(--cmd-muted);
}

.cmd-foot {
  display: flex;
  gap: 16px;
  align-items: center;
  padding: 10px 18px;
  border-top: 1px solid var(--cmd-line);
  font-size: 11.5px;
  color: var(--cmd-muted);
}

.cmd-foot kbd {
  display: inline-block;
  min-width: 18px;
  text-align: center;
  margin-right: 4px;
  padding: 1px 5px;
  border-radius: 5px;
  border: 1px solid var(--cmd-line);
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 10.5px;
}

.cmd-fade-enter-active,
.cmd-fade-leave-active {
  transition: opacity 160ms ease;
}

.cmd-fade-enter-active .cmd-panel,
.cmd-fade-leave-active .cmd-panel {
  transition: transform 200ms cubic-bezier(0.22, 1, 0.36, 1), opacity 160ms ease;
}

.cmd-fade-enter-from,
.cmd-fade-leave-to {
  opacity: 0;
}

.cmd-fade-enter-from .cmd-panel {
  transform: translateY(-8px) scale(0.98);
}

.cmd-fade-leave-to .cmd-panel {
  transform: translateY(-4px) scale(0.99);
}
</style>
