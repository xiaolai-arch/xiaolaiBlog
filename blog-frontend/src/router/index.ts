import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { readStoredUser } from '@/utils/accountStorage'

const SITE_NAME = '咲来 Blog'

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: () => import('@/layouts/FrontLayout.vue'),
    children: [
      { path: '', name: 'Home', component: () => import('@/views/front/HomePage.vue'), meta: { title: SITE_NAME } },
      { path: 'articles/:slug', name: 'ArticleDetail', component: () => import('@/views/front/ArticleDetail.vue'), meta: { title: `文章详情 · ${SITE_NAME}` } },
      { path: 'categories', name: 'Categories', component: () => import('@/views/front/CategoriesPage.vue'), meta: { title: `分类 · ${SITE_NAME}` } },
      { path: 'categories/:slug', name: 'CategoryDetail', component: () => import('@/views/front/CategoryDetail.vue'), meta: { title: `分类文章 · ${SITE_NAME}` } },
      { path: 'tags', name: 'Tags', component: () => import('@/views/front/TagsPage.vue'), meta: { title: `标签 · ${SITE_NAME}` } },
      { path: 'tags/:slug', name: 'TagDetail', component: () => import('@/views/front/TagDetail.vue'), meta: { title: `标签文章 · ${SITE_NAME}` } },
      { path: 'archives', name: 'Archives', component: () => import('@/views/front/ArchivesPage.vue'), meta: { title: `文章归档 · ${SITE_NAME}` } },
      { path: 'search', name: 'Search', component: () => import('@/views/front/SearchPage.vue'), meta: { title: `搜索 · ${SITE_NAME}` } },
      { path: 'gallery', name: 'Gallery', component: () => import('@/views/front/GalleryPage.vue'), meta: { title: `我的图库 · ${SITE_NAME}` } },
      { path: 'projects', name: 'Projects', component: () => import('@/views/front/ProjectsPage.vue'), meta: { title: `项目 · ${SITE_NAME}` } },
      { path: 'projects/:slug', name: 'ProjectDetail', component: () => import('@/views/front/ProjectDetailPage.vue'), meta: { title: `项目详情 · ${SITE_NAME}` } },
      { path: 'series', name: 'Series', component: () => import('@/views/front/SeriesPage.vue'), meta: { title: `文章系列 · ${SITE_NAME}` } },
      { path: 'lab', name: 'CreativeLab', component: () => import('@/views/front/CreativeLabPage.vue'), meta: { title: `创意实验室 · ${SITE_NAME}` } },
      { path: 'about', name: 'About', component: () => import('@/views/front/AboutPage.vue'), meta: { title: `关于我 · ${SITE_NAME}` } },
      { path: 'changelog', name: 'Changelog', component: () => import('@/views/front/ChangelogPage.vue'), meta: { title: `更新日志 · ${SITE_NAME}` } },
      { path: 'toys/sketchbook', name: 'ToySketchbook', component: () => import('@/views/front/toys/SketchbookPage.vue'), meta: { title: `数字速写本 · ${SITE_NAME}` } },
      { path: ':pathMatch(.*)*', name: 'NotFound', component: () => import('@/views/front/NotFoundPage.vue'), meta: { title: `页面未找到 · ${SITE_NAME}` } },
    ]
  },
  {
    // 沉浸式胶片页：整页滚动驱动换片，独立于站点布局（同 3D 画廊模式）
    path: '/film',
    name: 'Film',
    component: () => import('@/views/front/FilmPage.vue'),
    meta: { title: `胶片图集 · ${SITE_NAME}` },
  },
  {
    // 音乐书架页（参考站 library 形态）：专辑封面书墙 + 底部播放条
    path: '/music',
    name: 'MusicLibrary',
    component: () => import('@/views/front/MusicLibraryPage.vue'),
    meta: { title: `音乐书架 · ${SITE_NAME}` },
  },
  {
    // Fully immersive: the room is its own fullscreen shell, so it sits outside
    // FrontLayout rather than fighting the site header's stacking order.
    path: '/gallery/3d',
    name: 'Gallery3D',
    component: () => import('@/views/front/GalleryRoomPage.vue'),
    meta: { title: `3D 美术馆 · ${SITE_NAME}` },
  },
  {
    // 拍立得工作室：React 岛全屏沉浸式（原版自带返回/信息按钮），与 3D 展厅同级；
    // alias 保持原版 Restart 按钮的 /project/polaroid 路径可用
    path: '/toys/polaroid',
    alias: '/project/polaroid',
    name: 'ToyPolaroid',
    component: () => import('@/views/front/toys/PolaroidStudioPage.vue'),
    meta: { title: `拍立得工作室 · ${SITE_NAME}` },
  },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    redirect: '/admin/dashboard',
    children: [
      { path: 'login', name: 'AdminLogin', component: () => import('@/views/admin/LoginPage.vue'), meta: { title: `后台登录 · ${SITE_NAME}` } },
      { path: 'dashboard', name: 'Dashboard', component: () => import('@/views/admin/DashboardPage.vue'), meta: { requiresAuth: true, title: `概览 · 管理后台` } },
      { path: 'articles', name: 'ArticleList', component: () => import('@/views/admin/ArticleListPage.vue'), meta: { requiresAuth: true, title: `文章管理 · 管理后台` } },
      { path: 'articles/create', name: 'ArticleCreate', component: () => import('@/views/admin/ArticleEditPage.vue'), meta: { requiresAuth: true, title: `新建文章 · 管理后台` } },
      { path: 'articles/:id/edit', name: 'ArticleEdit', component: () => import('@/views/admin/ArticleEditPage.vue'), meta: { requiresAuth: true, title: `编辑文章 · 管理后台` } },
      { path: 'categories', name: 'AdminCategories', component: () => import('@/views/admin/CategoryManagePage.vue'), meta: { requiresAuth: true, title: `分类管理 · 管理后台` } },
      { path: 'tags', name: 'AdminTags', component: () => import('@/views/admin/TagManagePage.vue'), meta: { requiresAuth: true, title: `标签管理 · 管理后台` } },
      { path: 'comments', name: 'CommentManage', component: () => import('@/views/admin/CommentManagePage.vue'), meta: { requiresAuth: true, title: `评论管理 · 管理后台` } },
      { path: 'media', name: 'MediaManage', component: () => import('@/views/admin/MediaManagePage.vue'), meta: { requiresAuth: true, title: `媒体库 · 管理后台` } },
      { path: 'gallery', name: 'GalleryMap', component: () => import('@/views/admin/GalleryMapPage.vue'), meta: { requiresAuth: true, title: `画廊映射 · 管理后台` } },
      { path: 'music', name: 'MusicManage', component: () => import('@/views/admin/MusicManagePage.vue'), meta: { requiresAuth: true, title: `音乐管理 · 管理后台` } },
      { path: 'settings', name: 'SiteSettings', component: () => import('@/views/admin/SiteSettingsPage.vue'), meta: { requiresAuth: true, title: `站点设置 · 管理后台` } },
    ]
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, _from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0 }
  },
})

router.beforeEach((to, _from, next) => {
  document.title = (to.meta.title as string) || SITE_NAME
  const token = localStorage.getItem('token')
  const user = readStoredUser<{ role?: string }>()

  if (to.meta.requiresAuth) {
    if (!token || user?.role !== 'admin') {
      next({ name: 'AdminLogin' })
      return
    }
  }
  next()
})

export default router
