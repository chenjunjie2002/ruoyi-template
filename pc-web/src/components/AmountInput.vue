<template>
  <el-input v-bind="$attrs" inputmode="decimal" :model-value="focused ? draft : formatAmount(value, precision)"
            @focus="focus" @input="input" @blur="finish"/>
</template>
<script setup lang="ts">
import type {Ref, ModelRef} from 'vue'
import {amountInput, amountPrecision, formatAmount} from '@shared/ui-fields'
defineOptions({inheritAttrs: false})
const props: Readonly<{precision: number}> = withDefaults(defineProps<{precision?: number}>(), {precision: amountPrecision})
const value: ModelRef<string> = defineModel<string>({default: ''})
const draft: Ref<string> = ref<string>('')
const focused: Ref<boolean> = ref<boolean>(false)
function focus(): void {
  focused.value = true
  draft.value = value.value
}
function input(text: string): void {
  draft.value = amountInput(text, props.precision, draft.value)
  value.value = formatAmount(draft.value, props.precision, false)
}
function finish(): void {
  focused.value = false
}
</script>
