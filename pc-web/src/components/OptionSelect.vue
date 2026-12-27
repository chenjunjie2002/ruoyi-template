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

/** 选项允许使用的键值类型。 */
type Key = number | string
/** 带禁用状态的单个选择项。 */
type Option = {
  /** 绑定的选项键。 */
  value: Key,
  /** 选项名称。 */
  label: string,
  /** 该选项是否禁用。 */
  disabled?: boolean
}
/** 单选或多选控件的候选项和交互设置。 */
interface Props {
  /** 可供选择的项目。 */
  options: Option[]
  /** 是否允许多选。 */
  multiple?: boolean
  /** 是否禁用选择控件。 */
  disabled?: boolean
  /** 没有选择时显示的文字。 */
  placeholder?: string
}
const props: Readonly<Props> = defineProps<Props>()
const value: ModelRef<Key | Key[] | undefined> = defineModel<Key | Key[]>()
const singleValue: WritableComputedRef<Key | undefined> = computed<Key | undefined>({
  /**
   * 读取单选模式下的当前选项。
   *
   * @returns 已选择的键，多选数组返回 undefined
   */
  get: (): Key | undefined => Array.isArray(value.value) ? undefined : value.value,
  /**
   * 同步单选模式下选中的选项。
   *
   * @param selected - 新选项键
   */
  set: (selected: Key | undefined): void => { value.value = selected }
})
const menu: Ref<{focus: () => void} | undefined> = ref<{focus: () => void}>()

/**
 * 对未禁用的选项应用批量选择操作。
 *
 * @param action - 全选、反选或清空操作
 */
function select(action: 'all' | 'invert' | 'clear'): void {
  const keys: Key[] = props.options.filter((item: Option): boolean => !item.disabled).map((item: Option): Key => item.value)
  value.value = pageSelection(Array.isArray(value.value) ? value.value : [], keys, action)
  menu.value?.focus()
}
</script>
