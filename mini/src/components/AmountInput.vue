<template>
  <view class="amount-field uni-easyinput__content" :class="{'is-focused': focused}">
    <input class="uni-easyinput__content-input" :value="focused ? draft : formatAmount(modelValue, precision)"
           :disabled="disabled" inputmode="decimal" :type="inputType" :maxlength="-1" :placeholder="placeholder"
           @focus="focus" @input="input" @blur="focused = false"/>
  </view>
</template>

<script setup lang="ts">
import {computed, ref, nextTick, type Ref, type ComputedRef} from 'vue'
import {amountInput, amountPrecision, formatAmount} from '@shared/ui-fields'

const props: {
  /** 绑定的金额文本。 */
  readonly modelValue: string;
  /** 允许的小数位数。 */
  readonly precision: number;
  /** 是否禁止编辑。 */
  readonly disabled: boolean;
  /** 空值时的输入提示。 */
  readonly placeholder: string
} = defineProps({
  modelValue: {type: String, default: ''},
  precision: {type: Number, default: amountPrecision},
  disabled: Boolean,
  placeholder: {type: String, default: '请输入金额'}
})
/** 将最新金额文本同步给父组件。 */
const emit: (event: 'update:modelValue', value: string) => void = defineEmits(['update:modelValue'])
const focused: Ref<boolean> = ref<boolean>(false)
const draft: Ref<string> = ref<string>('')
// H5 的 number 会抹掉带千分位的字符串，并会接受指数表示法。
const inputType: ComputedRef<'digit' | 'text'> = computed<'digit' | 'text'>((): 'digit' | 'text' => {
  // #ifdef MP-WEIXIN
  if (focused.value) return 'digit'
  // #endif
  return 'text'
})

/** 进入金额编辑状态并复制外部值作为输入草稿。 */
function focus(): void {
  focused.value = true
  draft.value = props.modelValue
}
/**
 * 按金额精度清理输入并同步绑定值。
 *
 * @param event - 携带最新金额文本的输入事件
 * @returns 输入值和显示草稿更新完成的任务
 */
async function input(event: Event): Promise<void> {
  const value: string = (event as CustomEvent<{value: string}>).detail.value
  const next: string = amountInput(value, props.precision, draft.value)
  if (next !== value) {
    // 在原生输入框已经写入多余字符时，触发一次视图值同步。
    draft.value = value
    await nextTick()
  }
  draft.value = next
  emit('update:modelValue', formatAmount(next, props.precision, false))
}
</script>

<style scoped>
.amount-field {
  display: flex;
  width: 100%;
  box-sizing: border-box;
  align-items: center;
  padding: 0 12px;
  min-height: 44px;
  font-variant-numeric: tabular-nums;
}
.amount-field input {
  flex: 1;
  min-width: 0;
  color: var(--admin-fg);
  font-size: 15px;
}
</style>
