import { defineStore } from 'pinia'
import { ref } from 'vue'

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
  const tasks = ref<Task[]>([
    {
      id: 1,
      projectId: 1,
      title: '로그인 화면 만들기',
      description: '',
      status: 'TODO',
      priority: 'HIGH',
      dueDate: '2026-07-30',
      createdAt: '2026-07-01',
    },
    {
      id: 2,
      projectId: 1,
      title: '채팅 UI 개발',
      description: '',
      status: 'DOING',
      priority: 'HIGH',
      dueDate: '2026-07-25',
      createdAt: '2026-07-01',
    },
    {
      id: 3,
      projectId: 1,
      title: '초기 설정',
      description: '',
      status: 'DONE',
      priority: 'LOW',
      dueDate: '2026-07-05',
      createdAt: '2026-07-01',
    },
  ])

  // actions
  function addTask(task: Task) {
    tasks.value.push(task)
  }

  function updateTask(updated: Task) {
    const index = tasks.value.findIndex((t) => t.id === updated.id)
    if (index !== -1) tasks.value[index] = updated
  }

  function deleteTask(id: number) {
    tasks.value = tasks.value.filter((t) => t.id !== id)
  }

  function changeStatus(id: number, status: Task['status']) {
    const task = tasks.value.find((t) => t.id === id)
    if (task) task.status = status
  }

  return { tasks, addTask, updateTask, deleteTask, changeStatus }
})
