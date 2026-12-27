<template>
  <strong class="count-value" :aria-label="String(value)">{{ display }}</strong>
</template>
<script setup lang="ts">
import type {ComputedRef} from 'vue'
import {useTransition, usePreferredReducedMotion} from '@vueuse/core'
/** 数量标签的显示参数。 */
interface Props {
  /** 要展示的计数。 */
  value: number
}
const props: Readonly<Props> = defineProps<Props>()
const motion: ReturnType<typeof usePreferredReducedMotion> = usePreferredReducedMotion()
const current: ComputedRef<number> = useTransition((): number => props.value, {
  duration: 260,
  disabled: computed((): boolean => motion.value === 'reduce')
})
const display: ComputedRef<number> = computed<number>((): number => Math.round(current.value))
</script>
<style scoped>
.count-value { font-variant-numeric: tabular-nums; }
</style>
