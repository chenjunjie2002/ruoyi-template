<template>
  <div>
    <template v-for="item in matched" :key="item.value">
      <span v-if="(!item.elTagType || item.elTagType === 'default') && !item.elTagClass && !statusTone(item.label)">{{ item.label }} </span>
      <el-tag v-else :disable-transitions="true" :type="tagType(item.elTagType)" :class="[item.elTagClass, statusTone(item.label)]">
        {{ item.label }}
      </el-tag>
    </template>
    <template v-if="showValue && unmatched.length">
      {{ unmatched.join(' ') }}
    </template>
  </div>
</template>

<script setup lang="ts">
import type {ComputedRef} from 'vue'
import {statusTone} from '@shared/button-actions'
import type {DictOption} from '@/store/modules/dict'

interface Props {
  options?: DictOption[] | null
  value?: number | string | (number | string)[]
  showValue?: boolean
  separator?: string
}

const props: Readonly<Props & Required<Pick<Props, 'showValue' | 'separator'>>> = withDefaults(defineProps<Props>(), {
  showValue: true,
  separator: ','
})

const values: ComputedRef<string[]> = computed<string[]>((): string[] => {
  const value: string | number | (string | number)[] | undefined = props.value
  if (value == null || value === '') return []
  return Array.isArray(value) ? value.map(String) : String(value).split(props.separator)
})
const matched: ComputedRef<DictOption[]> = computed<DictOption[]>((): DictOption[] => props.options?.filter((item: DictOption): boolean => values.value.includes(String(item.value))) ?? [])
const unmatched: ComputedRef<string[]> = computed<string[]>((): string[] => props.options?.length
    ? values.value.filter((value: string): boolean => !matched.value.some((item: DictOption): boolean => String(item.value) === value))
    : [])

function tagType(type?: string): 'warning' | 'primary' | 'success' | 'info' | 'danger' | undefined {
  if (type === 'success' || type === 'warning' || type === 'info' || type === 'danger' || type === 'primary') return type
}
</script>

<style scoped>
.el-tag + .el-tag {
  margin-left: 10px;
}
</style>
