<template>
  <button type="button" :aria-label="isFullscreen ? '退出全屏' : '全屏显示'" @click="toggle">
    <svg-icon :icon-class="isFullscreen ? 'exit-fullscreen' : 'fullscreen'"/>
  </button>
</template>

<script setup lang="ts">
import {useFullscreen} from '@vueuse/core'

const {isFullscreen, toggle}: ReturnType<typeof useFullscreen> = useFullscreen()
</script>
