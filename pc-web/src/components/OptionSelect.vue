<template>
  <el-radio-group :disabled="disabled" v-if="!multiple && options.length <= 2" v-model="value">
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
import {statusTone} from '@shared/button-actions'
import {pageSelection} from '@shared/ui-fields'

type Key = number | string
type Option = {value: Key, label: string, disabled?: boolean}
const props = defineProps<{
  options: Option[]
  multiple?: boolean
  disabled?: boolean
  placeholder?: string
}>()
const value = defineModel<any>()
const menu = ref<{focus: () => void}>()

function select(action: 'all' | 'invert' | 'clear') {
  const keys = props.options.filter((item: Option) => !item.disabled).map((item: Option) => item.value)
  value.value = pageSelection(value.value ?? [], keys, action)
  menu.value?.focus()
}
</script>
