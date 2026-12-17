<template>
  <el-button :loading="busy || loading" :disabled="disabled || busy || loading" @click="run">
    <template v-if="$slots.default" #default>
      <slot/>
    </template>
  </el-button>
</template>

<script setup lang="ts">
const props = defineProps<{
  action: () => unknown
  disabled?: boolean
  loading?: boolean
}>()
const busy = defineModel<boolean>('busy', {default: false})

let pending = false
async function run() {
  if (pending || busy.value || props.loading || props.disabled) return
  pending = true
  busy.value = true
  try {
    await props.action()
  } catch (error: any) {
    // 请求拦截器已提示的业务错误不再上抛为未处理的点击事件。
    if (!error?.notified && error !== 'cancel' && error !== 'close') throw error
  } finally {
    pending = false
    busy.value = false
  }
}
defineExpose({run})
</script>
