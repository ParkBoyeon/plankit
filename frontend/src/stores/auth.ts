import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import api, {
  type ApiResponse,
  logoutRequest,
  refreshAccessToken,
  setAccessToken,
} from '@/lib/api.ts'

/**
 * 인터페이스 영역
 */
export interface Me {
  id: number
  loginId: string
  email: string | null
  name: string
  role: 'USER' | 'ADMIN'
  createdAt: string
}

export interface SignupInput {
  loginId: string
  password: string
  name: string
  email?: string
}

/**
 * Store 영역
 * 토큰 자체는 lib/api.ts 가 메모리에 들고 있고, 이 store 는 "누가 로그인했는가" 를 들고 있다.
 * role 은 토큰에 없으므로 /api/users/me 로 확인한다(서버가 매 요청 DB 에서 읽는 값과 같은 출처).
 */
export const useAuthStore = defineStore('auth', () => {
  const me = ref<Me | null>(null)
  const bootstrapped = ref(false)

  const isLoggedIn = computed(() => me.value !== null)
  const isAdmin = computed(() => me.value?.role === 'ADMIN')

  async function fetchMe() {
    const response = await api.get<ApiResponse<Me>>('/users/me')
    me.value = response.data.data
  }

  async function login(loginId: string, password: string) {
    const response = await api.post<ApiResponse<{ accessToken: string }>>('/auth/login', {
      loginId,
      password,
    })
    setAccessToken(response.data.data.accessToken)
    await fetchMe()
  }

  async function signup(input: SignupInput) {
    await api.post('/auth/signup', { ...input, email: input.email || null })
  }

  async function logout() {
    await logoutRequest()
    me.value = null
  }

  // refresh 가 실패해 세션이 끝났을 때(인터셉터에서 호출). 서버 호출 없이 화면 상태만 비운다.
  function clearSession() {
    setAccessToken(null)
    me.value = null
  }

  /**
   * 앱 시작 시 한 번. Access Token 은 메모리에만 있어 새로고침하면 사라지므로
   * refresh 쿠키로 새 토큰을 받아 세션을 복구한다. 쿠키가 없거나 만료면 비로그인 상태로 시작한다.
   */
  async function bootstrap() {
    if (bootstrapped.value) return
    try {
      if (await refreshAccessToken()) {
        await fetchMe()
      }
    } catch {
      clearSession()
    } finally {
      bootstrapped.value = true
    }
  }

  return { me, isLoggedIn, isAdmin, bootstrapped, fetchMe, login, signup, logout, clearSession, bootstrap }
})
