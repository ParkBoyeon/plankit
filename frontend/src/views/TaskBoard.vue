<template>
  <div class="p-6">
    <!-- 상단 헤더 -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-semibold text-gray-800">Kanban Board</h1>
      <button
        @click="openNewForm"
        :disabled="projectStore.projects.length === 0"
        :title="projectStore.projects.length === 0 ? '먼저 프로젝트를 만들어 주세요' : ''"
        class="bg-blue-600 hover:bg-blue-700 disabled:opacity-50 disabled:cursor-not-allowed text-white px-4 py-2 rounded-md text-sm font-medium transition-colors cursor-pointer"
      >
        + Task 추가
      </button>
    </div>

    <p
      v-if="error"
      class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
    >
      {{ error }}
    </p>
    <p v-if="store.totalElements > store.tasks.length" class="mb-4 text-xs text-gray-400">
      전체 {{ store.totalElements }}개 중 최근 {{ store.tasks.length }}개만 표시합니다. 전체는 Task
      검색에서 볼 수 있습니다.
    </p>

    <!-- 추가/수정 모달 -->
    <div
      v-if="showForm"
      class="fixed inset-0 bg-black/40 flex items-start justify-center pt-24 z-50"
      @click.self="closeForm"
    >
      <div class="bg-white border border-gray-200 rounded-xl p-10 w-[36rem] shadow-lg">
        <h2 class="font-semibold text-xl mb-6 text-gray-800">
          {{ editingId ? 'Task 수정' : '새 Task' }}
        </h2>
        <p
          v-if="formError"
          class="mb-4 text-sm text-red-600 bg-red-50 border border-red-200 rounded-md px-3 py-2 whitespace-pre-line"
        >
          {{ formError }}
        </p>
        <div class="flex flex-col gap-4">
          <label class="text-xs text-gray-500 -mb-3">프로젝트</label>
          <select
            v-model="form.projectId"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option v-for="project in projectStore.projects" :key="project.id" :value="project.id">
              {{ project.name }}
            </option>
          </select>
          <input
            v-model="form.title"
            placeholder="제목"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="form.description"
            placeholder="설명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <select
            v-model="form.priority"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
          </select>
          <input
            v-model="form.dueDate"
            type="date"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <!-- 담당자는 선택한 프로젝트의 참여자(소유자 / 멤버) 중에서만. 서버도 아니면 400 -->
          <label class="text-xs text-gray-500 -mb-3">담당자</label>
          <select
            v-model="form.assigneeId"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option :value="null">담당자 없음</option>
            <option v-for="p in formParticipants" :key="p.userId" :value="p.userId">
              {{ p.name }} ({{ p.loginId }}){{ p.role === 'OWNER' ? ' · 소유자' : '' }}
            </option>
          </select>

          <div class="flex gap-3 justify-between mt-4">
            <button
              @click="closeForm"
              class="border border-gray-200 text-gray-600 px-5 py-2.5 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
            >
              취소
            </button>
            <button
              @click="saveTask"
              class="bg-blue-600 hover:bg-blue-700 text-white px-5 py-2.5 rounded-md text-sm font-medium transition-colors cursor-pointer"
            >
              저장
            </button>
          </div>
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
            'bg-gray-100 text-gray-600': col === 'TODO',
            'bg-blue-100 text-blue-600': col === 'DOING',
            'bg-green-100 text-green-600': col === 'DONE',
          }"
        >
          {{ col }}
        </div>

        <!-- 카드 목록 -->
        <div class="flex flex-col gap-3">
          <div
            v-for="task in store.tasks.filter((t) => t.status === col)"
            :key="task.id"
            class="bg-white border border-gray-200 rounded-xl p-3"
          >
            <p class="font-medium text-sm text-gray-800">{{ task.title }}</p>
            <p class="text-xs text-gray-400 mt-1">
              {{ projectName(task.projectId) }}<template v-if="task.dueDate">
                · {{ task.dueDate }}</template
              >
            </p>
            <p class="text-xs text-gray-500 mt-1">
              담당: {{ projectStore.userLabel(task.assigneeId) ?? '없음' }}
            </p>

            <span
              class="text-xs px-2 py-1 rounded-full mt-2 inline-block font-medium"
              :class="{
                'bg-red-100 text-red-500': task.priority === 'HIGH',
                'bg-yellow-100 text-yellow-600': task.priority === 'MEDIUM',
                'bg-gray-100 text-gray-500': task.priority === 'LOW',
              }"
            >
              {{ task.priority }}
            </span>

            <!-- 상태 변경 버튼 -->
            <div class="flex gap-1 mt-2 pt-2 border-t border-gray-100">
              <button
                v-if="col == 'TODO'"
                @click="changeStatus(task.id, 'DOING')"
                class="text-xs text-blue-500 hover:text-blue-700 font-medium ml-auto cursor-pointer"
              >
                DOING →
              </button>
              <button
                v-if="col == 'DOING'"
                @click="changeStatus(task.id, 'TODO')"
                class="text-xs text-gray-400 hover:text-gray-600 font-medium cursor-pointer"
              >
                ← TODO
              </button>
              <button
                v-if="col == 'DOING'"
                @click="changeStatus(task.id, 'DONE')"
                class="text-xs text-blue-500 hover:text-blue-700 font-medium ml-auto cursor-pointer"
              >
                DONE →
              </button>
              <button
                v-if="col == 'DONE'"
                @click="changeStatus(task.id, 'DOING')"
                class="text-xs text-gray-400 hover:text-gray-600 font-medium cursor-pointer"
              >
                ← DOING
              </button>
            </div>

            <!-- 수정/삭제 버튼 -->
            <div class="flex gap-2 mt-2 pt-2 border-t border-gray-100">
              <button
                @click="startEdit(task)"
                class="text-xs text-blue-500 hover:text-blue-700 cursor-pointer font-medium"
              >
                수정
              </button>
              <button
                @click="deleteTask(task)"
                class="text-xs text-red-400 hover:text-red-600 cursor-pointer font-medium"
              >
                삭제
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useTaskStore } from '@/stores/task'
import type { Task, TaskInput } from '@/stores/task'
import { useProjectStore } from '@/stores/project'
import { errorMessage } from '@/lib/api'

const store = useTaskStore()
const projectStore = useProjectStore()

const columns = ['TODO', 'DOING', 'DONE'] as const
const error = ref('')

// 프로젝트 이름 / 담당자 이름을 보여주려면 프로젝트와 참여자도 함께 불러와야 한다
onMounted(async () => {
  try {
    await Promise.all([store.fetchTasks(), projectStore.fetchProjects()])
    await projectStore.fetchAllParticipants()
  } catch (e) {
    error.value = errorMessage(e)
  }
})

function projectName(projectId: number) {
  return projectStore.projects.find((p) => p.id === projectId)?.name ?? '알 수 없음'
}

async function run(action: () => Promise<unknown>) {
  error.value = ''
  try {
    await action()
  } catch (e) {
    error.value = errorMessage(e)
  }
}

function changeStatus(id: number, status: Task['status']) {
  run(() => store.changeStatus(id, status))
}

function deleteTask(task: Task) {
  if (!confirm(`'${task.title}' Task 를 삭제할까요?`)) return
  run(() => store.deleteTask(task.id))
}

// ---------- 추가 / 수정 ----------

const showForm = ref(false) // 모달 보이기/숨기기
const editingId = ref<number | null>(null) // 수정 중인 Task id
const formError = ref('')

function emptyTask(): TaskInput {
  return {
    projectId: projectStore.projects[0]?.id ?? 0,
    title: '',
    description: '',
    status: 'TODO',
    priority: 'LOW',
    dueDate: '',
    assigneeId: null,
  }
}

const form = reactive<TaskInput>(emptyTask())

const formParticipants = computed(() => projectStore.participantsByProject[form.projectId] ?? [])

// 프로젝트를 바꾸면 그 프로젝트의 참여자를 불러오고, 새 프로젝트의 참여자가 아닌 담당자는 비운다
watch(
  () => form.projectId,
  async (projectId) => {
    if (!projectId) return
    try {
      const list =
        projectStore.participantsByProject[projectId] ??
        (await projectStore.fetchParticipants(projectId))
      if (form.assigneeId != null && !list.some((p) => p.userId === form.assigneeId)) {
        form.assigneeId = null
      }
    } catch (e) {
      formError.value = errorMessage(e)
    }
  },
)

function openNewForm() {
  editingId.value = null
  Object.assign(form, emptyTask()) // 이전 입력값 초기화
  formError.value = ''
  showForm.value = true
}

function startEdit(task: Task) {
  editingId.value = task.id
  Object.assign(form, {
    projectId: task.projectId,
    title: task.title,
    description: task.description ?? '',
    status: task.status,
    priority: task.priority,
    dueDate: task.dueDate ?? '',
    assigneeId: task.assigneeId ?? null,
  })
  formError.value = ''
  showForm.value = true
}

function closeForm() {
  editingId.value = null
  showForm.value = false
}

async function saveTask() {
  formError.value = ''
  try {
    if (editingId.value) {
      await store.updateTask(editingId.value, form)
    } else {
      await store.addTask(form)
    }
    closeForm()
  } catch (e) {
    formError.value = errorMessage(e)
  }
}
</script>
