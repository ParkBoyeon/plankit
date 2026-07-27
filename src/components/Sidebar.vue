<template>
  <div class="w-48 h-screen bg-slate-800 flex flex-col">
    <!-- 로고 영역 -->
    <div class="p-4 border-b border-slate-700">
      <h1 class="text-white font-semibold text-lg">Jira Lite</h1>
    </div>

    <!-- 메뉴 영역 -->
    <nav class="flex-1 p-2">
      <RouterLink
        to="/"
        class="block text-slate-300 px-3 py-2 rounded hover:bg-slate-700 cursor-pointer"
      >
        Dashboard
      </RouterLink>
      <RouterLink
        to="/projects"
        class="block text-slate-300 px-3 py-2 rounded hover:bg-slate-700 cursor-pointer"
        >Projects</RouterLink
      >
      <RouterLink
        to="/tasks"
        class="block text-slate-300 px-3 py-2 rounded hover:bg-slate-700 cursor-pointer"
        >Kanban</RouterLink
      >
      <RouterLink
        to="/calendar"
        class="block text-slate-300 px-3 py-2 rounded hover:bg-slate-700 cursor-pointer"
        >Calendar</RouterLink
      >
      <RouterLink
        to="/settings"
        class="block text-slate-300 px-3 py-2 rounded hover:bg-slate-700 cursor-pointer"
        >Settings</RouterLink
      >
    </nav>

    <!-- 하단 유저 영역 -->
    <div class="p-4 border-t border-slate-700">
      <span class="text-slate-400 text-sm">보연</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>

<style scoped></style>
