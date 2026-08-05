<template>
  <div class="p-6">
    <h1 class="text-2xl font-semibold text-gray-800 mb-6">Dashboard</h1>

    <!-- 통계 카드 -->
    <div class="grid grid-cols-3 gap-4 mb-6">
      <div class="bg-white border border-gray-200 rounded-xl p-5">
        <p class="text-sm text-gray-500">전체 프로젝트</p>
        <p class="text-3xl font-semibold text-gray-800 mt-2">{{ totalProjects }}</p>
      </div>
      <div class="bg-white border border-gray-200 rounded-xl p-5">
        <p class="text-sm text-gray-500">전체 Task</p>
        <p class="text-3xl font-semibold text-gray-800 mt-2">{{ totalTasks }}</p>
      </div>
      <div class="bg-white border border-gray-200 rounded-xl p-5">
        <p class="text-sm text-gray-500">완료율</p>
        <p class="text-3xl font-semibold text-blue-600 mt-2">{{ completionRate }}%</p>
      </div>
    </div>

    <div class="grid grid-cols-2 gap-4">
      <!-- 진행중 Task 목록 -->
      <div class="bg-white border border-gray-200 rounded-xl p-5">
        <h2 class="font-semibold text-gray-800 mb-4">진행중 Task</h2>
        <div v-if="doingTasks.length === 0" class="text-sm text-gray-400">
          진행중인 Task가 없습니다.
        </div>
        <div v-else class="flex flex-col gap-3">
          <div
            v-for="task in doingTasks"
            :key="task.id"
            class="border border-gray-100 rounded-lg p-3"
          >
            <p class="font-medium text-sm text-gray-800">{{ task.title }}</p>
            <p class="text-xs text-gray-400 mt-1">{{ task.dueDate }}</p>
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
          </div>
        </div>
      </div>

      <!-- 마감 예정 Task 목록 -->
      <div class="bg-white border border-gray-200 rounded-xl p-5">
        <h2 class="font-semibold text-gray-800 mb-4">마감 예정 Task</h2>
        <div v-if="upcomingTasks.length === 0" class="text-sm text-gray-400">
          마감 예정인 Task가 없습니다.
        </div>
        <div v-else class="flex flex-col gap-3">
          <div
            v-for="task in upcomingTasks"
            :key="task.id"
            class="border border-gray-100 rounded-lg p-3"
          >
            <p class="font-medium text-sm text-gray-800">{{ task.title }}</p>
            <p class="text-xs text-gray-400 mt-1">{{ task.dueDate }}</p>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useProjectStore } from '@/stores/project'
import { useTaskStore } from '@/stores/task'

const projectStore = useProjectStore()
const taskStore = useTaskStore()

const totalProjects = computed(() => projectStore.projects.length)

const totalTasks = computed(() => taskStore.tasks.length)

const completionRate = computed(() => {
  if (totalTasks.value === 0) return 0
  const doneCount = taskStore.tasks.filter((t) => t.status === 'DONE').length
  return Math.round((doneCount / totalTasks.value) * 100)
})

const doingTasks = computed(() => taskStore.tasks.filter((t) => t.status === 'DOING'))

const upcomingTasks = computed(() =>
  [...taskStore.tasks]
    .sort((a, b) => new Date(a.dueDate).getTime() - new Date(b.dueDate).getTime())
    .slice(0, 3),
)
</script>

<style scoped></style>
