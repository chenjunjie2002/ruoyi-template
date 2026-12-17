<template>
  <div class="region-picker">
    <el-cascader v-if="!failed" v-model="value" :options="choices" :props="settings" clearable filterable
                 :disabled="disabled || loading" :placeholder="placeholder" :filter-method="match"
                 :separator="' / '" :key="revision" @visible-change="refresh"/>
    <el-button v-else type="primary" plain icon="Refresh" @click="load">重新加载</el-button>
  </div>
</template>
<script setup lang="ts">
import {regionOptions, type RegionOption} from '@/api/system/region'
import {regionIndex, rootRegion} from '@shared/ui-fields.js'

withDefaults(defineProps<{disabled?: boolean, placeholder?: string}>(), {placeholder: '请选择地区'})
const value = defineModel<string>()
const rows = shallowRef<RegionOption[]>([])
const failed = ref(false)
const loading = ref(false)
const revision = ref(0)
const settings = {emitPath: false, expandTrigger: 'click'}
interface Choice {value: string, label: string, disabled: boolean, children?: Choice[]}

const choices = computed(() => {
  const index = regionIndex(rows.value)
  const selected = new Set(index.path(value.value).map((item: RegionOption) => item.regionCode))
  function nest(parent: string, disabled: boolean): Choice[] {
    const list: Choice[] = []
    for (const item of index.children.get(parent) ?? []) {
      const inactive = disabled || !index.selectable.has(item.regionCode)
      if (inactive && !selected.has(item.regionCode)) continue
      const children = nest(item.regionCode, inactive)
      list.push({value: item.regionCode, label: item.regionName, disabled: inactive,
        children: children.length ? children : undefined})
    }
    return list
  }
  return nest(rootRegion, false)
})
function match(node: {pathLabels: string[], value: string, isDisabled: boolean}, word: string) {
  return !node.isDisabled && (node.pathLabels.join('').includes(word) || node.value.includes(word))
}
async function load() {
  if (loading.value) return
  loading.value = true
  try {
    rows.value = (await regionOptions()).data ?? []
    revision.value++
    failed.value = false
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
function refresh(visible: boolean) {
  if (visible && !rows.value.length) load()
}
onMounted(load)
defineExpose({refresh: load})
</script>
<style scoped>
.region-picker, .region-picker :deep(.el-cascader) { width: 100%; min-width: 0; }
</style>
