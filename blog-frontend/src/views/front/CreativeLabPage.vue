<template>
  <div class="lab-page apple-container">
    <header class="apple-page-head lab-head">
      <div>
        <span class="editorial-kicker">Creative Lab · Interactive Experiments</span>
        <h1>创意实验室</h1>
        <p>
          把博客里的硬核图形与交互实验独立收拢在这里：按需加载 Three.js 程序化材质、Anime.js 参数过渡、2D 物理胶囊游乐场与 Web Audio 程序化合成微音效。
        </p>
      </div>

      <div class="lab-tabs glass-panel" role="tablist" aria-label="实验室模式切换">
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'shader'"
          class="lab-tab"
          :class="{ active: activeTab === 'shader' }"
          @click="activeTab = 'shader'"
        >
          程序化材质工坊
        </button>
        <button
          type="button"
          role="tab"
          :aria-selected="activeTab === 'physics'"
          class="lab-tab"
          :class="{ active: activeTab === 'physics' }"
          @click="activeTab = 'physics'"
        >
          微重力物理游乐场
        </button>
      </div>
    </header>

    <section class="apple-card lab-stage-card">
      <ProceduralShaderLab v-if="activeTab === 'shader'" />
      <PhysicsPlayground v-else />
    </section>

    <section class="more-exp">
      <div class="more-head">
        <span class="editorial-kicker">Interactive Archive</span>
        <h2>更多互动体验</h2>
      </div>
      <div class="exp-grid">
        <SpotlightCard
          v-for="item in experiences"
          :key="item.to"
          :to="item.to"
          interactive
          padding="22px"
          class="exp-card"
        >
          <div class="exp-top">
            <span class="exp-tag">{{ item.tag }}</span>
            <span class="exp-arrow" aria-hidden="true">↗</span>
          </div>
          <h3>{{ item.title }}</h3>
          <p>{{ item.desc }}</p>
        </SpotlightCard>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import SpotlightCard from '@/components/motion/SpotlightCard.vue'
import ProceduralShaderLab from '@/components/lab/ProceduralShaderLab.vue'
import PhysicsPlayground from '@/components/lab/PhysicsPlayground.vue'

const activeTab = ref<'shader' | 'physics'>('shader')

const experiences = [
  {
    to: '/gallery/3d',
    tag: 'THREE.JS · 3D',
    title: '3D 美术馆',
    desc: '可拖拽环视、键盘漫游、点击聚焦赏析的步入式白盒名画展厅。',
  },
  {
    to: '/toys/polaroid',
    tag: 'REACT ISLAND',
    title: '拍立得工作室',
    desc: '自由切换机身色彩、拍摄滤镜与手写日期的拍立得互动玩具。',
  },
  {
    to: '/toys/sketchbook',
    tag: 'CANVAS 2D',
    title: '数字速写本',
    desc: '随时打开画几笔、撤销重做并一键导出 PNG 的轻量纸面画板。',
  },
  {
    to: '/film',
    tag: 'SCROLL DRIVEN',
    title: '胶片图集',
    desc: '由整页滚动驱动换片显影的沉浸式摄影浏览体验。',
  },
  {
    to: '/music',
    tag: 'AUDIO · LYRICS',
    title: '音乐书架',
    desc: '收藏专辑书墙、底部液态玻璃播放条与可展开歌词抽屉。',
  },
]
</script>

<style scoped>
.lab-head {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.lab-head h1 {
  margin-top: 8px;
}

.lab-tabs {
  display: inline-flex;
  align-self: flex-start;
  gap: 4px;
  padding: 5px;
  border-radius: 999px;
}

.lab-tab {
  border: 0;
  background: transparent;
  color: var(--text-secondary);
  font-size: 13.5px;
  font-weight: 500;
  padding: 8px 18px;
  border-radius: 999px;
  cursor: pointer;
  transition: all 220ms var(--ease-spring);
}

.lab-tab:hover {
  color: var(--text-primary);
}

.lab-tab.active {
  background: var(--accent-color);
  color: #ffffff;
  box-shadow: var(--apple-shadow-btn);
}

.lab-stage-card {
  padding: 24px;
}

.more-exp {
  margin-top: 44px;
}

.more-head {
  margin-bottom: 18px;
}

.more-head h2 {
  margin-top: 4px;
  font-size: 24px;
  font-weight: 600;
}

.exp-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.exp-card {
  min-height: 152px;
}

.exp-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 14px;
}

.exp-tag {
  font-family: var(--font-mono);
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--accent-color);
  background: var(--accent-soft);
  padding: 3px 9px;
  border-radius: 999px;
}

.exp-arrow {
  font-size: 15px;
  color: var(--text-muted);
  transition: transform 220ms var(--ease-spring), color 220ms ease;
}

.exp-card:hover .exp-arrow {
  transform: translate(2px, -2px);
  color: var(--accent-color);
}

.exp-card h3 {
  font-size: 17px;
  font-weight: 600;
  color: var(--text-primary);
}

.exp-card p {
  margin-top: 6px;
  font-size: 13.5px;
  line-height: 1.55;
  color: var(--text-muted);
}

@media (max-width: 960px) {
  .exp-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .lab-stage-card {
    padding: 16px;
  }
  .exp-grid {
    grid-template-columns: 1fr;
  }
}
</style>
