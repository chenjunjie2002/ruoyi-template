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
import {statusTone} from '@shared/button-actions'
import type {DictOption} from '@/store/modules/dict'

interface Props {
  options?: DictOption[] | null
  value?: number | string | (number | string)[]
  showValue?: boolean
  separator?: string
}

const props = withDefaults(defineProps<Props>(), {
  showValue: true,
  separator: ','
})

const values = computed(() => {
  const value = props.value
  if (value == null || value === '') return []
  return Array.isArray(value) ? value.map(String) : String(value).split(props.separator)
})
const matched = computed(() => props.options?.filter(item => values.value.includes(String(item.value))) ?? [])
const unmatched = computed(() => props.options?.length
    ? values.value.filter(value => !matched.value.some(item => String(item.value) === value))
    : [])

function tagType(type?: string) {
  if (type === 'success' || type === 'warning' || type === 'info' || type === 'danger' || type === 'primary') return type
}
</script>

<style scoped>
.el-tag + .el-tag {
  margin-left: 10px;
}
</style>
