import { defineStore } from 'pinia'
import { ref } from 'vue'
import api, { type ApiResponse } from '@/lib/api.ts'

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
  createdAt: string
}

/**
 * Store 영역
 */
export const useTaskStore = defineStore('task', () => {
  // state
  const tasks = ref<Task[]>([])

  // action — 조회
  async function fetchTasks() {
    const response = await api.get<ApiResponse<Task[]>>('/tasks')
    tasks.value = response.data.data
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

  async function changeStatus(id: number, status: Task['status']) {
    const task = tasks.value.find((t) => t.id === id)
    if (!task) return
    await updateTask({ ...task, status })
  }

  return { tasks, fetchTasks, addTask, updateTask, deleteTask, changeStatus }
})
