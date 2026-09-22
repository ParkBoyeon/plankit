<template>
  <div class="w-56 h-screen bg-white border-r border-gray-200 flex flex-col">
    <!-- 유저 영역 -->
    <div class="flex items-center gap-3 p-4 border-b border-gray-200">
      <div
        class="w-9 h-9 rounded-lg bg-blue-600 text-white flex items-center justify-center text-sm font-semibold"
      >
        {{ initial }}
      </div>
      <div class="min-w-0">
        <p class="text-sm font-semibold text-gray-800 truncate">{{ auth.me?.name }}</p>
        <p class="text-xs text-gray-400 truncate">
          {{ auth.me?.loginId }}
          <span
            v-if="auth.isAdmin"
            class="ml-1 px-1.5 py-0.5 rounded bg-purple-100 text-purple-600 font-medium"
            >ADMIN</span
          >
        </p>
      </div>
    </div>

    <!-- 로고 영역 -->
    <div class="px-4 pt-4 pb-2">
      <h1 class="text-gray-800 font-semibold text-lg">Jira Lite</h1>
    </div>

    <!-- 메뉴 영역 -->
    <nav class="flex-1 px-2 flex flex-col gap-1">
      <RouterLink
        v-for="item in menu"
        :key="item.to"
        :to="item.to"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        exact-active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
      >
        {{ item.label }}
      </RouterLink>
    </nav>

    <!-- 로그아웃 -->
    <div class="p-2 border-t border-gray-200">
      <button
        @click="onLogout"
        class="w-full text-left text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
      >
        로그아웃
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { useProjectStore } from '@/stores/project'
import { useTaskStore } from '@/stores/task'

const auth = useAuthStore()
const router = useRouter()

const initial = computed(() => auth.me?.name?.slice(0, 2) ?? '')

// Settings 는 route 가 주석 처리되어 있어 메뉴에서도 뺐다
const menu = computed(() => [
  { to: '/', label: 'Dashboard' },
  { to: '/projects', label: 'Projects' },
  { to: '/tasks', label: 'Kanban' },
  { to: '/tasks/search', label: 'Task 검색' },
  { to: '/calendar', label: 'Calendar' },
  ...(auth.isAdmin ? [{ to: '/admin/users', label: '사용자 (관리자)' }] : []),
])

async function onLogout() {
  await auth.logout()
  useProjectStore().clear()
  useTaskStore().clear()
  router.push('/login')
}
</script>

<style scoped></style>
