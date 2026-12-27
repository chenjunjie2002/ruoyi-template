<template>
  <el-radio-group :disabled="disabled" v-if="!multiple && options.length <= 2" v-model="singleValue">
    <el-radio v-for="item in options" :class="statusTone(item.label)" :key="item.value" :value="item.value" :disabled="item.disabled">
      {{ item.label }}
    </el-radio>
  </el-radio-group>
  <el-select v-else ref="menu" v-model="value" :multiple="multiple" :placeholder="placeholder" :disabled="disabled"
             :filterable="!multiple && options.length > 6">
    <template v-if="multiple" #header>
      <el-button text type="primary" @click="select('all')">全选</el-button>
      <el-button text type="primary" @click="select('invert')">反选</el-button>
      <el-button text @click="select('clear')">清空</el-button>
    </template>
    <el-option v-for="item in options" :key="item.value" :value="item.value" :label="item.label"
               :disabled="item.disabled"/>
  </el-select>
</template>

<script setup lang="ts">
import type {WritableComputedRef, Ref, ModelRef} from 'vue'
import {statusTone} from '@shared/button-actions'
import {pageSelection} from '@shared/ui-fields'

type Key = number | string
type Option = {value: Key, label: string, disabled?: boolean}
interface Props {
  options: Option[]
  multiple?: boolean
  disabled?: boolean
  placeholder?: string
}
const props: Readonly<Props> = defineProps<Props>()
const value: ModelRef<Key | Key[] | undefined> = defineModel<Key | Key[]>()
const singleValue: WritableComputedRef<Key | undefined> = computed<Key | undefined>({
  get: (): Key | undefined => Array.isArray(value.value) ? undefined : value.value,
  set: (selected: Key | undefined): void => { value.value = selected }
})
const menu: Ref<{focus: () => void} | undefined> = ref<{focus: () => void}>()

function select(action: 'all' | 'invert' | 'clear'): void {
  const keys: Key[] = props.options.filter((item: Option): boolean => !item.disabled).map((item: Option): Key => item.value)
  value.value = pageSelection(Array.isArray(value.value) ? value.value : [], keys, action)
  menu.value?.focus()
}
</script>
