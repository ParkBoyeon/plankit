import { defineStore } from 'pinia'
import { ref } from 'vue'
import api, { type ApiResponse, type PageResponse, MAX_PAGE_SIZE } from '@/lib/api.ts'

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
  ownerId?: number // 서버가 Access Token 기준으로 채운다. 생성 요청에는 보내지 않아도 된다
}

/**
 * Store 영역
 */
export const useProjectStore = defineStore('project', () => {
  // state — 프로젝트 목록 데이터
  const projects = ref<Project[]>([])

  // action — 조회
  async function fetchProjects() {
    const response = await api.get<ApiResponse<PageResponse<Project>>>('/projects', {
      params: { size: MAX_PAGE_SIZE },
    })
    projects.value = response.data.data.content
  }

  // action — 추가
  async function addProject(project: Project) {
    await api.post('/projects', project)
    await fetchProjects()
  }

  // action — 삭제
  async function deleteProject(id: number) {
    await api.delete(`/projects/${id}`)
    await fetchProjects()
  }

  // action - 수정
  async function updateProject(updated: Project) {
    await api.put(`/projects/${updated.id}`, updated)
    await fetchProjects()
  }

  return { projects, fetchProjects, addProject, updateProject, deleteProject }
})
