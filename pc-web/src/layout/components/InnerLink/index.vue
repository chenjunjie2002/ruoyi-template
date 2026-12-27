<template>
  <div :style="'height:' + height" v-loading="loading" element-loading-text="正在加载页面，请稍候！">
    <iframe
        :id="iframeId"
        style="width: 100%; height: 100%"
        :src="src"
        ref="iframeRef"
        frameborder="no"
    ></iframe>
  </div>
</template>

<script setup lang="ts">
import type {Ref} from 'vue'
const props: {
  /** 内嵌页面地址。 */
  readonly src: string;
  /** 当前内嵌页面实例标识。 */
  readonly iframeId?: string | undefined
} = defineProps({
  src: {
    type: String,
    default: "/"
  },
  iframeId: {
    type: String
  }
})

const loading: Ref<boolean> = ref<boolean>(true)
const height: Ref<string> = ref<string>(document.documentElement.clientHeight - 94.5 + 'px')
const iframeRef: Ref<HTMLIFrameElement | null> = ref<HTMLIFrameElement | null>(null)

onMounted((): void => {
  if (iframeRef.value) {
    iframeRef.value.onload = (): void => {
      loading.value = false
    }
  }
})
</script>
