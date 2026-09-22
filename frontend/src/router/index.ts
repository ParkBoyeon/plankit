import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'
import Projects from '@/views/Projects.vue'
import TaskBoard from '@/views/TaskBoard.vue'
import TaskSearch from '@/views/TaskSearch.vue'
import Calendar from '@/views/Calendar.vue'
import Login from '@/views/Login.vue'
import AdminUsers from '@/views/AdminUsers.vue'
import { useAuthStore } from '@/stores/auth'
// import Settings from '@/views/Settings.vue'

declare module 'vue-router' {
  interface RouteMeta {
    public?: boolean // 로그인 없이 접근 (로그인 화면)
    admin?: boolean // ADMIN 만 접근
  }
}

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/login', component: Login, meta: { public: true } },
    { path: '/', component: Dashboard },
    { path: '/projects', component: Projects },
    { path: '/tasks', component: TaskBoard },
    { path: '/tasks/search', component: TaskSearch },
    { path: '/calendar', component: Calendar },
    { path: '/admin/users', component: AdminUsers, meta: { admin: true } },
    // { path: '/settings', component: Settings },
  ],
})

/**
 * 화면 이동 가드. 서버가 모든 API 에서 인증 / 권한을 다시 검사하므로 이것은 보안 장치가 아니라
 * "로그인 안 된 상태로 빈 화면을 보여주지 않기" 위한 UX 장치다.
 */
router.beforeEach(async (to) => {
  const auth = useAuthStore()
  await auth.bootstrap() // 첫 이동에서만 실제로 동작 — refresh 쿠키로 세션 복구

  if (to.meta.public) {
    return auth.isLoggedIn ? '/' : true
  }
  if (!auth.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.meta.admin && !auth.isAdmin) {
    return '/'
  }
  return true
})

export default router
