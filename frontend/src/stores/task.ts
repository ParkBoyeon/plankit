import { defineStore } from 'pinia'
import { ref } from 'vue'
import api, { type ApiResponse, type PageResponse, MAX_PAGE_SIZE } from '@/lib/api.ts'

/**
 * 인터페이스 영역
 */
export interface Task {
  id: number
  projectId: number
  title: string
  description: string
  status: 'TODO' | 'DOING' | 'DONE'
  priority: 'LOW' | 'MEDIUM' | 'HIGH'
  dueDate: string
  assigneeId?: number | null // 프로젝트 참여자(소유자 / 멤버)만 지정 가능
  createdAt: string
  updatedAt?: string
}

/**
 * Store 영역
 */
export const useTaskStore = defineStore('task', () => {
  // state
  const tasks = ref<Task[]>([])

  // action — 조회
  async function fetchTasks() {
    const response = await api.get<ApiResponse<PageResponse<Task>>>('/tasks', {
      params: { size: MAX_PAGE_SIZE },
    })
    tasks.value = response.data.data.content
  }

  // actions
  async function addTask(task: Task) {
    await api.post('/tasks', task)
    await fetchTasks()
  }

  async function updateTask(updated: Task) {
    await api.put(`/tasks/${updated.id}`, updated)
    await fetchTasks()
  }

  async function deleteTask(id: number) {
    await api.delete(`/tasks/${id}`)
    await fetchTasks()
  }

  // 상태만 바꾸는 전용 API. 전체 PUT 을 보내면 화면이 모르는 필드를 덮어쓸 수 있다.
  async function changeStatus(id: number, status: Task['status']) {
    await api.patch(`/tasks/${id}/status`, { status })
    await fetchTasks()
  }

  return { tasks, fetchTasks, addTask, updateTask, deleteTask, changeStatus }
})
