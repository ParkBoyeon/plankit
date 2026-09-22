<template>
  <div class="p-6">
    <h1 class="text-2xl font-semibold text-gray-800 mb-6">사용자 (관리자)</h1>

    <p
      v-if="error"
      class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2"
    >
      {{ error }}
    </p>

    <div class="bg-white border border-gray-200 rounded-xl overflow-hidden">
      <table class="w-full text-sm">
        <thead class="bg-gray-50 text-gray-500 text-left">
          <tr>
            <th class="px-4 py-3 font-medium">id</th>
            <th class="px-4 py-3 font-medium">아이디</th>
            <th class="px-4 py-3 font-medium">이름</th>
            <th class="px-4 py-3 font-medium">이메일</th>
            <th class="px-4 py-3 font-medium">권한</th>
            <th class="px-4 py-3 font-medium">가입일</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="user in users" :key="user.id" class="border-t border-gray-100">
            <td class="px-4 py-3 text-gray-400">{{ user.id }}</td>
            <td class="px-4 py-3 text-gray-800">{{ user.loginId }}</td>
            <td class="px-4 py-3 text-gray-800">{{ user.name }}</td>
            <td class="px-4 py-3 text-gray-500">{{ user.email ?? '-' }}</td>
            <td class="px-4 py-3">
              <span
                class="text-xs px-2 py-0.5 rounded-full font-medium"
                :class="
                  user.role === 'ADMIN' ? 'bg-purple-100 text-purple-600' : 'bg-gray-100 text-gray-500'
                "
                >{{ user.role }}</span
              >
            </td>
            <td class="px-4 py-3 text-gray-500">{{ user.createdAt?.slice(0, 10) }}</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import api, { type ApiResponse, errorMessage } from '@/lib/api'
import type { Me } from '@/stores/auth'

// GET /api/admin/users — 서버가 ADMIN 이 아니면 403 을 준다. 메뉴 / 라우트 숨김은 UX 일 뿐이다
const users = ref<Me[]>([])
const error = ref('')

onMounted(async () => {
  try {
    const response = await api.get<ApiResponse<Me[]>>('/admin/users')
    users.value = response.data.data
  } catch (e) {
    error.value = errorMessage(e)
  }
})
</script>
