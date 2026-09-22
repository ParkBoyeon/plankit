<template>
  <div class="p-6">
    <!-- 상단 헤더 -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-semibold text-gray-800">Projects</h1>
      <button
        @click="openNewForm"
        class="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-md text-sm font-medium transition-colors cursor-pointer"
      >
        + 새 프로젝트
      </button>
    </div>

    <p
      v-if="error"
      class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
    >
      {{ error }}
    </p>
    <p v-if="store.totalElements > store.projects.length" class="mb-4 text-xs text-gray-400">
      전체 {{ store.totalElements }}개 중 {{ store.projects.length }}개만 표시합니다.
    </p>

    <!-- 추가/수정 모달 -->
    <div
      v-if="showForm"
      class="fixed inset-0 bg-black/40 flex items-start justify-center pt-24 z-50"
      @click.self="closeForm"
    >
      <div class="bg-white border border-gray-200 rounded-xl p-10 w-[36rem] shadow-lg">
        <h2 class="font-semibold text-xl mb-6 text-gray-800">
          {{ editingId ? '프로젝트 수정' : '새 프로젝트' }}
        </h2>
        <p
          v-if="formError"
          class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
        >
          {{ formError }}
        </p>
        <div class="flex flex-col gap-4">
          <input
            v-model="form.name"
            placeholder="프로젝트명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="form.description"
            placeholder="설명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <select
            v-model="form.status"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option value="READY">준비중</option>
            <option value="ACTIVE">진행중</option>
            <option value="DONE">완료</option>
          </select>
          <input
            v-model="form.startDate"
            type="date"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="form.endDate"
            type="date"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />

          <div class="flex gap-3 justify-between mt-4">
            <button
              @click="closeForm"
              class="border border-gray-200 text-gray-600 px-5 py-2.5 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
            >
              취소
            </button>
            <button
              @click="saveProject"
              class="bg-blue-600 hover:bg-blue-700 text-white px-5 py-2.5 rounded-md text-sm font-medium transition-colors cursor-pointer"
            >
              저장
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- 멤버 모달 -->
    <div
      v-if="memberProject"
      class="fixed inset-0 bg-black/40 flex items-start justify-center pt-24 z-50"
      @click.self="closeMembers"
    >
      <div class="bg-white border border-gray-200 rounded-xl p-8 w-[32rem] shadow-lg">
        <h2 class="font-semibold text-xl mb-1 text-gray-800">참여자</h2>
        <p class="text-sm text-gray-400 mb-5">{{ memberProject.name }}</p>
        <p
          v-if="memberError"
          class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
        >
          {{ memberError }}
        </p>

        <ul class="flex flex-col divide-y divide-gray-100 border border-gray-100 rounded-lg mb-5">
          <li
            v-for="p in store.participantsByProject[memberProject.id] ?? []"
            :key="p.userId"
            class="flex items-center justify-between px-4 py-2.5"
          >
            <div>
              <span class="text-sm text-gray-800">{{ p.name }}</span>
              <span class="text-xs text-gray-400 ml-1">{{ p.loginId }}</span>
              <span
                class="ml-2 text-xs px-1.5 py-0.5 rounded font-medium"
                :class="
                  p.role === 'OWNER' ? 'bg-blue-100 text-blue-600' : 'bg-gray-100 text-gray-500'
                "
                >{{ p.role === 'OWNER' ? '소유자' : '멤버' }}</span
              >
            </div>
            <button
              v-if="canManage(memberProject) && p.role === 'MEMBER'"
              @click="removeMember(p.userId)"
              class="text-xs text-red-400 hover:text-red-600 cursor-pointer font-medium"
            >
              제거
            </button>
          </li>
        </ul>

        <form v-if="canManage(memberProject)" class="flex gap-2" @submit.prevent="addMember">
          <input
            v-model="newMemberLoginId"
            placeholder="추가할 사용자 아이디"
            class="flex-1 border border-gray-200 rounded-md px-3 py-2 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <button
            type="submit"
            class="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-md text-sm font-medium transition-colors cursor-pointer"
          >
            추가
          </button>
        </form>
        <p v-else class="text-xs text-gray-400">멤버 추가 / 제거는 소유자만 할 수 있습니다.</p>

        <div class="flex justify-end mt-6">
          <button
            @click="closeMembers"
            class="border border-gray-200 text-gray-600 px-5 py-2 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
          >
            닫기
          </button>
        </div>
      </div>
    </div>

    <!-- 3컬럼 그리드 -->
    <div class="grid grid-cols-3 gap-4">
      <div v-for="col in columns" :key="col">
        <!-- 컬럼 헤더 -->
        <div
          class="font-semibold text-sm px-3 py-2 rounded-lg mb-3"
          :class="{
            'bg-gray-100 text-gray-600': col === 'READY',
            'bg-blue-100 text-blue-600': col === 'ACTIVE',
            'bg-green-100 text-green-600': col === 'DONE',
          }"
        >
          {{ col }}
        </div>

        <!-- 카드 목록 -->
        <div class="flex flex-col gap-3">
          <div
            v-for="project in store.projects.filter((p) => p.status === col)"
            :key="project.id"
            class="bg-white border border-gray-200 rounded-xl p-4"
          >
            <div class="flex items-start justify-between gap-2">
              <h2 class="font-semibold text-lg text-gray-800">{{ project.name }}</h2>
              <span
                class="shrink-0 text-xs px-1.5 py-0.5 rounded font-medium"
                :class="
                  isOwner(project) ? 'bg-blue-100 text-blue-600' : 'bg-gray-100 text-gray-500'
                "
                >{{ isOwner(project) ? '소유' : '참여' }}</span
              >
            </div>
            <p class="text-gray-500 text-sm">{{ project.description }}</p>
            <div class="flex justify-between items-end mt-3 pt-3 border-t border-gray-100">
              <p class="text-sm text-gray-500">{{ project.startDate }} - {{ project.endDate }}</p>
              <div class="flex gap-2">
                <button
                  @click="openMembers(project)"
                  class="text-xs text-gray-500 hover:text-gray-800 cursor-pointer font-medium"
                >
                  멤버
                </button>
                <!-- 수정 / 삭제는 소유자와 ADMIN 만. 서버도 멤버에게 403 을 준다 -->
                <template v-if="canManage(project)">
                  <button
                    @click="startEdit(project)"
                    class="text-xs text-blue-500 hover:text-blue-700 cursor-pointer font-medium"
                  >
                    수정
                  </button>
                  <button
                    @click="deleteProject(project)"
                    class="text-xs text-red-400 hover:text-red-600 cursor-pointer font-medium"
                  >
                    삭제
                  </button>
                </template>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useProjectStore } from '@/stores/project'
import type { Project, ProjectInput } from '@/stores/project'
import { useAuthStore } from '@/stores/auth'
import { errorMessage } from '@/lib/api'

const store = useProjectStore()
const auth = useAuthStore()

const columns = ['READY', 'ACTIVE', 'DONE'] as const

const error = ref('')

onMounted(async () => {
  try {
    await store.fetchProjects()
  } catch (e) {
    error.value = errorMessage(e)
  }
})

function isOwner(project: Project) {
  return project.ownerId === auth.me?.id
}

// 화면에서 버튼을 숨기는 기준. 실제 권한 판단은 서버가 한다
function canManage(project: Project) {
  return auth.isAdmin || isOwner(project)
}

// ---------- 추가 / 수정 ----------

const showForm = ref(false) // 폼 보이기/숨기기
const editingId = ref<number | null>(null) // 수정 중인 프로젝트 id
const formError = ref('')

function emptyProject(): ProjectInput {
  return { name: '', description: '', status: 'READY', startDate: '', endDate: '' }
}

const form = reactive<ProjectInput>(emptyProject())

function openNewForm() {
  editingId.value = null
  Object.assign(form, emptyProject()) // 이전 입력값 초기화
  formError.value = ''
  showForm.value = true
}

function startEdit(project: Project) {
  editingId.value = project.id
  Object.assign(form, {
    name: project.name,
    description: project.description,
    status: project.status,
    startDate: project.startDate ?? '',
    endDate: project.endDate ?? '',
  })
  formError.value = ''
  showForm.value = true
}

function closeForm() {
  editingId.value = null
  showForm.value = false
}

async function saveProject() {
  formError.value = ''
  try {
    if (editingId.value) {
      await store.updateProject(editingId.value, form)
    } else {
      await store.addProject(form)
    }
    closeForm()
  } catch (e) {
    formError.value = errorMessage(e)
  }
}

async function deleteProject(project: Project) {
  if (!confirm(`'${project.name}' 프로젝트를 삭제할까요?`)) return
  error.value = ''
  try {
    await store.deleteProject(project.id)
  } catch (e) {
    error.value = errorMessage(e)
  }
}

// ---------- 멤버 ----------

const memberProject = ref<Project | null>(null)
const newMemberLoginId = ref('')
const memberError = ref('')

async function openMembers(project: Project) {
  memberProject.value = project
  newMemberLoginId.value = ''
  memberError.value = ''
  try {
    await store.fetchParticipants(project.id)
  } catch (e) {
    memberError.value = errorMessage(e)
  }
}

function closeMembers() {
  memberProject.value = null
}

async function addMember() {
  if (!memberProject.value || !newMemberLoginId.value.trim()) return
  memberError.value = ''
  try {
    await store.addMember(memberProject.value.id, newMemberLoginId.value.trim())
    newMemberLoginId.value = ''
  } catch (e) {
    memberError.value = errorMessage(e)
  }
}

async function removeMember(userId: number) {
  if (!memberProject.value) return
  if (!confirm('이 멤버를 제거할까요? 맡고 있던 Task 의 담당자가 해제됩니다.')) return
  memberError.value = ''
  try {
    await store.removeMember(memberProject.value.id, userId)
  } catch (e) {
    memberError.value = errorMessage(e)
  }
}
</script>
