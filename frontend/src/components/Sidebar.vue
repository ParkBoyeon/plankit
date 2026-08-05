<template>
  <div class="w-56 h-screen bg-white border-r border-gray-200 flex flex-col">
    <!-- 유저 영역 -->
    <div class="flex items-center gap-3 p-4 border-b border-gray-200">
      <div
        class="w-9 h-9 rounded-lg bg-blue-600 text-white flex items-center justify-center text-sm font-semibold"
      >
        보연
      </div>
      <div>
        <p class="text-sm font-semibold text-gray-800">보연</p>
        <p class="text-xs text-gray-400">온라인</p>
      </div>
    </div>

    <!-- 로고 영역 -->
    <div class="px-4 pt-4 pb-2">
      <h1 class="text-gray-800 font-semibold text-lg">Jira Lite</h1>
    </div>

    <!-- 메뉴 영역 -->
    <nav class="flex-1 px-2 flex flex-col gap-1">
      <RouterLink
        to="/"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
      >
        Dashboard
      </RouterLink>
      <RouterLink
        to="/projects"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
        >Projects</RouterLink
      >
      <RouterLink
        to="/tasks"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
        >Kanban</RouterLink
      >
      <RouterLink
        to="/calendar"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
        >Calendar</RouterLink
      >
      <RouterLink
        to="/settings"
        class="block text-gray-500 text-sm font-medium px-3 py-2 rounded-md hover:bg-gray-100 hover:text-gray-800 cursor-pointer transition-colors"
        active-class="bg-blue-50 text-blue-600 hover:bg-blue-50 hover:text-blue-600"
        >Settings</RouterLink
      >
    </nav>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped></style>
