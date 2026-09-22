<template>
  <div class="min-h-screen bg-gray-50 flex items-center justify-center">
    <div class="bg-white border border-gray-200 rounded-xl p-10 w-[26rem] shadow-sm">
      <h1 class="text-2xl font-semibold text-gray-800 mb-1">Jira Lite</h1>
      <p class="text-sm text-gray-400 mb-6">{{ mode === 'login' ? '로그인' : '회원가입' }}</p>

      <p
        v-if="expired && mode === 'login'"
        class="mb-4 text-sm text-amber-700 bg-amber-50 border border-amber-200 rounded-md px-3 py-2"
      >
        세션이 만료되었습니다. 다시 로그인해 주세요.
      </p>
      <p
        v-if="notice"
        class="mb-4 text-sm text-green-700 bg-green-50 border border-green-200 rounded-md px-3 py-2"
      >
        {{ notice }}
      </p>
      <p
        v-if="error"
        class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
      >
        {{ error }}
      </p>

      <form class="flex flex-col gap-3" @submit.prevent="submit">
        <input
          v-model="form.loginId"
          placeholder="아이디 (영문 소문자 / 숫자 4~30자)"
          autocomplete="username"
          class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
        />
        <input
          v-model="form.password"
          type="password"
          placeholder="비밀번호 (8자 이상)"
          :autocomplete="mode === 'login' ? 'current-password' : 'new-password'"
          class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
        />
        <template v-if="mode === 'signup'">
          <input
            v-model="form.name"
            placeholder="이름"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="form.email"
            type="email"
            placeholder="이메일 (선택)"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
        </template>

        <button
          type="submit"
          :disabled="submitting"
          class="mt-2 bg-blue-600 hover:bg-blue-700 disabled:opacity-50 text-white px-5 py-2.5 rounded-md text-sm font-medium transition-colors cursor-pointer"
        >
          {{ mode === 'login' ? '로그인' : '가입하기' }}
        </button>
      </form>

      <button
        @click="toggleMode"
        class="mt-4 w-full text-sm text-gray-500 hover:text-gray-800 cursor-pointer"
      >
        {{ mode === 'login' ? '계정이 없나요? 회원가입' : '이미 계정이 있나요? 로그인' }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/lib/api'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()

const mode = ref<'login' | 'signup'>('login')
const form = reactive({ loginId: '', password: '', name: '', email: '' })
const error = ref('')
const notice = ref('')
const submitting = ref(false)

const expired = computed(() => route.query.expired === '1')

function toggleMode() {
  mode.value = mode.value === 'login' ? 'signup' : 'login'
  error.value = ''
  notice.value = ''
}

async function submit() {
  error.value = ''
  notice.value = ''
  submitting.value = true
  try {
    if (mode.value === 'signup') {
      await auth.signup({ ...form })
      mode.value = 'login'
      form.password = ''
      notice.value = '가입되었습니다. 로그인해 주세요.'
      return
    }
    await auth.login(form.loginId, form.password)
    // 로그인 전 가려던 화면으로. 외부 주소로 튕기지 않도록 앱 내부 경로만 허용한다
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.push(redirect.startsWith('/') && !redirect.startsWith('//') ? redirect : '/')
  } catch (e) {
    error.value = errorMessage(e)
  } finally {
    submitting.value = false
  }
}
</script>
