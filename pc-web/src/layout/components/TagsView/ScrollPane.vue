<template>
  <el-scrollbar
      ref="scrollContainer"
      :vertical="false"
      class="scroll-container"
      @wheel.prevent="handleScroll"
  >
    <slot/>
  </el-scrollbar>
</template>

<script setup lang="ts">
const tagAndTagSpacing = ref<number>(4)
const scrollContainer = useTemplateRef<{wrapRef: HTMLElement}>('scrollContainer')

const scrollWrapper = computed(() => scrollContainer.value!.wrapRef)

onMounted(() => {
  scrollWrapper.value.addEventListener('scroll', emitScroll, true)
})

onBeforeUnmount(() => {
  scrollWrapper.value.removeEventListener('scroll', emitScroll, true)
})

function handleScroll(e: WheelEvent): void {
  const distance = Math.abs(e.deltaX) > Math.abs(e.deltaY) ? e.deltaX : e.deltaY
  scrollWrapper.value.scrollLeft += e.deltaMode === WheelEvent.DOM_DELTA_LINE ? distance * 16 : distance
}

function smoothScrollTo(target: number): void {
  scrollWrapper.value.scrollTo({
    left: target,
    behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'
  })
}

const emits = defineEmits<{
  (e: 'scroll'): void
  (e: 'updateArrows'): void
}>()

const emitScroll = (): void => {
  emits('scroll')
  emits('updateArrows')
}

function moveToTarget(currentTag: { path: string }): void {
  const wrapper: HTMLElement = scrollWrapper.value
  const active = Array.from(wrapper.querySelectorAll<HTMLElement>('.tags-view-item'))
      .find(tag => tag.dataset.path === currentTag.path)
  if (!active) return
  const viewport = wrapper.getBoundingClientRect()
  const tag = active.getBoundingClientRect()
  // 窄屏无法同时容纳相邻三个标签时，优先完整显示当前标签。
  const padding = tagAndTagSpacing.value
  if (tag.left < viewport.left) {
    smoothScrollTo(wrapper.scrollLeft + tag.left - viewport.left - padding)
  } else if (tag.right > viewport.right) {
    smoothScrollTo(wrapper.scrollLeft + tag.right - viewport.right + padding)
  }
}

function scrollToStart(): void {
  smoothScrollTo(0)
}

function scrollToEnd(): void {
  const $scrollWrapper = scrollWrapper.value
  smoothScrollTo($scrollWrapper.scrollWidth - $scrollWrapper.clientWidth)
}

function getScrollState(): { canLeft: boolean; canRight: boolean } {
  const $scrollWrapper = scrollWrapper.value
  return {
    canLeft: $scrollWrapper.scrollLeft > 0,
    canRight: $scrollWrapper.scrollLeft < $scrollWrapper.scrollWidth - $scrollWrapper.clientWidth - 1
  }
}

defineExpose({
  moveToTarget,
  scrollToStart,
  scrollToEnd,
  getScrollState
})
</script>

<style lang='scss' scoped>
.scroll-container {
  white-space: nowrap;
  position: relative;
  overflow: hidden;
  width: 100%;

  :deep(.el-scrollbar__bar) {
    bottom: 0px;
  }

  :deep(.el-scrollbar__wrap) {
    height: 100%;
    display: flex;
    align-items: stretch;
  }
}
</style>