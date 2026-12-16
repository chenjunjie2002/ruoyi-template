<template>
  <router-view/>
</template>

<script setup lang="ts">
import {watchVersion} from '@/utils/version'
import useSettingsStore from '@/store/modules/settings'
import {enableGlassMotion, handleThemeStyle} from '@/utils/theme'

onBeforeUnmount(watchVersion())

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

<style>
.el-message-box.version-prompt {
  width: min(90vw, 26rem);
  max-height: 90dvh;
  overflow-y: auto;
}
</style>
