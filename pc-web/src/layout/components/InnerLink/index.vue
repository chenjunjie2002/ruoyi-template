<template>
  <div class="inner-page" v-loading="loading" element-loading-text="正在加载页面，请稍候！">
    <iframe
        :id="iframeId"
        style="width: 100%; height: 100%"
        :src="src"
        :title="title || src"
        @load="loading = false"
        frameborder="no"
    ></iframe>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
const props: {
  /** 内嵌页面地址。 */
  readonly src: string;
  /** 内嵌页面的可访问名称。 */
  readonly title?: string
  /** 当前内嵌页面实例标识。 */
  readonly iframeId?: string | undefined
} = defineProps({
  src: {
    type: String,
    default: "/"
  },
  title: String,
  iframeId: {
    type: String
  }
})

const loading: Ref<boolean> = ref<boolean>(true)
watch((): string => props.src, (): void => { loading.value = true })
</script>

<style scoped>
.inner-page {
  height: calc(100dvh - var(--admin-header-height));
}
.hasTagsView .inner-page {
  height: calc(100dvh - var(--admin-header-height) - var(--admin-tabbar-height));
}
</style>
