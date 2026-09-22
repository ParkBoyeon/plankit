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

// 생성 / 수정 요청 body (backend TaskRequest)
export type TaskInput = Pick<
  Task,
  'projectId' | 'title' | 'description' | 'status' | 'priority' | 'dueDate' | 'assigneeId'
>

// GET /api/tasks 의 쿼리 파라미터 (backend TaskSearchCondition + PageQuery). 빈 값은 보내지 않는다
export interface TaskSearchParams {
  keyword?: string
  status?: Task['status'] | ''
  priority?: Task['priority'] | ''
  projectId?: number | ''
  assigneeId?: number | ''
  dueFrom?: string
  dueTo?: string
  createdFrom?: string
  createdTo?: string
  sort?: 'CREATED_AT' | 'UPDATED_AT' | 'PRIORITY' | 'DUE_DATE'
  direction?: 'ASC' | 'DESC'
  page?: number
  size?: number
}

// 비워둔 마감일은 null 로(빈 문자열은 400), 담당자 미지정도 null 로 보낸다(PUT 이라 해제를 뜻한다)
function toRequest(t: TaskInput) {
  return {
    projectId: t.projectId,
    title: t.title,
    description: t.description,
    status: t.status,
    priority: t.priority,
    dueDate: t.dueDate || null,
    assigneeId: t.assigneeId ?? null,
  }
}

function compact(params: TaskSearchParams) {
  return Object.fromEntries(
    Object.entries(params).filter(([, v]) => v !== '' && v !== null && v !== undefined),
  )
}

/**
 * Store 영역
 */
export const useTaskStore = defineStore('task', () => {
  // state — 보드 / 대시보드 / 캘린더가 공유하는 목록 (첫 페이지, 최대 MAX_PAGE_SIZE 개)
  const tasks = ref<Task[]>([])
  const totalElements = ref(0)

  // action — 조회
  async function fetchTasks() {
    const response = await api.get<ApiResponse<PageResponse<Task>>>('/tasks', {
      params: { size: MAX_PAGE_SIZE },
    })
    tasks.value = response.data.data.content
    totalElements.value = response.data.data.totalElements
  }

  // action — 검색 화면. 공유 목록(tasks)을 건드리지 않고 결과만 돌려준다
  async function searchTasks(params: TaskSearchParams) {
    const response = await api.get<ApiResponse<PageResponse<Task>>>('/tasks', {
      params: compact(params),
    })
    return response.data.data
  }

  // actions
  async function addTask(task: TaskInput) {
    await api.post('/tasks', toRequest(task))
    await fetchTasks()
  }

  async function updateTask(id: number, updated: TaskInput) {
    await api.put(`/tasks/${id}`, toRequest(updated))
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

  function clear() {
    tasks.value = []
    totalElements.value = 0
  }

  return {
    tasks,
    totalElements,
    fetchTasks,
    searchTasks,
    addTask,
    updateTask,
    deleteTask,
    changeStatus,
    clear,
  }
})
