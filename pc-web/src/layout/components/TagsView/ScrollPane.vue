<template>
  <el-scrollbar
      ref="scrollContainer"
      :vertical="false"
      class="scroll-container"
      @wheel="handleScroll"
      @scroll="emit('scroll')"
  >
    <slot/>
  </el-scrollbar>
</template>

<script setup lang="ts">
import type {ComputedRef, TemplateRef} from 'vue'
import {useResizeObserver} from '@vueuse/core'

/** 在标签区域滚动或尺寸变化时通知父组件。 */
const emit: (event: 'scroll' | 'resize') => void = defineEmits(['scroll', 'resize'])
const scrollContainer: TemplateRef<{wrapRef: HTMLElement}> = useTemplateRef<{wrapRef: HTMLElement}>('scrollContainer')
const scrollWrapper: ComputedRef<HTMLElement> = computed<HTMLElement>((): HTMLElement => scrollContainer.value!.wrapRef)

// 侧栏开合、字号或页签内容改变时，只有可视宽度和标签实际占宽可靠。
useResizeObserver([
  computed((): HTMLElement | undefined => scrollContainer.value?.wrapRef),
  computed((): HTMLElement | null | undefined => scrollContainer.value?.wrapRef?.querySelector<HTMLElement>('.el-scrollbar__view'))
], (): void => emit('resize'))

/**
 * 在标签页溢出时将滚轮位移转换为水平滚动。
 *
 * @param e - 滚轮事件
 */
function handleScroll(e: WheelEvent): void {
  if (e.ctrlKey || scrollWrapper.value.scrollWidth <= scrollWrapper.value.clientWidth) return
  e.preventDefault()
  const distance: number = Math.abs(e.deltaX) > Math.abs(e.deltaY) ? e.deltaX : e.deltaY
  scrollWrapper.value.scrollLeft += e.deltaMode === WheelEvent.DOM_DELTA_LINE ? distance * 16 : distance
}

/**
 * 滚动至指定横向位置，并尊重减少动效的偏好。
 *
 * @param target - 目标水平偏移量，单位为像素
 */
function smoothScrollTo(target: number): void {
  scrollWrapper.value.scrollTo({
    left: target,
    behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth'
  })
}

/**
 * 将当前标签移动到可见范围内。
 *
 * @param currentTag - 目标标签的路径信息
 */
function moveToTarget(currentTag: { path: string }): void {
  const wrapper: HTMLElement = scrollWrapper.value
  const active: HTMLElement | undefined = Array.from(wrapper.querySelectorAll<HTMLElement>('.tags-view-item'))
      .find((tag: HTMLElement): boolean => tag.dataset.path === currentTag.path)
  if (!active) return
  const viewport: DOMRect = wrapper.getBoundingClientRect()
  const tag: DOMRect = active.getBoundingClientRect()
  // 窄屏无法同时容纳相邻三个标签时，优先完整显示当前标签。
  const padding: number = 4
  if (tag.left < viewport.left) {
    smoothScrollTo(wrapper.scrollLeft + tag.left - viewport.left - padding)
  } else if (tag.right > viewport.right) {
    smoothScrollTo(wrapper.scrollLeft + tag.right - viewport.right + padding)
  }
}

/** 滚动到标签列表最左端。 */
function scrollToStart(): void {
  smoothScrollTo(0)
}

/** 滚动到标签列表最右端。 */
function scrollToEnd(): void {
  const $scrollWrapper: HTMLElement = scrollWrapper.value
  smoothScrollTo($scrollWrapper.scrollWidth - $scrollWrapper.clientWidth)
}

/**
 * 检查标签栏左右两侧是否仍有可滚动内容。
 *
 * @returns 左右方向的可滚动状态
 */
function getScrollState(): { canLeft: boolean; canRight: boolean } {
  const $scrollWrapper: HTMLElement = scrollWrapper.value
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