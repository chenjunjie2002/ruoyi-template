<template>
  <el-input v-bind="$attrs" inputmode="decimal" :model-value="focused ? draft : formatAmount(value, precision)"
            @focus="focus" @input="input" @blur="finish"/>
</template>
<script setup lang="ts">
import {amountInput, amountPrecision, formatAmount} from '@shared/ui-fields'

defineOptions({inheritAttrs: false})
const props = withDefaults(defineProps<{ precision?: number }>(), {precision: amountPrecision})
const value = defineModel<string>({default: ''})
const draft = ref('')
const focused = ref(false)

function focus() {
  focused.value = true
  draft.value = value.value
}

function input(text: string) {
  draft.value = amountInput(text, props.precision, draft.value)
  value.value = formatAmount(draft.value, props.precision, false)
}

function finish() {
  focused.value = false
}
</script>
