import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import vueDevTools from 'vite-plugin-vue-devtools'
import tailwindcss from '@tailwindcss/vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
    vueDevTools(),
    tailwindcss(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  // Docker 의 nginx 와 같은 구조 — 브라우저는 5173 만 보고, /api 는 여기서 백엔드로 넘긴다.
  // 주의: 백엔드에는 여전히 CORS 요청으로 보인다(Origin 5173 ≠ 받은 Host).
  // 통과하는 것은 SecurityConfig 의 허용 Origin 에 5173 이 있기 때문이다.
  server: {
    proxy: {
      '/api': 'http://localhost:8092',
    },
  },
})
