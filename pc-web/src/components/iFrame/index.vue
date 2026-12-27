<template>
  <div v-loading="loading" class="embedded-page">
    <iframe
        :src="url"
        frameborder="no"
        style="width: 100%; height: 100%"
        scrolling="auto"/>
  </div>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef} from 'vue'
const props: {
  /** 内嵌页面地址。 */
  readonly src: string
} = defineProps({
  src: {
    type: String,
    required: true
  }
})

const loading: Ref<boolean> = ref<boolean>(true)
const url: ComputedRef<string> = computed<string>((): string => props.src)

onMounted((): void => {
  setTimeout((): void => {
    loading.value = false
  }, 300)
})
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
