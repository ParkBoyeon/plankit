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

    <!-- 추가/수정 모달 -->
    <div
      v-if="showForm"
      class="fixed inset-0 bg-black/40 flex items-start justify-center pt-24 z-50"
      @click.self="closeForm"
    >
      <div class="bg-white border border-gray-200 rounded-xl p-10 w-[36rem] shadow-lg">
        <h2 class="font-semibold text-xl mb-6 text-gray-800">
          {{ editingProject ? '프로젝트 수정' : '새 프로젝트' }}
        </h2>
        <div class="flex flex-col gap-4">
          <input
            v-model="formData.name"
            placeholder="프로젝트명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="formData.description"
            placeholder="설명"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <select
            v-model="formData.status"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          >
            <option value="READY">준비중</option>
            <option value="ACTIVE">진행중</option>
            <option value="DONE">완료</option>
          </select>
          <input
            v-model="formData.startDate"
            type="date"
            class="border border-gray-200 rounded-md px-4 py-3 text-sm bg-gray-50 outline-none focus:border-blue-500 focus:ring-1 focus:ring-blue-500"
          />
          <input
            v-model="formData.endDate"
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
            <h2 class="font-semibold text-lg text-gray-800">{{ project.name }}</h2>
            <p class="text-gray-500 text-sm">{{ project.description }}</p>
            <div class="flex justify-between items-end mt-3 pt-3 border-t border-gray-100">
              <p class="text-sm text-gray-500">{{ project.startDate }} - {{ project.endDate }}</p>
              <div class="flex gap-2">
                <button
                  @click="startEdit(project)"
                  class="text-xs text-blue-500 hover:text-blue-700 cursor-pointer font-medium"
                >
                  수정
                </button>
                <button
                  @click="store.deleteProject(project.id)"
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
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useProjectStore } from '@/stores/project'
import type { Project } from '@/stores/project'
import { onMounted } from 'vue'

onMounted(() => store.fetchProjects())

const formData = computed(() => editingProject.value ?? newProject.value)

const store = useProjectStore()

const columns = ['READY', 'ACTIVE', 'DONE'] as const

const showForm = ref(false) // 폼 보이기/숨기기

function emptyProject() {
  return {
    name: '',
    description: '',
    status: 'READY' as Project['status'],
    startDate: '',
    endDate: '',
  }
}

const newProject = ref(emptyProject())

// func - 프로젝트 추가/수정
const editingProject = ref<Project | null>(null) // 수정 중인 프로젝트

function openNewForm() {
  editingProject.value = null
  newProject.value = emptyProject() // 이전 입력값 초기화
  showForm.value = true
}

function startEdit(project: Project) {
  editingProject.value = { ...project } // 기존 데이터 복사해서 폼에 넣기
  showForm.value = true
}

function closeForm() {
  editingProject.value = null
  showForm.value = false
}

function saveProject() {
  if (editingProject.value) {
    store.updateProject(editingProject.value)
    editingProject.value = null
  } else {
    store.addProject({
      id: Date.now(),
      name: newProject.value.name,
      description: newProject.value.description,
      status: newProject.value.status,
      startDate: newProject.value.startDate,
      endDate: newProject.value.endDate,
      createdAt: new Date().toISOString(),
    })
    newProject.value = emptyProject() // 저장 후 입력값 초기화
  }
  showForm.value = false // 폼 닫기
}
</script>

<style scoped></style>
