<template>
  <strong class="count-value" :aria-label="String(value)">{{ display }}</strong>
</template>
<script setup lang="ts">
import {usePreferredReducedMotion, useTransition} from '@vueuse/core'

const props = defineProps<{ value: number }>()
const motion = usePreferredReducedMotion()
const current = useTransition(() => props.value, {
  duration: 260,
  disabled: computed(() => motion.value === 'reduce')
})
const display = computed(() => Math.round(current.value))
</script>
<style scoped>
.count-value {
  font-variant-numeric: tabular-nums;
}
</style>
