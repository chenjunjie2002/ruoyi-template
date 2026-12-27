<template>
  <router-view/>
</template>

<script setup lang="ts">
import {watchVersion} from '@/utils/version'
import useAppStore from '@/store/modules/app'
import useUserStore from '@/store/modules/user'
import useSettingsStore from '@/store/modules/settings'
import {enableGlassMotion, handleThemeStyle} from '@/utils/theme'

import {ElMessage} from 'element-plus'

let networkMessage: ReturnType<typeof ElMessage> | undefined
/** 关闭上一条网络提示并按浏览器联网状态显示断开或恢复消息。 */
function networkStatus(): void {
  networkMessage?.close()
  networkMessage = navigator.onLine ? ElMessage.success('网络已恢复') : ElMessage.warning('网络已断开')
}
onBeforeUnmount((): void => {
  networkMessage?.close()
  window.removeEventListener('online', networkStatus)
  window.removeEventListener('offline', networkStatus)
})

const app: ReturnType<typeof useAppStore> = useAppStore()
const user: ReturnType<typeof useUserStore> = useUserStore()
watch((): string => user.token && user.id ? String(user.id) : '', (owner: string): void => {
  void app.switchUploadUser(owner)
}, {immediate: true, flush: 'sync'})

onBeforeUnmount(watchVersion((): boolean => app.activeUploads.length > 0))

let stopMotion: () => void
onBeforeUnmount((): void => stopMotion?.())

onMounted((): void => {
  window.addEventListener('online', networkStatus)
  window.addEventListener('offline', networkStatus)
  if (!navigator.onLine) networkStatus()
  stopMotion = enableGlassMotion()
  nextTick((): void => {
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
