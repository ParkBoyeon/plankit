<template>
  <div class="p-6">
    <!-- 상단 헤더 -->
    <div class="flex justify-between items-center mb-6">
      <h1 class="text-2xl font-semibold text-gray-800">
        {{ currentYear }}년 {{ currentMonth + 1 }}월
      </h1>
      <div class="flex gap-2">
        <button
          @click="goToToday"
          class="border border-gray-200 text-gray-600 px-4 py-2 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
        >
          오늘
        </button>
        <button
          @click="goPrevMonth"
          class="border border-gray-200 text-gray-600 w-9 h-9 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
        >
          ←
        </button>
        <button
          @click="goNextMonth"
          class="border border-gray-200 text-gray-600 w-9 h-9 rounded-md text-sm font-medium hover:bg-gray-50 transition-colors cursor-pointer"
        >
          →
        </button>
      </div>
    </div>

    <!-- 요일 헤더 -->
    <div class="grid grid-cols-7 mb-2">
      <div
        v-for="day in weekDays"
        :key="day"
        class="text-center text-xs font-semibold text-gray-500 py-2"
      >
        {{ day }}
      </div>
    </div>

    <!-- 날짜 그리드 -->
    <div class="grid grid-cols-7 gap-2">
      <div
        v-for="cell in calendarCells"
        :key="cell.dateStr"
        class="bg-white border border-gray-200 rounded-xl p-2 h-28 flex flex-col"
        :class="{ 'bg-gray-50 text-gray-300': !cell.inCurrentMonth }"
      >
        <span
          class="text-xs font-medium w-6 h-6 flex items-center justify-center rounded-full"
          :class="cell.isToday ? 'bg-blue-600 text-white' : 'text-gray-600'"
        >
          {{ cell.day }}
        </span>

        <div class="flex flex-col gap-1 mt-1 overflow-y-auto">
          <span
            v-for="task in tasksByDate[cell.dateStr] ?? []"
            :key="task.id"
            class="text-xs px-1.5 py-0.5 rounded truncate"
            :class="{
              'bg-red-100 text-red-500': task.priority === 'HIGH',
              'bg-yellow-100 text-yellow-600': task.priority === 'MEDIUM',
              'bg-gray-100 text-gray-500': task.priority === 'LOW',
            }"
            :title="task.title"
          >
            {{ task.title }}
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useTaskStore } from '@/stores/task'

const taskStore = useTaskStore()

// 다른 화면을 먼저 거치지 않아도 보이도록 직접 불러온다
onMounted(() => taskStore.fetchTasks())

const weekDays = ['일', '월', '화', '수', '목', '금', '토']

const today = new Date()
const currentYear = ref(today.getFullYear())
const currentMonth = ref(today.getMonth()) // 0-indexed

function goPrevMonth() {
  if (currentMonth.value === 0) {
    currentMonth.value = 11
    currentYear.value -= 1
  } else {
    currentMonth.value -= 1
  }
}

function goNextMonth() {
  if (currentMonth.value === 11) {
    currentMonth.value = 0
    currentYear.value += 1
  } else {
    currentMonth.value += 1
  }
}

function goToToday() {
  currentYear.value = today.getFullYear()
  currentMonth.value = today.getMonth()
}

function toDateStr(year: number, month: number, day: number) {
  const mm = String(month + 1).padStart(2, '0')
  const dd = String(day).padStart(2, '0')
  return `${year}-${mm}-${dd}`
}

// 현재 월의 날짜 그리드 (앞뒤 빈칸 포함, 7의 배수)
const calendarCells = computed(() => {
  const firstDay = new Date(currentYear.value, currentMonth.value, 1)
  const lastDay = new Date(currentYear.value, currentMonth.value + 1, 0)

  const startWeekday = firstDay.getDay() // 0(일) ~ 6(토)
  const daysInMonth = lastDay.getDate()

  const cells: {
    day: number
    dateStr: string
    inCurrentMonth: boolean
    isToday: boolean
  }[] = []

  // 이전 달 빈칸
  const prevMonthLastDate = new Date(currentYear.value, currentMonth.value, 0).getDate()
  for (let i = startWeekday - 1; i >= 0; i--) {
    const day = prevMonthLastDate - i
    const [year, month] =
      currentMonth.value === 0 ? [currentYear.value - 1, 11] : [currentYear.value, currentMonth.value - 1]
    cells.push({ day, dateStr: toDateStr(year, month, day), inCurrentMonth: false, isToday: false })
  }

  // 현재 달
  for (let day = 1; day <= daysInMonth; day++) {
    const dateStr = toDateStr(currentYear.value, currentMonth.value, day)
    const isToday =
      currentYear.value === today.getFullYear() &&
      currentMonth.value === today.getMonth() &&
      day === today.getDate()
    cells.push({ day, dateStr, inCurrentMonth: true, isToday })
  }

  // 다음 달 빈칸 (7의 배수로 채우기)
  const remainder = cells.length % 7
  if (remainder !== 0) {
    const [year, month] =
      currentMonth.value === 11 ? [currentYear.value + 1, 0] : [currentYear.value, currentMonth.value + 1]
    for (let day = 1; day <= 7 - remainder; day++) {
      cells.push({ day, dateStr: toDateStr(year, month, day), inCurrentMonth: false, isToday: false })
    }
  }

  return cells
})

// 날짜 문자열별 Task 매핑
const tasksByDate = computed(() => {
  const map: Record<string, typeof taskStore.tasks> = {}
  for (const task of taskStore.tasks) {
    if (!task.dueDate) continue // 마감일 없는 Task 는 달력에 놓을 자리가 없다
    const list = map[task.dueDate] ?? (map[task.dueDate] = [])
    list.push(task)
  }
  return map
})
</script>

<style scoped></style>
