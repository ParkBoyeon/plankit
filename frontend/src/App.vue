<template>
  <!-- 로그인 화면은 사이드바 없이 -->
  <RouterView v-if="route.meta.public" />
  <div v-else class="flex h-screen bg-gray-50">
    <Sidebar />
    <main class="flex-1 overflow-y-auto bg-gray-50 p-9 pl-80 pr-80">
      <RouterView />
    </main>
  </div>
</template>

<script setup lang="ts">
import { RouterView, useRoute } from 'vue-router'
import Sidebar from './components/Sidebar.vue'

const route = useRoute()
</script>
