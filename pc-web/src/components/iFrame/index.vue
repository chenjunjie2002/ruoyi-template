<template>
  <div v-loading="loading" class="embedded-page">
    <iframe
        :src="src"
        :title="title"
        @load="loading = false"
        frameborder="no"
        style="width: 100%; height: 100%"
        scrolling="auto"/>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
const props: {
  /** 内嵌页面地址。 */
  readonly src: string
  /** 供屏幕阅读器识别内嵌页面的标题。 */
  readonly title: string
} = defineProps({
  title: {type: String, required: true},
  src: {
    type: String,
    required: true
  }
})

const loading: Ref<boolean> = ref<boolean>(true)
watch((): string => props.src, (): void => { loading.value = true })
</script>

<style scoped>
.embedded-page {
  margin: var(--admin-gap);
  height: calc(100dvh - var(--admin-header-height) - 3 * var(--admin-gap));
  overflow: hidden;
  border-radius: var(--admin-panel-radius);
  background: var(--glass-panel);
  border: 1px solid var(--glass-edge);
  box-shadow: var(--glass-shadow);
}

.hasTagsView .embedded-page {
  height: calc(100dvh - var(--admin-header-height) - var(--admin-tabbar-height) - 3 * var(--admin-gap));
}
</style>
