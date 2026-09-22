<template>
  <div class="p-6">
    <h1 class="text-2xl font-semibold text-gray-800 mb-6">Task 검색</h1>

    <!-- 검색 조건 -->
    <form
      class="bg-white border border-gray-200 rounded-xl p-5 mb-4 grid grid-cols-2 gap-3"
      @submit.prevent="search(0)"
    >
      <input
        v-model="filters.keyword"
        placeholder="제목 / 설명 검색"
        class="col-span-2 border border-gray-200 rounded-md px-3 py-2 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
      />

      <label class="flex flex-col gap-1 text-xs text-gray-500">
        상태
        <select v-model="filters.status" :class="inputClass">
          <option value="">전체</option>
          <option value="TODO">TODO</option>
          <option value="DOING">DOING</option>
          <option value="DONE">DONE</option>
        </select>
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        우선순위
        <select v-model="filters.priority" :class="inputClass">
          <option value="">전체</option>
          <option value="LOW">LOW</option>
          <option value="MEDIUM">MEDIUM</option>
          <option value="HIGH">HIGH</option>
        </select>
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        프로젝트
        <select v-model="filters.projectId" :class="inputClass">
          <option value="">전체</option>
          <option v-for="p in projectStore.projects" :key="p.id" :value="p.id">{{ p.name }}</option>
        </select>
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        담당자
        <select v-model="filters.assigneeId" :class="inputClass">
          <option value="">전체</option>
          <option v-for="u in assigneeOptions" :key="u.userId" :value="u.userId">
            {{ u.name }} ({{ u.loginId }})
          </option>
        </select>
      </label>

      <label class="flex flex-col gap-1 text-xs text-gray-500">
        마감일 from
        <input v-model="filters.dueFrom" type="date" :class="inputClass" />
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        마감일 to
        <input v-model="filters.dueTo" type="date" :class="inputClass" />
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        생성일 from
        <input v-model="filters.createdFrom" type="date" :class="inputClass" />
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        생성일 to
        <input v-model="filters.createdTo" type="date" :class="inputClass" />
      </label>

      <label class="flex flex-col gap-1 text-xs text-gray-500">
        정렬
        <select v-model="filters.sort" :class="inputClass">
          <option value="CREATED_AT">생성일</option>
          <option value="UPDATED_AT">수정일</option>
          <option value="PRIORITY">우선순위</option>
          <option value="DUE_DATE">마감일</option>
        </select>
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        방향
        <select v-model="filters.direction" :class="inputClass">
          <option value="DESC">내림차순</option>
          <option value="ASC">오름차순</option>
        </select>
      </label>
      <label class="flex flex-col gap-1 text-xs text-gray-500">
        페이지 크기
        <select v-model.number="filters.size" :class="inputClass">
          <option :value="10">10</option>
          <option :value="20">20</option>
          <option :value="50">50</option>
          <option :value="100">100</option>
        </select>
      </label>
      <div class="col-span-2 flex items-end gap-2 whitespace-nowrap">
        <button
          type="button"
          @click="reset"
          class="flex-1 border border-gray-200 text-gray-600 px-3 py-2 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
        >
          초기화
        </button>
        <button
          type="submit"
          class="flex-1 bg-blue-600 hover:bg-blue-700 text-white px-3 py-2 rounded-md text-sm font-medium transition-colors cursor-pointer"
        >
          검색
        </button>
      </div>
    </form>

    <p
      v-if="error"
      class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
    >
      {{ error }}
    </p>

    <!-- 결과 -->
    <div class="bg-white border border-gray-200 rounded-xl overflow-hidden">
      <div class="overflow-x-auto">
        <table class="w-full text-sm">
          <thead class="bg-gray-50 text-gray-500 text-left whitespace-nowrap">
            <tr>
              <th class="px-4 py-3 font-medium">제목</th>
              <th class="px-4 py-3 font-medium">프로젝트</th>
              <th class="px-4 py-3 font-medium">상태</th>
              <th class="px-4 py-3 font-medium">우선순위</th>
              <th class="px-4 py-3 font-medium">담당</th>
              <th class="px-4 py-3 font-medium">마감일</th>
              <th class="px-4 py-3 font-medium">생성 / 수정</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="result && result.content.length === 0">
              <td colspan="7" class="px-4 py-8 text-center text-gray-400">결과가 없습니다.</td>
            </tr>
            <tr
              v-for="task in result?.content ?? []"
              :key="task.id"
              class="border-t border-gray-100"
            >
              <td class="px-4 py-3">
                <p class="text-gray-800">{{ task.title }}</p>
                <p class="text-xs text-gray-400 truncate max-w-64">{{ task.description }}</p>
              </td>
              <td class="px-4 py-3 text-gray-500">{{ projectName(task.projectId) }}</td>
              <td class="px-4 py-3 text-gray-500">{{ task.status }}</td>
              <td class="px-4 py-3">
                <span
                  class="text-xs px-2 py-0.5 rounded-full font-medium"
                  :class="{
                    'bg-red-100 text-red-500': task.priority === 'HIGH',
                    'bg-yellow-100 text-yellow-600': task.priority === 'MEDIUM',
                    'bg-gray-100 text-gray-500': task.priority === 'LOW',
                  }"
                  >{{ task.priority }}</span
                >
              </td>
              <td class="px-4 py-3 text-gray-500">
                {{ projectStore.userLabel(task.assigneeId) ?? '-' }}
              </td>
              <td class="px-4 py-3 text-gray-500">{{ task.dueDate ?? '-' }}</td>
              <td class="px-4 py-3 text-xs text-gray-400">
                {{ task.createdAt?.slice(0, 16).replace('T', ' ') }}<br />
                {{ task.updatedAt?.slice(0, 16).replace('T', ' ') }}
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 페이지 -->
      <div
        v-if="result"
        class="flex items-center justify-between px-4 py-3 border-t border-gray-100 text-sm"
      >
        <span class="text-gray-500">
          전체 {{ result.totalElements }}건 · {{ result.totalPages === 0 ? 0 : result.page + 1 }} /
          {{ result.totalPages }} 페이지
        </span>
        <div class="flex gap-2">
          <button
            :disabled="result.page === 0"
            @click="search(result.page - 1)"
            class="border border-gray-200 text-gray-600 px-3 py-1.5 rounded-md hover:bg-gray-50 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
          >
            ← 이전
          </button>
          <button
            :disabled="!result.hasNext"
            @click="search(result.page + 1)"
            class="border border-gray-200 text-gray-600 px-3 py-1.5 rounded-md hover:bg-gray-50 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
          >
            다음 →
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useTaskStore, type Task, type TaskSearchParams } from '@/stores/task'
import { useProjectStore, type Participant } from '@/stores/project'
import { errorMessage, type PageResponse } from '@/lib/api'

const taskStore = useTaskStore()
const projectStore = useProjectStore()

const inputClass =
  'border border-gray-200 rounded-md px-3 py-2 text-sm bg-gray-50 text-gray-800 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500'

function defaultFilters(): TaskSearchParams {
  return {
    keyword: '',
    status: '',
    priority: '',
    projectId: '',
    assigneeId: '',
    dueFrom: '',
    dueTo: '',
    createdFrom: '',
    createdTo: '',
    sort: 'CREATED_AT',
    direction: 'DESC',
    size: 20,
  }
}

const filters = reactive<TaskSearchParams>(defaultFilters())
const result = ref<PageResponse<Task> | null>(null)
const error = ref('')

// 담당자 후보 — 선택한 프로젝트의 참여자, 프로젝트를 고르지 않았으면 모든 참여 프로젝트의 참여자
const assigneeOptions = computed<Participant[]>(() => {
  const lists = filters.projectId
    ? [projectStore.participantsByProject[filters.projectId] ?? []]
    : Object.values(projectStore.participantsByProject)
  const byId = new Map<number, Participant>()
  lists.flat().forEach((p) => byId.set(p.userId, p))
  return [...byId.values()]
})

function projectName(projectId: number) {
  return projectStore.projects.find((p) => p.id === projectId)?.name ?? `#${projectId}`
}

async function search(page: number) {
  error.value = ''
  try {
    result.value = await taskStore.searchTasks({ ...filters, page })
  } catch (e) {
    error.value = errorMessage(e)
  }
}

function reset() {
  Object.assign(filters, defaultFilters())
  search(0)
}

onMounted(async () => {
  try {
    await projectStore.fetchProjects()
    await projectStore.fetchAllParticipants()
  } catch (e) {
    error.value = errorMessage(e)
  }
  await search(0)
})
</script>
