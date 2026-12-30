import { defineConfig, mergeConfig } from 'vite'
import base from './vite.config'

const previewBackendUrl = process.env.PREVIEW_BACKEND_URL || 'http://127.0.0.1:8081'

export default mergeConfig(base, defineConfig({
  preview: {
    port: 4173,
    proxy: {
      '/api': { target: previewBackendUrl, changeOrigin: true },
      '/uploads': { target: previewBackendUrl, changeOrigin: true },
    },
  },
}))
