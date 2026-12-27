<template>
  <el-input v-bind="$attrs" inputmode="decimal" :model-value="focused ? draft : formatAmount(value, precision)"
            @focus="focus" @input="input" @blur="finish"/>
</template>
<script setup lang="ts">
import type {Ref, ModelRef} from 'vue'
import {amountInput, amountPrecision, formatAmount} from '@shared/ui-fields'
defineOptions({inheritAttrs: false})
const props: Readonly<{
  /** 金额小数位数。 */
  precision: number
}> = withDefaults(defineProps<{
  /** 金额小数位数。 */
  precision?: number
}>(), {precision: amountPrecision})
const value: ModelRef<string> = defineModel<string>({default: ''})
const draft: Ref<string> = ref<string>('')
const focused: Ref<boolean> = ref<boolean>(false)
/** 聚焦时用当前金额初始化可编辑文本。 */
function focus(): void {
  focused.value = true
  draft.value = value.value
}
/**
 * 按精度限制输入并同步格式化后的金额。
 *
 * @param text - 输入框原始文本
 */
function input(text: string): void {
  draft.value = amountInput(text, props.precision, draft.value)
  value.value = formatAmount(draft.value, props.precision, false)
}
/** 退出编辑状态并恢复金额展示格式。 */
function finish(): void {
  focused.value = false
}
</script>
