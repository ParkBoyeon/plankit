<template>
  <div class="p-6">
    <!-- 상단 헤더 -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-semibold">Projects</h1>
      <button
        @click="showForm = true"
        class="bg-indigo-500 text-white px-4 py-2 rounded-lg text-sm"
      >
        + 새 프로젝트
      </button>
    </div>

    <!-- 추가 폼 -->
    <div v-show="showForm" class="bg-white border rounded-xl p-4 mb-6">
      <h2 class="font-semibold mb-4">새 프로젝트</h2>
      <div class="flex flex-col gap-3">
        <input
          v-model="formData.name"
          placeholder="프로젝트명"
          class="border rounded px-3 py-2 text-sm"
        />
        <input
          v-model="formData.description"
          placeholder="설명"
          class="border rounded px-3 py-2 text-sm"
        />
        <input v-model="formData.startDate" type="date" class="border rounded px-3 py-2 text-sm" />
        <input v-model="formData.endDate" type="date" class="border rounded px-3 py-2 text-sm" />

        <div class="flex gap-2 justify-between">
          <button @click="showForm = false" class="border px-4 py-2 rounded text-sm">취소</button>
          <button
            @click="saveProject"
            class="bg-indigo-500 text-white px-4 py-2 rounded text-sm"
          >
            저장
          </button>
        </div>
      </div>
    </div>

    <!--  프로젝트 카드 목록  -->
    <div class="grid grid-cols-2 gap-4">
      <div
        v-for="project in store.projects"
        :key="project.id"
        class="bg-white rounded-xl border p-4"
      >
        <span
          v-if="project.status === 'ACTIVE'"
          class="text-xs px-2 py-1 rounded-full bg-blue-100 text-blue-600"
        >
          진행중
        </span>
        <span
          v-else-if="project.status === 'DONE'"
          class="text-xs px-2 py-1 rounded-full bg-green-100 text-green-600"
        >
          완료
        </span>
        <span v-else class="text-xs px-2 py-1 rounded-full bg-gray-100 text-gray-600">
          준비중
        </span>
        <h2 class="font-semibold text-lg">{{ project.name }}</h2>
        <p class="text-gray-500 text-sm">{{ project.description }}</p>
        <div class="flex justify-between items-end mt-3">
          <p class="text-sm">{{ project.startDate }} - {{ project.endDate }}</p>
          <button
            @click="startEdit(project)"
            class="text-xs text-indigo-400 hover:text-indigo-600 cursor-pointer"
          >
            수정
          </button>
          <button
            @click="store.deleteProject(project.id)"
            class="text-xs text-red-400 hover:text-red-600 cursor-pointer"
          >
            삭제
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useProjectStore } from '@/stores/project'
import type { Project } from '@/stores/project'

const formData = computed(() => editingProject.value ?? newProject.value)

const store = useProjectStore()

const showForm = ref(false) // 폼 보이기/숨기기

const newProject = ref({
  name: '',
  description: '',
  startDate: '',
  endDate: '',
})

// func - 프로젝트 추가/수정
const editingProject = ref<Project | null>(null) // 수정 중인 프로젝트

function startEdit(project: Project) {
  editingProject.value = { ...project } // 기존 데이터 복사해서 폼에 넣기
  showForm.value = true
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
      status: 'READY',
      startDate: newProject.value.startDate,
      endDate: newProject.value.endDate,
      createdAt: new Date().toISOString(),
    })
  }
  showForm.value = false // 폼 닫기
}
</script>

<style scoped></style>
