<template>
  <div class="p-6">
    <!-- 상단 헤더 -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-semibold text-gray-800">Kanban Board</h1>
      <button
        @click="openNewForm"
        class="bg-blue-600 hover:bg-blue-700 text-white px-4 py-2 rounded-md text-sm font-medium transition-colors cursor-pointer"
      >
        + Task 추가
      </button>
    </div>

    <!-- 추가/수정 모달 -->
    <div
      v-if="showForm"
      class="fixed inset-0 bg-black/40 flex items-start justify-center pt-24 z-50"
      @click.self="closeForm"
    >
      <div class="bg-white border border-gray-200 rounded-xl p-10 w-[36rem] shadow-lg">
        <h2 class="font-semibold text-xl mb-6 text-gray-800">
          {{ editingTask ? 'Task 수정' : '새 Task' }}
        </h2>
        <div class="flex flex-col gap-4">
          <select
            v-model="formData.projectId"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option v-for="project in projectStore.projects" :key="project.id" :value="project.id">
              {{ project.name }}
            </option>
          </select>
          <input
            v-model="formData.title"
            placeholder="제목"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="formData.description"
            placeholder="설명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <select
            v-model="formData.priority"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option value="LOW">LOW</option>
            <option value="MEDIUM">MEDIUM</option>
            <option value="HIGH">HIGH</option>
          </select>
          <input
            v-model="formData.dueDate"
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
              {{ projectName(task.projectId) }} · {{ task.dueDate }}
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
                @click="store.changeStatus(task.id, 'DOING')"
                class="text-xs text-blue-500 hover:text-blue-700 font-medium ml-auto cursor-pointer"
              >
                DOING →
              </button>
              <button
                v-if="col == 'DOING'"
                @click="store.changeStatus(task.id, 'TODO')"
                class="text-xs text-gray-400 hover:text-gray-600 font-medium cursor-pointer"
              >
                ← TODO
              </button>
              <button
                v-if="col == 'DOING'"
                @click="store.changeStatus(task.id, 'DONE')"
                class="text-xs text-blue-500 hover:text-blue-700 font-medium ml-auto cursor-pointer"
              >
                DONE →
              </button>
              <button
                v-if="col == 'DONE'"
                @click="store.changeStatus(task.id, 'DOING')"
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
                @click="store.deleteTask(task.id)"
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
import { ref, computed } from 'vue'
import { useTaskStore } from '@/stores/task'
import type { Task } from '@/stores/task'
import { useProjectStore } from '@/stores/project'
import { onMounted } from 'vue'

onMounted(() => store.fetchTasks())

const store = useTaskStore()
const projectStore = useProjectStore()

const columns = ['TODO', 'DOING', 'DONE'] as const

const showForm = ref(false) // 모달 보이기/숨기기

function projectName(projectId: number) {
  return projectStore.projects.find((p) => p.id === projectId)?.name ?? '알 수 없음'
}

function emptyTask() {
  return {
    projectId: projectStore.projects[0]?.id ?? 0,
    title: '',
    description: '',
    priority: 'LOW' as Task['priority'],
    dueDate: '',
  }
}

const newTask = ref(emptyTask())
const editingTask = ref<Task | null>(null) // 수정 중인 Task

const formData = computed(() => editingTask.value ?? newTask.value)

function openNewForm() {
  editingTask.value = null
  newTask.value = emptyTask() // 이전 입력값 초기화
  showForm.value = true
}

function startEdit(task: Task) {
  editingTask.value = { ...task } // 기존 데이터 복사해서 폼에 넣기
  showForm.value = true
}

function closeForm() {
  editingTask.value = null
  showForm.value = false
}

function saveTask() {
  if (editingTask.value) {
    store.updateTask(editingTask.value)
    editingTask.value = null
  } else {
    store.addTask({
      id: Date.now(),
      projectId: newTask.value.projectId,
      title: newTask.value.title,
      description: newTask.value.description,
      status: 'TODO',
      priority: newTask.value.priority,
      dueDate: newTask.value.dueDate,
      createdAt: new Date().toISOString(),
    })
    newTask.value = emptyTask() // 저장 후 입력값 초기화
  }
  showForm.value = false // 모달 닫기
}
</script>

<style scoped></style>
