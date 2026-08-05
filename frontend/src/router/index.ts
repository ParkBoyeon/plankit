import { createRouter, createWebHistory } from 'vue-router'
import Dashboard from '@/views/Dashboard.vue'
import Projects from '@/views/Projects.vue'
import TaskBoard from '@/views/TaskBoard.vue'
import Calendar from '@/views/Calendar.vue'
// import Settings from '@/views/Settings.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', component: Dashboard },
    { path: '/projects', component: Projects },
    { path: '/tasks', component: TaskBoard },
    { path: '/calendar', component: Calendar },
    // { path: '/settings', component: Settings },
  ],
})

export default router
