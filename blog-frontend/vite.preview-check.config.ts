import { defineConfig, mergeConfig } from 'vite'
import base from './vite.config'

export default mergeConfig(base, defineConfig({
  preview: {
    port: 4173,
    proxy: {
      '/api': { target: 'http://example.invalid', changeOrigin: true },
      '/uploads': { target: 'http://example.invalid', changeOrigin: true },
    },
  },
}))
