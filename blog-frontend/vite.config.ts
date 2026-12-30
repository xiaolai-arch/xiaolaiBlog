import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import tailwindcss from '@tailwindcss/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'
import path from 'path'

const stripFramerMotionClientDirective = {
  name: 'strip-framer-motion-client-directive',
  enforce: 'pre' as const,
  transform(code: string, id: string) {
    if (!id.includes('/node_modules/framer-motion/') || !/^['"]use client['"];?\s*/.test(code)) {
      return null
    }
    return {
      code: code.replace(/^['"]use client['"];?\s*/, ''),
      map: null,
    }
  },
}

export default defineConfig({
  plugins: [
    vue(),
    tailwindcss(),
    stripFramerMotionClientDirective,
    // Import only the <el-*> components/directives actually used; the full CSS is still loaded in main.ts.
    Components({
      resolvers: [ElementPlusResolver({ importStyle: false })],
      dts: false,
    }),
  ],
  resolve: {
    alias: {
      '@': path.resolve(__dirname, 'src'),
      // React 岛（/film 原版组件）依赖的 Next.js 模块垫片
      'next/link': path.resolve(__dirname, 'src/film-island/shims/next-link.tsx'),
      'next/navigation': path.resolve(__dirname, 'src/film-island/shims/next-navigation.ts'),
    },
  },
  esbuild: {
    // 仅影响 .tsx/.jsx（React 岛）的 JSX 转换
    jsx: 'automatic',
  },
  build: {
    rollupOptions: {
      output: {
        // Keep the large 3D and UI runtimes out of the application entry chunk.
        manualChunks(id: string) {
          if (id.includes('/node_modules/three/')) return 'three-vendor'
          return undefined
        },
      },
    },
  },
  server: {
    port: 3000,
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true
      },
      '/uploads': {
        target: 'http://localhost:8081',
        changeOrigin: true
      }
    }
  }
})
