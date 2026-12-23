import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import AutoImport from 'unplugin-auto-import/vite'
import Components from 'unplugin-vue-components/vite'
import { ElementPlusResolver } from 'unplugin-vue-components/resolvers'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    // Element Plus 按需引入：这里让 ElMessage / ElMessageBox 等 API 无需手写 import
    AutoImport({
      resolvers: [ElementPlusResolver()],
      dts: false
    }),
    // Element Plus 按需引入：模板里用到的组件 + 对应样式自动引入
    Components({
      resolvers: [ElementPlusResolver()],
      dts: false
    })
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    // 默认只监听 localhost；需要手机局域网调试时用 scripts/start-dev.ps1 -Lan 显式开启
    host: process.env.DEV_LAN === '1' ? true : 'localhost',
    port: 5173,
    strictPort: true,
    // 不配 proxy：跨域由后端 CorsFilter 处理
    open: false
  }
})
