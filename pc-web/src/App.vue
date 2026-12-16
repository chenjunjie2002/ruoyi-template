<template>
  <router-view/>
</template>

<script setup lang="ts">
import useSettingsStore from '@/store/modules/settings'
import {enableGlassMotion, handleThemeStyle} from '@/utils/theme'

let stopMotion: () => void
onBeforeUnmount(() => stopMotion?.())

onMounted(() => {
  stopMotion = enableGlassMotion()
  nextTick(() => {
    // 初始化主题样式
    handleThemeStyle(useSettingsStore().theme)
  })
})
</script>
