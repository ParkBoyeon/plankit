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
  ownerId?: number // 서버가 Access Token 기준으로 채운다. 생성 요청에는 보내지 않는다
}

// 생성 / 수정 요청 body (backend ProjectRequest)
export type ProjectInput = Pick<Project, 'name' | 'description' | 'status' | 'startDate' | 'endDate'>

// 참여자 = 소유자(OWNER) + 멤버(MEMBER). 담당자로 지정할 수 있는 사람의 목록이기도 하다
export interface Participant {
  userId: number
  loginId: string
  name: string
  role: 'OWNER' | 'MEMBER'
  joinedAt: string
}

// 빈 문자열은 날짜로 변환할 수 없어 400 이 된다 — 비워둔 날짜는 null 로 보낸다
function toRequest(p: ProjectInput) {
  return {
    name: p.name,
    description: p.description,
    status: p.status,
    startDate: p.startDate || null,
    endDate: p.endDate || null,
  }
}

/**
 * Store 영역
 */
export const useProjectStore = defineStore('project', () => {
  // state — 프로젝트 목록 데이터 (첫 페이지, 최대 MAX_PAGE_SIZE 개)
  const projects = ref<Project[]>([])
  const totalElements = ref(0)
  // 프로젝트별 참여자 캐시 — 담당자 선택 / 이름 표시에 쓴다
  const participantsByProject = ref<Record<number, Participant[]>>({})

  // action — 조회
  async function fetchProjects() {
    const response = await api.get<ApiResponse<PageResponse<Project>>>('/projects', {
      params: { size: MAX_PAGE_SIZE },
    })
    projects.value = response.data.data.content
    totalElements.value = response.data.data.totalElements
  }

  // action — 추가
  async function addProject(project: ProjectInput) {
    await api.post('/projects', toRequest(project))
    await fetchProjects()
  }

  // action — 삭제
  async function deleteProject(id: number) {
    await api.delete(`/projects/${id}`)
    await fetchProjects()
  }

  // action - 수정
  async function updateProject(id: number, updated: ProjectInput) {
    await api.put(`/projects/${id}`, toRequest(updated))
    await fetchProjects()
  }

  // action — 참여자
  async function fetchParticipants(projectId: number) {
    const response = await api.get<ApiResponse<Participant[]>>(`/projects/${projectId}/members`)
    participantsByProject.value[projectId] = response.data.data
    return response.data.data
  }

  async function fetchAllParticipants() {
    await Promise.all(projects.value.map((p) => fetchParticipants(p.id)))
  }

  async function addMember(projectId: number, loginId: string) {
    await api.post(`/projects/${projectId}/members`, { loginId })
    await fetchParticipants(projectId)
  }

  async function removeMember(projectId: number, userId: number) {
    await api.delete(`/projects/${projectId}/members/${userId}`)
    await fetchParticipants(projectId)
  }

  // userId → 표시 이름. 참여자 캐시에서 찾는다
  function userLabel(userId: number | null | undefined) {
    if (userId == null) return null
    for (const list of Object.values(participantsByProject.value)) {
      const found = list.find((p) => p.userId === userId)
      if (found) return `${found.name} (${found.loginId})`
    }
    return `#${userId}`
  }

  // 로그아웃 시 다른 사용자의 데이터가 남지 않게 비운다
  function clear() {
    projects.value = []
    totalElements.value = 0
    participantsByProject.value = {}
  }

  return {
    projects,
    totalElements,
    participantsByProject,
    fetchProjects,
    addProject,
    updateProject,
    deleteProject,
    fetchParticipants,
    fetchAllParticipants,
    addMember,
    removeMember,
    userLabel,
    clear,
  }
})
