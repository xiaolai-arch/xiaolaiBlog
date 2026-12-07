<template>
  <div class="about-page apple-container-narrow">
    <!-- Hero -->
    <header class="apple-page-head">
      <h1>关于我</h1>
      <p>记录全栈开发、AI Agent 探索与工程实践。</p>
    </header>

    <div class="about-sections">
      <section class="apple-card profile-card">
        <div class="about-profile">
          <div class="avatar"><img :src="avatarUrl" alt="头像" /></div>
          <p class="about-lead">
            {{ description || 'CV 出身、正在转向 AI Agent 方向的开发者。这里记录学习笔记、项目实践和一些还没整理完的想法。' }}
          </p>
        </div>
      </section>

      <!-- NOW -->
      <section class="apple-card now-card">
        <h2>现在在做</h2>
        <ul class="now-list">
          <li><strong>转型进行时</strong> — 从 Java 后端开发工程师转向全栈工程师</li>
          <li><strong>AI Agent 开发</strong> — 当前在做 Claude / Codex 的 Skills 开发</li>
        </ul>
      </section>

      <!-- 技术栈 -->
      <section class="apple-card stack-section">
        <h2>技术栈</h2>
        <div v-for="group in stackGroups" :key="group.label" class="stack-group">
          <p class="stack-label">{{ group.label }}</p>
          <div class="stack-pills">
            <component
              :is="t.href ? 'a' : 'span'"
              v-for="t in group.items"
              :key="t.name"
              :href="t.href || undefined"
              :target="t.href && t.href.startsWith('http') ? '_blank' : undefined"
              :rel="t.href && t.href.startsWith('http') ? 'noopener' : undefined"
              class="stack-pill"
              :class="{ clickable: !!t.href }"
            >
              <svg v-if="t.icon" viewBox="0 0 24 24" aria-hidden="true"><path :d="techIconPaths[t.icon]" /></svg>
              {{ t.name }}
            </component>
          </div>
        </div>
      </section>

      <!-- GitHub 年度贡献热力图 -->
      <GithubActivity v-if="githubUser" :user="githubUser" />

      <!-- 自我介绍（后台可编辑；无内容时不渲染） -->
      <section v-if="content" class="apple-card about-content-wrap">
        <div v-if="loading" class="loading">加载中...</div>
        <div v-else class="about-content markdown-body" v-html="sanitizedContent"></div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import DOMPurify from 'dompurify'
import { siteApi } from '@/api'
import { techIconPaths } from '@/data/techIcons'
import GithubActivity from '@/components/GithubActivity.vue'
import avatarUrl from '@/assets/avatar.png'

const content = ref('')
const loading = ref(true)
const description = ref('')
const github = ref('')
const email = ref('')
const sanitizedContent = computed(() => {
  const html = DOMPurify.sanitize(content.value, {
    USE_PROFILES: { html: true },
    FORBID_TAGS: ['form', 'input', 'button', 'style'],
    FORBID_ATTR: ['style'],
  })
  const document = new DOMParser().parseFromString(html, 'text/html')
  document.querySelectorAll('a[target="_blank"]').forEach(link => {
    link.setAttribute('rel', 'noopener noreferrer')
  })
  return document.body.innerHTML
})

/* 从 GitHub 主页链接解析用户名，供贡献热力图使用 */
const githubUser = computed(() => {
  const m = github.value.match(/github\.com\/([A-Za-z0-9-]+)/)
  return m ? m[1] : ''
})

interface StackItem { name: string; icon?: string; href?: string }
const stackGroups = computed<Array<{ label: string; items: StackItem[] }>>(() => [
  {
    label: '前端',
    items: [
      { name: 'Vue 3', icon: 'vue' },
      { name: 'Vue Router', },
      { name: 'Pinia', },
      { name: 'TypeScript', icon: 'ts' },
      { name: 'Vite', icon: 'vite' },
      { name: 'Axios', icon: 'axios' },
      { name: 'Element Plus' },
      { name: 'Three.js', icon: 'three' },
    ],
  },
  {
    label: '后端',
    items: [
      { name: 'Java', icon: 'java' },
      { name: 'Spring Boot', icon: 'spring' },
      { name: 'Spring Cloud' },
      { name: 'MyBatis-Plus' },
      { name: 'MySQL', icon: 'mysql' },
      { name: 'Redis', icon: 'redis' },
      { name: 'RabbitMQ', icon: 'rabbitmq' },
      { name: 'Elasticsearch', icon: 'es' },
      { name: 'Docker', icon: 'docker' },
      { name: 'Jenkins', icon: 'jenkins' },
    ],
  },
  {
    label: 'AI 工具',
    items: [
      { name: 'Claude Code', icon: 'claude' },
      { name: 'Codex', icon: 'openai' },
      { name: 'Skills 开发' },
      { name: 'Python', icon: 'python' },
      { name: 'PyTorch', icon: 'pytorch' },
    ],
  },
  {
    label: '数据采集',
    items: [
      { name: 'Scrapy', icon: 'scrapy' },
      { name: 'Playwright' },
      { name: 'XPath / lxml' },
    ],
  },
  {
    label: '找到我',
    items: [
      ...(github.value ? [{ name: 'GitHub', icon: 'github', href: github.value }] : []),
      ...(email.value ? [{ name: '邮箱', href: `mailto:${email.value}` }] : []),
    ],
  },
])

onMounted(async () => {
  try {
    const [aboutRes, configRes] = await Promise.all([siteApi.getAbout(), siteApi.getConfig()])
    if (aboutRes.data.code === 200) {
      content.value = aboutRes.data.data.content || ''
    }
    if (configRes.data.code === 200) {
      const config = configRes.data.data
      description.value = config.site_description || config.site_subtitle || ''
      github.value = config.social_github || ''
      email.value = config.social_email || ''
    }
  } catch (_) {
    content.value = '<p>介绍加载失败。</p>'
  }
  loading.value = false
})
</script>

<style scoped>
.about-sections {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.about-profile {
  display: flex;
  gap: 24px;
  align-items: center;
}

.avatar {
  width: 96px;
  height: 96px;
  border-radius: 50%;
  overflow: hidden;
  flex: none;
  box-shadow: var(--apple-shadow-rest);
}

.avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.about-lead {
  font-size: 17px;
  line-height: 1.65;
  color: var(--text-secondary);
}

.now-card h2,
.stack-section h2 {
  font-size: 22px;
  font-weight: 600;
  margin-bottom: 16px;
}

.now-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.now-list li {
  font-size: 15px;
  line-height: 1.65;
  color: var(--text-secondary);
}

.now-list strong {
  color: var(--text-primary);
  font-weight: 600;
}

.stack-group + .stack-group {
  margin-top: 22px;
}

.stack-label {
  font-size: 13px;
  font-weight: 500;
  color: var(--text-muted);
  margin-bottom: 10px;
}

.stack-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.stack-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 7px 15px;
  border-radius: 999px;
  background: var(--bg-primary);
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--text-primary);
  transition: transform 300ms var(--apple-ease), background-color 300ms var(--apple-ease), color 300ms var(--apple-ease);
}

.stack-pill.clickable:hover {
  background: var(--accent-color);
  color: #ffffff;
  transform: translateY(-2px);
}

.stack-pill svg {
  width: 15px;
  height: 15px;
  fill: currentColor;
  opacity: 0.72;
  flex-shrink: 0;
}

.loading {
  text-align: center;
  padding: 40px;
  color: var(--text-muted);
}

@media (max-width: 720px) {
  .about-profile {
    flex-direction: column;
    text-align: center;
  }

  .stack-pills {
    gap: 8px;
  }

  .stack-pill {
    padding: 6px 12px;
    font-size: 12px;
  }
}
</style>
