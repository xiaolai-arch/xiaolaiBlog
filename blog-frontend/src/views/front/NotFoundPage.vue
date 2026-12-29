<template>
  <section class="not-found apple-container-narrow">
    <div class="nf-stage glass-panel">
      <span class="editorial-kicker">Error · Route Missing</span>
      <p class="nf-code" aria-hidden="true">404</p>
      <h1>这页已经搬家，或者从未存在。</h1>
      <p class="nf-desc">
        你可能访问了已下线的旧工具路径，或者地址里有拼写误差。试试从下面重新出发，或按
        <kbd>⌘K</kbd> 唤起全站搜索。
      </p>
      <div class="nf-actions">
        <router-link to="/" class="apple-btn-primary">返回首页</router-link>
        <router-link to="/archives" class="apple-btn-secondary">浏览文章归档</router-link>
        <router-link to="/lab" class="apple-btn-secondary">去创意实验室</router-link>
        <router-link to="/search" class="apple-btn-secondary">站内搜索</router-link>
      </div>
    </div>
  </section>
</template>

<style scoped>
.not-found {
  padding: 72px 24px 40px;
}

.nf-stage {
  border-radius: 30px;
  padding: clamp(44px, 8vw, 76px) clamp(24px, 6vw, 56px);
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.nf-code {
  font-family: var(--font-display);
  font-size: clamp(84px, 16vw, 152px);
  font-weight: 700;
  line-height: 0.95;
  letter-spacing: -0.05em;
  background: linear-gradient(135deg, var(--text-primary) 15%, var(--accent-color) 90%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
  margin: 6px 0;
}

.nf-stage h1 {
  font-size: clamp(22px, 3vw, 30px);
  font-weight: 600;
}

.nf-desc {
  max-width: 48ch;
  font-size: 15.5px;
  line-height: 1.65;
  color: var(--text-muted);
}

.nf-desc kbd {
  font-family: var(--font-mono);
  font-size: 12px;
  padding: 2px 6px;
  border-radius: 6px;
  background: var(--bg-secondary);
  color: var(--text-primary);
  border: 1px solid var(--glass-ring);
}

.nf-actions {
  margin-top: 12px;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
}
</style>
