<template>
  <div class="p-6">
    <h1 class="text-2xl font-semibold mb-6">Kanban Board</h1>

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
            class="bg-white border rounded-xl p-3"
          >
            <p class="font-medium text-sm">{{ task.title }}</p>
            <p class="text-xs text-gray-400 mt-1">{{ task.dueDate }}</p>

            <span
              class="text-xs px-2 py-1 rounded-full mt-2 inline-block"
              :class="{
                'bg-red-100 text-red-500': task.priority === 'HIGH',
                'bg-yellow-100 text-yellow-600': task.priority === 'MEDIUM',
                'bg-gray-100 text-gray-500': task.priority === 'LOW',
              }"
            >
              {{ task.priority }}
            </span>

            <!-- 상태 변경 버튼 -->
            <div class="flex gap-1 mt-2">
              <button
                v-if="col == 'TODO'"
                @click="store.changeStatus(task.id, 'DOING')"
                class="text-xs text-gray-400 hover:text-gray-600 ml-auto"
              >
                DOING →
              </button>
              <button
                v-if="col == 'DOING'"
                @click="store.changeStatus(task.id, 'TODO')"
                class="text-xs text-gray-400 hover:text-gray-600"
              >
                ← TODO
              </button>
              <button
                v-if="col == 'DOING'"
                @click="store.changeStatus(task.id, 'DONE')"
                class="text-xs text-gray-400 hover:text-gray-600 ml-auto"
              >
                DONE →
              </button>
              <button
                v-if="col == 'DONE'"
                @click="store.changeStatus(task.id, 'DOING')"
                class="text-xs text-gray-400 hover:text-gray-600"
              >
                ← DOING
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { useTaskStore } from '@/stores/task'

const store = useTaskStore()

const columns = ['TODO', 'DOING', 'DONE'] as const
</script>

<style scoped></style>
