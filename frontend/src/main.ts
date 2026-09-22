import './assets/main.css'

import { createApp } from 'vue'
import { createPinia } from 'pinia'

import App from './App.vue'
import router from './router'
import { setUnauthenticatedHandler } from './lib/api'
import { useAuthStore } from './stores/auth'
import { useProjectStore } from './stores/project'
import { useTaskStore } from './stores/task'

const app = createApp(App)

app.use(createPinia())
app.use(router)

// refresh 까지 실패하면(세션 만료 / 로그아웃됨 / 재사용 탐지로 무효화) 화면 상태를 비우고 로그인 화면으로
setUnauthenticatedHandler(() => {
  useAuthStore().clearSession()
  useProjectStore().clear()
  useTaskStore().clear()
  const current = router.currentRoute.value
  if (!current.meta.public) {
    router.push({ path: '/login', query: { redirect: current.fullPath, expired: '1' } })
  }
})

// 첫 화면 가드(세션 복구 포함)가 끝난 뒤 그린다 — 로그인 여부가 정해지기 전에 사이드바가 깜빡이지 않게
router.isReady().then(() => app.mount('#app'))
