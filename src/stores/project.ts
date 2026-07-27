import { defineStore } from 'pinia'
import { ref } from 'vue'

/**
 * 인터페이스 영역
 */
export interface Project {
  id: number
  name: string
  description: string
  status: 'READY' | 'ACTIVE' | 'DONE' // 세 값 중 하나만 써야한다
  startDate: string
  endDate: string
  createdAt: string
}

/**
 * Store 영역
 */
export const useProjectStore = defineStore('project', () => {
  // state — 프로젝트 목록 데이터
  // const projects = ref<Project[]>([])
  const projects = ref<Project[]>([
    {
      id: 1,
      name: 'Vue Messenger',
      description: '실시간 채팅 앱',
      status: 'ACTIVE',
      startDate: '2026-07-01',
      endDate: '2026-08-01',
      createdAt: '2026-07-01',
    },
    {
      id: 2,
      name: 'Dev Blog',
      description: '개발 블로그',
      status: 'DONE',
      startDate: '2026-05-01',
      endDate: '2026-06-15',
      createdAt: '2026-05-01',
    },
  ])
  // action — 추가
  function addProject(project: Project) {
    projects.value.push(project)
  }

  // action — 삭제
  function deleteProject(id: number) {
    projects.value = projects.value.filter((p) => p.id !== id)
  }

  // action - 수정
  function updateProject(updated: Project) {
    const index = projects.value.findIndex(p => p.id === updated.id)
    if (index !== -1) {
      projects.value[index] = updated
    }
  }

  return { projects, addProject, updateProject, deleteProject }
})
