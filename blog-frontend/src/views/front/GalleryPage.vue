<template>
  <div class="gallery-page apple-container">
    <header class="apple-page-head gallery-header">
      <span class="editorial-kicker">Visual Archive · Gallery</span>
      <h1>我的图库</h1>
      <p class="gallery-subtitle">收集光影瞬间与精选画面，点击任意照片可开启键盘控制灯箱。</p>
      <router-link to="/gallery/3d" class="apple-btn-primary g3d-entry">步入式 3D 画廊 ↗</router-link>
    </header>

    <div class="category-filter" v-if="categories.length > 0">
      <button
        v-for="cat in categories"
        :key="cat.id"
        type="button"
        class="category-pill"
        :class="{ active: activeCategory === cat.id }"
        @click="switchCategory(cat.id)"
      >
        {{ cat.name }}
        <span class="category-count">{{ cat.count }}</span>
      </button>
    </div>

    <div v-if="loading" class="apple-state-card gallery-loading">
      <div class="loading-spinner"></div>
    </div>

    <div v-else-if="images.length === 0" class="apple-state-card gallery-empty">
      <p>暂无图片</p>
    </div>

    <div v-else class="gallery-grid">
      <SpotlightCard
        v-for="image in images"
        :key="image.id"
        interactive
        padding="10px"
        class="gallery-card"
        @click="openLightbox(image)"
      >
        <div class="card-image-wrapper">
          <img :src="image.url" :alt="image.title || image.originalName" loading="lazy" />
          <div class="card-overlay">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="white" stroke-width="2">
              <circle cx="11" cy="11" r="8" />
              <line x1="21" y1="21" x2="16.65" y2="16.65" />
              <line x1="11" y1="8" x2="11" y2="14" />
              <line x1="8" y1="11" x2="14" y2="11" />
            </svg>
          </div>
        </div>
        <div class="card-caption">
          <p class="caption-title">{{ image.title || image.originalName }}</p>
        </div>
      </SpotlightCard>
    </div>

    <div v-if="hasMore && images.length > 0" class="load-more">
      <button type="button" class="apple-btn-secondary load-more-btn" @click="loadMore" :disabled="loadingMore">
        {{ loadingMore ? '加载中...' : '加载更多' }}
      </button>
    </div>

    <Teleport to="body">
      <Transition name="lb-fade">
        <div v-if="lightboxImage" class="lightbox" role="dialog" aria-modal="true" aria-label="图片预览" @click.self="closeLightbox">
          <button type="button" class="lightbox-close" aria-label="关闭预览" @click="closeLightbox">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <line x1="18" y1="6" x2="6" y2="18" /><line x1="6" y1="6" x2="18" y2="18" />
            </svg>
          </button>
          <button type="button" class="lightbox-prev" aria-label="上一张" @click.stop="prevImage" :disabled="lightboxIndex <= 0">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="15 18 9 12 15 6" /></svg>
          </button>
          <div class="lightbox-content">
            <img :src="lightboxImage.url" :alt="lightboxImage.title || lightboxImage.originalName" />
            <div class="lightbox-meta">
              <p class="lightbox-caption">{{ lightboxImage.title || lightboxImage.originalName }}</p>
              <span class="lightbox-index">{{ lightboxIndex + 1 }} / {{ lightboxImages.length }}</span>
            </div>
          </div>
          <button type="button" class="lightbox-next" aria-label="下一张" @click.stop="nextImage" :disabled="lightboxIndex >= lightboxImages.length - 1">
            <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="9 18 15 12 9 6" /></svg>
          </button>
        </div>
      </Transition>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { galleryApi } from '@/api'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'

interface GalleryImage {
  id: number
  originalName: string
  title: string | null
  url: string
  categoryId: number | null
  createTime: string
}

interface Category {
  id: number
  name: string
  slug: string
  count: number
}

const categories = ref<Category[]>([])
const images = ref<GalleryImage[]>([])
const activeCategory = ref<number | null>(null)
const loading = ref(false)
const loadingMore = ref(false)

let currentPage = 1
const pageSize = 20
let totalCount = 0
const hasMore = ref(false)

const lightboxImage = ref<GalleryImage | null>(null)
const lightboxImages = ref<GalleryImage[]>([])
const lightboxIndex = ref(0)

function onKeydown(e: KeyboardEvent) {
  if (!lightboxImage.value) return
  if (e.key === 'Escape') {
    e.preventDefault()
    closeLightbox()
  } else if (e.key === 'ArrowLeft') {
    e.preventDefault()
    prevImage()
  } else if (e.key === 'ArrowRight') {
    e.preventDefault()
    nextImage()
  }
}

onMounted(async () => {
  window.addEventListener('keydown', onKeydown)
  await loadCategories()
  await loadImages()
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeydown)
  document.body.style.overflow = ''
})

async function loadCategories() {
  try {
    const res = await galleryApi.getCategories()
    if (res.data.code === 200) {
      categories.value = res.data.data || []
    }
  } catch {
    // Ignore
  }
}

async function loadImages(reset = true) {
  if (reset) {
    loading.value = true
    currentPage = 1
  }
  try {
    const res = await galleryApi.getImages({
      categoryId: activeCategory.value || undefined,
      page: currentPage,
      size: pageSize,
    })
    if (res.data.code === 200) {
      const data = res.data.data
      if (reset) {
        images.value = data.list || []
      } else {
        images.value.push(...(data.list || []))
      }
      totalCount = data.total
      hasMore.value = images.value.length < totalCount
    }
  } catch {
    // Ignore
  }
  loading.value = false
  loadingMore.value = false
}

function switchCategory(catId: number | null) {
  activeCategory.value = activeCategory.value === catId ? null : catId
  void loadImages()
}

function loadMore() {
  loadingMore.value = true
  currentPage++
  void loadImages(false)
}

function openLightbox(image: GalleryImage) {
  lightboxImages.value = images.value
  lightboxIndex.value = images.value.findIndex((i) => i.id === image.id)
  lightboxImage.value = image
  document.body.style.overflow = 'hidden'
}

function closeLightbox() {
  lightboxImage.value = null
  document.body.style.overflow = ''
}

function prevImage() {
  if (lightboxIndex.value > 0) {
    lightboxIndex.value--
    lightboxImage.value = lightboxImages.value[lightboxIndex.value]
  }
}

function nextImage() {
  if (lightboxIndex.value < lightboxImages.value.length - 1) {
    lightboxIndex.value++
    lightboxImage.value = lightboxImages.value[lightboxIndex.value]
  }
}
</script>

<style scoped>
.gallery-header {
  text-align: center;
}

.gallery-header h1 {
  margin-top: 8px;
}

.gallery-subtitle {
  margin: 12px auto 0 !important;
}

.g3d-entry {
  margin-top: 20px;
}

.category-filter {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
  margin-bottom: 32px;
}

.category-pill {
  padding: 8px 16px;
  border-radius: 999px;
  border: 1px solid var(--glass-ring);
  background: var(--card-bg);
  color: var(--text-secondary);
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  display: inline-flex;
  align-items: center;
  gap: 7px;
  transition: all 220ms var(--ease-spring);
}

.category-pill:hover {
  color: var(--accent-color);
  border-color: var(--glass-spot-edge);
  transform: translateY(-1px);
}

.category-pill.active {
  background: var(--accent-color);
  border-color: var(--accent-color);
  color: #ffffff;
  box-shadow: var(--apple-shadow-btn);
}

.category-count {
  font-family: var(--font-mono);
  font-size: 11.5px;
  opacity: 0.72;
}

.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

.gallery-card {
  border-radius: 22px;
}

.card-image-wrapper {
  position: relative;
  aspect-ratio: 4 / 3;
  border-radius: 14px;
  overflow: hidden;
  background: var(--bg-primary);
}

.card-image-wrapper img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 520ms var(--ease-spring);
}

.gallery-card:hover .card-image-wrapper img {
  transform: scale(1.05);
}

.card-overlay {
  position: absolute;
  inset: 0;
  background: rgba(10, 10, 14, 0.34);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 240ms ease;
}

.gallery-card:hover .card-overlay {
  opacity: 1;
}

.card-caption {
  padding: 10px 6px 4px;
}

.caption-title {
  font-size: 13.5px;
  font-weight: 500;
  color: var(--text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.loading-spinner {
  width: 32px;
  height: 32px;
  margin: 0 auto;
  border: 3px solid var(--bg-secondary);
  border-top-color: var(--accent-color);
  border-radius: 50%;
  animation: spin 0.75s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

.load-more {
  margin-top: 32px;
  text-align: center;
}

/* Liquid glass lightbox */
.lightbox {
  position: fixed;
  inset: 0;
  z-index: 1100;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px 64px;
  background: rgba(9, 9, 12, 0.86);
  backdrop-filter: blur(18px);
  -webkit-backdrop-filter: blur(18px);
}

.lightbox-content {
  max-width: min(1080px, 88vw);
  max-height: 86vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}

.lightbox-content img {
  max-width: 100%;
  max-height: 76vh;
  border-radius: 16px;
  box-shadow: 0 24px 64px rgba(0, 0, 0, 0.55);
  object-fit: contain;
}

.lightbox-meta {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  padding: 7px 16px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.16);
  color: #f5f5f7;
  font-size: 13.5px;
}

.lightbox-index {
  font-family: var(--font-mono);
  font-size: 12px;
  opacity: 0.72;
}

.lightbox-close,
.lightbox-prev,
.lightbox-next {
  position: fixed;
  width: 44px;
  height: 44px;
  border-radius: 999px;
  border: 1px solid rgba(255, 255, 255, 0.18);
  background: rgba(255, 255, 255, 0.10);
  backdrop-filter: blur(12px);
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color 200ms ease, transform 200ms ease;
}

.lightbox-close:hover,
.lightbox-prev:hover:not(:disabled),
.lightbox-next:hover:not(:disabled) {
  background: rgba(255, 255, 255, 0.22);
}

.lightbox-close {
  top: 22px;
  right: 22px;
}

.lightbox-prev {
  left: 22px;
  top: 50%;
  transform: translateY(-50%);
}

.lightbox-next {
  right: 22px;
  top: 50%;
  transform: translateY(-50%);
}

.lightbox-prev:disabled,
.lightbox-next:disabled {
  opacity: 0.28;
  cursor: default;
}

.lb-fade-enter-active,
.lb-fade-leave-active {
  transition: opacity 200ms ease;
}

.lb-fade-enter-from,
.lb-fade-leave-to {
  opacity: 0;
}

@media (max-width: 640px) {
  .lightbox {
    padding: 24px 16px;
  }
  .lightbox-prev,
  .lightbox-next {
    top: auto;
    bottom: 20px;
    transform: none;
  }
}
</style>
