<template>
  <view class="amount-field uni-easyinput__content" :class="{'is-focused': focused}">
    <input class="uni-easyinput__content-input" :value="focused ? draft : formatAmount(modelValue, precision)"
           :disabled="disabled" inputmode="decimal" :type="inputType" :maxlength="-1" :placeholder="placeholder"
           @focus="focus" @input="input" @blur="focused = false"/>
  </view>
</template>

<script setup lang="ts">
import {computed, nextTick, ref} from 'vue'
import {amountInput, amountPrecision, formatAmount} from '@shared/ui-fields'

const props = defineProps({
  modelValue: {type: String, default: ''},
  precision: {type: Number, default: amountPrecision},
  disabled: Boolean,
  placeholder: {type: String, default: '请输入金额'}
})
const emit = defineEmits(['update:modelValue'])
const focused = ref(false)
const draft = ref('')
// H5 的 number 会抹掉带千分位的字符串，并会接受指数表示法。
const inputType = computed(() => {
  // #ifdef MP-WEIXIN
  if (focused.value) return 'digit'
  // #endif
  return 'text'
})

function focus() {
  focused.value = true
  draft.value = props.modelValue
}

async function input(event: Event) {
  const value = (event as CustomEvent<{ value: string }>).detail.value
  const next = amountInput(value, props.precision, draft.value)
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
