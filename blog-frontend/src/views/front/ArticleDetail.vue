<template>
  <div class="article-detail">
    <div class="reading-progress" :style="{ width: progress + '%' }" aria-hidden="true"></div>
    <!-- 悬浮目录（正文右侧有足够空间才显示） -->
    <aside class="toc-panel" v-if="showToc && toc.length >= 2" :style="{ left: tocLeft + 'px' }">
      <div class="toc-title">目录</div>
      <a
        v-for="(h, i) in toc"
        :key="i"
        :href="'#' + h.id"
        class="toc-link"
        :class="{ lvl3: h.level >= 3, active: i === activeToc }"
        @click.prevent="scrollToToc(h.id)"
      >{{ h.text }}</a>
    </aside>

    <div class="container">
      <div v-if="loading" class="apple-state-card state-gap">加载中...</div>
      <div v-else-if="!article" class="apple-state-card state-gap">文章未找到</div>
      <template v-else>
        <article class="apple-card article-sheet">
          <!-- Article header -->
          <header class="article-header">
            <div class="article-meta">
              <span v-if="article.categoryName" class="category-pill">
                <router-link :to="`/categories/${article.categorySlug}`">{{ article.categoryName }}</router-link>
              </span>
              <span>{{ formatDate(article.createTime) }}</span>
              <span>{{ article.views }} 阅读</span>
            </div>
            <h1 class="article-title">{{ article.title }}</h1>
            <div class="article-tags" v-if="article.tags?.length">
              <router-link v-for="tag in article.tags" :key="tag.id" :to="`/tags/${tag.slug}`" class="tag-pill">
                #{{ tag.name }}
              </router-link>
            </div>
          </header>

          <div class="reading-tools">
            <button type="button" class="apple-btn-secondary tool-btn" @click="shareArticle">分享 / 复制链接</button>
            <button type="button" class="apple-btn-secondary tool-btn" @click="markRead">标记已读</button>
            <span class="progress-text">阅读进度 {{ progress }}%</span>
          </div>

          <details v-if="toc.length" class="mobile-toc">
            <summary>文章目录</summary>
            <a v-for="h in toc" :key="h.id" :href="'#' + h.id" @click.prevent="scrollToToc(h.id)">{{ h.text }}</a>
          </details>

          <section v-if="series.length" class="series-toc">
            <router-link :to="{ path: '/series', query: { name: article.seriesName } }" class="series-head-link">
              系列：{{ article.seriesName }} ›
            </router-link>
            <ol>
              <li v-for="a in series" :key="a.id">
                <router-link :to="`/articles/${a.slug}`" :aria-current="a.slug === article.slug ? 'page' : undefined">
                  {{ a.title }}
                </router-link>
              </li>
            </ol>
          </section>

          <!-- Article content -->
          <div class="article-content markdown-body" v-html="sanitize(article.contentHtml)"></div>

          <!-- Copyright -->
          <div class="copyright-notice">
            <p>{{ copyrightText }}</p>
          </div>
        </article>

        <!-- Navigation -->
        <nav class="article-nav" v-if="prev || next">
          <router-link v-if="prev" :to="`/articles/${prev.slug}`" class="apple-card apple-card-interactive nav-card nav-prev">
            <span class="nav-label">‹ 上一篇</span>
            <span class="nav-title">{{ prev.title }}</span>
          </router-link>
          <div v-else class="nav-spacer"></div>
          <router-link v-if="next" :to="`/articles/${next.slug}`" class="apple-card apple-card-interactive nav-card nav-next">
            <span class="nav-label">下一篇 ›</span>
            <span class="nav-title">{{ next.title }}</span>
          </router-link>
        </nav>

        <!-- Related articles -->
        <section class="related-section" v-if="related.length">
          <h3>相关文章</h3>
          <div class="related-grid">
            <router-link v-for="rel in related" :key="rel.id" :to="`/articles/${rel.slug}`" class="apple-card apple-card-interactive related-item">
              <div class="related-title">{{ rel.title }}</div>
              <div class="related-meta">{{ formatDate(rel.createTime) }} · {{ rel.views || 0 }} 阅读</div>
            </router-link>
          </div>
        </section>

        <!-- Comments -->
        <section class="apple-card comments-section">
          <h3>{{ comments.length > 0 ? `${comments.length} 条评论` : '发表评论' }}</h3>

          <div class="comment-form" ref="commentFormEl">
            <div v-if="replyingTo" class="replying-banner">
              <span>正在回复 <strong>@{{ replyingTo.nickname }}</strong></span>
              <button type="button" class="cancel-reply" @click="replyingTo = null">取消回复 ×</button>
            </div>
            <el-form :model="commentForm" label-position="top">
              <div class="form-row">
                <el-form-item label="姓名 *" required>
                  <el-input v-model="commentForm.nickname" placeholder="您的姓名" />
                </el-form-item>
                <el-form-item label="邮箱 *" required>
                  <el-input v-model="commentForm.email" placeholder="your@email.com" />
                </el-form-item>
              </div>
              <el-form-item label="网站">
                <el-input v-model="commentForm.website" placeholder="https://yoursite.com" />
              </el-form-item>
              <el-form-item label="内容 *" required>
                <el-input
                  v-model="commentForm.contentMd"
                  type="textarea"
                  :rows="4"
                  placeholder="输入评论内容... 支持 Markdown"
                />
              </el-form-item>
              <el-button type="primary" @click="submitComment" :disabled="submitting">
                {{ submitting ? '提交中...' : '提交评论' }}
              </el-button>
              <p v-if="commentSubmitted" class="comment-hint">
                评论已提交审核，审核通过后将显示。
              </p>
            </el-form>
          </div>

          <div class="comments-list" v-if="comments.length > 0">
            <div v-for="comment in comments" :key="comment.id" class="comment-item">
              <div class="comment-avatar">
                <img :src="getAvatar(comment.emailHash)" :alt="comment.nickname" loading="lazy" />
              </div>
              <div class="comment-body">
                <div class="comment-header">
                  <strong>{{ comment.nickname }}</strong>
                  <time>{{ timeAgo(comment.createTime) }}</time>
                  <button
                    type="button"
                    class="reply-btn"
                    @click="startReply(comment)"
                  >
                    回复
                  </button>
                </div>
                <div class="comment-content markdown-body" v-html="sanitize(comment.contentHtml)"></div>
                <div v-for="reply in comment.replies || []" :key="reply.id" class="comment-reply">
                  <div class="comment-header">
                    <strong>{{ reply.nickname }}</strong>
                    <span v-if="reply.isAdmin === 1" class="admin-badge">博主</span>
                    <time>{{ timeAgo(reply.createTime) }}</time>
                  </div>
                  <div class="comment-content markdown-body" v-html="sanitize(reply.contentHtml)"></div>
                </div>
              </div>
            </div>
          </div>
          <div v-else class="no-comments">
            暂无评论，快来抢沙发吧！
          </div>
        </section>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick, watch } from 'vue'
import { useRoute } from 'vue-router'
import { articleApi, commentApi, siteApi } from '@/api'
import { ElMessage } from 'element-plus'
import DOMPurify from 'dompurify'
import dayjs from 'dayjs'
import hljs from 'highlight.js/lib/common'
import dockerfile from 'highlight.js/lib/languages/dockerfile'
import properties from 'highlight.js/lib/languages/properties'

hljs.registerLanguage('dockerfile', dockerfile)
hljs.registerLanguage('properties', properties)

import { accountKey } from '@/utils/accountStorage'
const route = useRoute()
const article = ref<any>(null)
const prev = ref<any>(null)
const next = ref<any>(null)
const loading = ref(true)
const copyrightText = ref('保留所有权利。')
const comments = ref<any[]>([])
const commentForm = ref({ nickname: '', email: '', website: '', contentMd: '' })
const replyingTo = ref<{ id: number; nickname: string } | null>(null)
const commentFormEl = ref<HTMLElement | null>(null)
const submitting = ref(false)
const commentSubmitted = ref(false)
const related = ref<any[]>([])
const toc = ref<{ id: string; text: string; level: number }[]>([])
const activeToc = ref(0)
const showToc = ref(false)
const tocLeft = ref(0)
const progress = ref(0), series = ref<any[]>([])
const seriesIndex = computed(() => series.value.findIndex(a => a.slug === article.value?.slug))
async function shareArticle() {
  try { if (navigator.share) await navigator.share({ title: article.value.title, url: location.href }); else { await navigator.clipboard.writeText(location.href); ElMessage.success('链接已复制') } }
  catch (e: any) { if (e.name !== 'AbortError') ElMessage.info('请复制地址栏中的链接分享') }
}
function markRead() {
  if (!article.value) return
  try { const key = accountKey('articles:read'); const read = JSON.parse(localStorage.getItem(key) || '{}'); read[article.value.slug] = true; localStorage.setItem(key, JSON.stringify(read)); ElMessage.success('已记录阅读进度') } catch { ElMessage.info('浏览器未能保存阅读记录') }
}

let generation = 0
let disposed = false
watch(() => route.params.slug, () => { void loadArticle() }, { immediate: true })

onMounted(async () => {
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('resize', updateTocPos)
  try {
    const res = await siteApi.getConfig()
    if (res.data.code === 200 && res.data.data.copyright) {
      copyrightText.value = res.data.data.copyright
    }
  } catch (_) {}
})

async function loadArticle() {
  const current = ++generation
  const slug = route.params.slug as string
  const valid = () => !disposed && current === generation
  loading.value = true
  progress.value = 0
  series.value = []
  article.value = null
  comments.value = []
  prev.value = next.value = null
  related.value = []
  toc.value = []
  activeToc.value = 0
  commentSubmitted.value = false
  submitting.value = false
  replyingTo.value = null
  commentForm.value = { nickname: '', email: '', website: '', contentMd: '' }
  try {
    const res = await articleApi.getBySlug(slug)
    if (!valid()) return
    article.value = res.data.data
    document.title = `${article.value.title} · 咲来 Blog`
    void commentApi.getByArticleSlug(slug).then(response => { if (valid()) comments.value = response.data.data || [] }).catch(() => {})
    void articleApi.getNavigation(slug).then(response => {
      if (valid() && !article.value.seriesName) { prev.value = response.data.data.previous; next.value = response.data.data.next }
    }).catch(() => {})
    if (article.value.seriesName) void articleApi.seriesArticles(article.value.seriesName).then(response => {
      if (!valid()) return
      series.value = response.data.data || []
      const i = seriesIndex.value
      if (i >= 0) { prev.value = series.value[i - 1] || null; next.value = series.value[i + 1] || null }
    }).catch(() => {})
    void loadRelated(slug, current)
  } catch (_) {}
  if (!valid()) return
  loading.value = false
  await highlightCode()
  if (!valid()) return
  buildToc()
  updateTocPos()
  onScroll()
}

// 目录锚定正文容器右边缘：位置不随视口居中假设漂移，放不下就隐藏
function updateTocPos() {
  const container = document.querySelector('.article-detail .container')
  if (!container) return
  const right = container.getBoundingClientRect().right
  tocLeft.value = right + 24
  showToc.value = tocLeft.value + 230 < window.innerWidth - 16
}

// 从渲染后的正文提取 h2/h3 生成目录
function buildToc() {
  const headings = document.querySelectorAll('.article-content h2, .article-content h3')
  toc.value = []
  headings.forEach((h, i) => {
    const id = `toc-${i}`
    h.id = id
    toc.value.push({ id, text: h.textContent || '', level: h.tagName === 'H2' ? 2 : 3 })
  })
}

function scrollToToc(id: string) {
  document.getElementById(id)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function onScroll() {
  const body = document.querySelector<HTMLElement>('.article-content')
  if (body) { const rect = body.getBoundingClientRect(); progress.value = Math.round(Math.min(100, Math.max(0, (window.innerHeight - rect.top) / Math.max(1, rect.height) * 100))) }

  const headings = toc.value
    .map(h => document.getElementById(h.id))
    .filter((el): el is HTMLElement => !!el)
  let current = 0
  for (let i = 0; i < headings.length; i++) {
    if (headings[i].getBoundingClientRect().top <= 90) current = i
  }
  activeToc.value = current
}

// 同分类的相关文章
async function loadRelated(slug: string, current: number) {
  const catSlug = article.value?.categorySlug
  if (!catSlug) return
  try {
    const res = await articleApi.getList({ page: 1, size: 4, category: catSlug })
    if (res.data.code === 200) {
      if (disposed || current !== generation) return
      related.value = (res.data.data.list || []).filter((a: any) => a.slug !== slug).slice(0, 3)
    }
  } catch (_) {}
}

// The backend renders markdown without highlighting; enhance the code blocks
// client-side so the hljs theme (swapped in stores/theme.ts) applies.
async function highlightCode() {
  await nextTick()
  document.querySelectorAll<HTMLElement>('.article-content pre code:not([data-hl])').forEach((el) => {
    el.dataset.hl = '1'
    try {
      hljs.highlightElement(el)
      const button = document.createElement('button'); button.textContent = '复制代码'; button.className = 'copy-code'; button.type = 'button'
      button.onclick = async () => {
        try {
          await navigator.clipboard.writeText(el.textContent || '')
          button.textContent = '已复制'
          window.setTimeout(() => { button.textContent = '复制代码' }, 2000)
        } catch {
          ElMessage.info('请长按或选择代码复制')
        }
      }
      el.parentElement?.appendChild(button)
    } catch (_) {}
  })
}

function startReply(comment: { id: number; nickname: string }) {
  replyingTo.value = { id: comment.id, nickname: comment.nickname }
  commentFormEl.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

async function submitComment() {
  const slug = route.params.slug as string
  const submittedGeneration = generation
  submitting.value = true
  commentSubmitted.value = false
  try {
    const payload = {
      ...commentForm.value,
      ...(replyingTo.value ? { parentId: replyingTo.value.id } : {}),
    }
    const res = await commentApi.create(slug, payload)
    if (submittedGeneration !== generation || disposed) return
    if (res.data.code === 200) {
      commentSubmitted.value = true
      replyingTo.value = null
      commentForm.value = { nickname: '', email: '', website: '', contentMd: '' }
    } else if (res.data.code === 429) {
      ElMessage.warning('评论太频繁了，请稍后再试')
    } else {
      ElMessage.error(res.data.message || '提交失败')
    }
  } catch (e: any) {
    if (submittedGeneration === generation && !disposed) ElMessage.error(e.response?.data?.message || '提交失败，请检查填写内容')
  } finally {
    if (submittedGeneration === generation) submitting.value = false
  }
}

// Backend already escapes comment HTML; this is a second line of defence for the v-html sink.
function sanitize(html?: string) {
  return html ? DOMPurify.sanitize(html) : ''
}

function formatDate(d: string) {
  return dayjs(d).format('YYYY-MM-DD')
}

function timeAgo(d: string) {
  const diff = Date.now() - dayjs(d).valueOf()
  const minutes = Math.floor(diff / 60000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes} 分钟前`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours} 小时前`
  return dayjs(d).format('MM-DD')
}

// Cravatar is a Gravatar-compatible mirror reachable from mainland China.
function getAvatar(emailHash?: string) {
  return `https://cravatar.cn/avatar/${emailHash || ''}?s=48&d=mp`
}

onBeforeUnmount(() => {
  disposed = true
  generation++
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('resize', updateTocPos)
})
</script>

<style scoped>
.reading-progress {
  position: fixed;
  top: 0;
  left: 0;
  height: 2px;
  z-index: 999;
  background: var(--accent-color);
}

.container {
  max-width: 820px;
  margin: 0 auto;
  padding: 36px 24px 0;
}

.state-gap {
  margin-top: 24px;
}

.article-sheet {
  padding: 48px 56px;
}

.article-header {
  padding-bottom: 24px;
  border-bottom: 1px solid var(--border-color);
  margin-bottom: 24px;
}

.article-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 13.5px;
  color: var(--text-muted);
  margin-bottom: 14px;
  font-variant-numeric: tabular-nums;
}

.category-pill a {
  display: inline-block;
  padding: 3px 12px;
  border-radius: 999px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--accent-color);
  background: rgba(0, 113, 227, 0.1);
}

.article-title {
  font-size: clamp(28px, 4vw, 38px);
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: -0.025em;
  margin-bottom: 16px;
}

.article-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tag-pill {
  padding: 4px 12px;
  border-radius: 999px;
  background: var(--bg-primary);
  color: var(--text-secondary);
  font-size: 12.5px;
  font-weight: 500;
}

.tag-pill:hover {
  background: var(--accent-color);
  color: #ffffff;
}

.reading-tools {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-bottom: 28px;
}

.tool-btn {
  padding: 8px 16px;
  font-size: 13px;
}

.progress-text {
  margin-left: auto;
  font-size: 13px;
  color: var(--text-muted);
  font-variant-numeric: tabular-nums;
}

.mobile-toc,
.series-toc {
  background: var(--bg-primary);
  padding: 18px 20px;
  margin: 0 0 24px;
  border-radius: 16px;
}

.mobile-toc summary {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
  cursor: pointer;
}

.mobile-toc a {
  display: block;
  padding: 6px 0;
  font-size: 13.5px;
  color: var(--text-secondary);
}

.series-head-link {
  display: inline-block;
  font-size: 14.5px;
  font-weight: 600;
  margin-bottom: 10px;
}

.series-toc ol {
  padding-left: 20px;
}

.series-toc li {
  margin: 6px 0;
  font-size: 14px;
}

.series-toc [aria-current='page'] {
  font-weight: 600;
  color: var(--text-primary);
}

:deep(.article-content pre) {
  position: relative;
  overflow: auto;
  padding-top: 40px;
}

:deep(.copy-code) {
  position: absolute;
  top: 8px;
  right: 10px;
  border: 0;
  border-radius: 999px;
  background: var(--card-bg);
  color: var(--text-secondary);
  font-size: 12px;
  font-weight: 500;
  padding: 4px 12px;
  cursor: pointer;
  box-shadow: var(--apple-shadow-rest);
  transition: color 300ms var(--apple-ease), transform 300ms var(--apple-ease);
}

:deep(.copy-code:hover) {
  color: var(--accent-color);
}

.article-content {
  padding-bottom: 32px;
  border-bottom: 1px solid var(--border-color);
}

.copyright-notice {
  padding-top: 24px;
  text-align: center;
  font-size: 13px;
  color: var(--text-muted);
}

.article-nav {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
  margin-top: 24px;
}

.nav-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 22px 24px;
  color: var(--text-primary);
}

.nav-next {
  text-align: right;
}

.nav-label {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--accent-color);
}

.nav-title {
  font-size: 15.5px;
  font-weight: 600;
  color: var(--text-primary);
  line-height: 1.4;
}

.related-section {
  margin-top: 32px;
}

.related-section h3 {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 16px;
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(230px, 1fr));
  gap: 16px;
}

.related-item {
  padding: 20px 22px;
  color: var(--text-primary);
}

.related-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--text-primary);
  margin-bottom: 8px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-item:hover .related-title {
  color: var(--accent-color);
}

.related-meta {
  font-size: 12.5px;
  color: var(--text-muted);
}

.comments-section {
  margin-top: 28px;
  padding: 36px 40px;
}

.comments-section h3 {
  font-size: 22px;
  font-weight: 600;
  margin-bottom: 24px;
}

.form-row {
  display: flex;
  gap: 16px;
}

.form-row .el-form-item {
  flex: 1;
}

.comment-hint {
  margin-top: 12px;
  font-size: 13px;
  color: #1f7a38;
}

.apple-surface[data-theme='dark'] .comment-hint {
  color: #34c759;
}

.comments-list {
  margin-top: 32px;
  border-top: 1px solid var(--border-color);
}

.comment-item {
  display: flex;
  gap: 14px;
  padding: 20px 0;
  border-bottom: 1px solid var(--border-color);
}

.comment-avatar img {
  width: 40px;
  height: 40px;
  border-radius: 50%;
}

.comment-body {
  flex: 1;
  min-width: 0;
}

.comment-header {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-bottom: 8px;
  font-size: 14px;
}

.comment-header time {
  font-size: 12px;
  color: var(--text-muted);
}

.reply-btn {
  margin-left: auto;
  border: 0;
  background: transparent;
  color: var(--text-muted);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  padding: 2px 8px;
  border-radius: 999px;
  transition: color 200ms ease, background-color 200ms ease;
}

.reply-btn:hover {
  color: var(--accent-color);
  background: var(--accent-soft);
}

.replying-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
  padding: 10px 14px;
  border-radius: 14px;
  background: var(--accent-soft);
  border: 1px solid var(--glass-spot-edge);
  font-size: 13.5px;
  color: var(--text-primary);
}

.cancel-reply {
  border: 0;
  background: transparent;
  color: var(--accent-color);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
}

.comment-content {
  font-size: 14.5px;
}

.comment-reply {
  margin-top: 12px;
  padding: 14px 16px;
  background: var(--bg-primary);
  border-radius: 14px;
}

.admin-badge {
  font-size: 11px;
  font-weight: 500;
  padding: 2px 8px;
  border-radius: 999px;
  color: #ffffff;
  background: var(--accent-color);
}

.no-comments {
  text-align: center;
  padding: 32px 0 8px;
  color: var(--text-muted);
  font-size: 14px;
}

/* 悬浮目录：left/显示与否由 JS 按正文容器位置计算 */
.toc-panel {
  position: fixed;
  top: 96px;
  width: 224px;
  max-height: calc(100vh - 140px);
  overflow-y: auto;
  padding: 16px 16px 16px 18px;
  border-radius: 20px;
  background: var(--glass-bg);
  border: 1px solid var(--glass-border);
  box-shadow: var(--glass-highlight), var(--apple-shadow-rest);
  backdrop-filter: saturate(170%) blur(18px);
  -webkit-backdrop-filter: saturate(170%) blur(18px);
}

.toc-title {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--text-muted);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  margin-bottom: 10px;
}

.toc-link {
  display: block;
  font-size: 13px;
  color: var(--text-secondary);
  padding: 5px 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.toc-link.lvl3 {
  padding-left: 14px;
  font-size: 12.5px;
}

.toc-link:hover,
.toc-link.active {
  color: var(--accent-color);
}

.toc-link.active {
  font-weight: 600;
}

@media (max-width: 768px) {
  .container {
    padding: 24px 18px 0;
  }

  .article-sheet {
    padding: 28px 20px;
  }

  .article-nav {
    grid-template-columns: 1fr;
  }

  .nav-next {
    text-align: left;
  }

  .comments-section {
    padding: 26px 20px;
  }

  .form-row {
    flex-direction: column;
    gap: 0;
  }
}
</style>