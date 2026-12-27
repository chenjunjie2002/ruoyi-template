<template>
  <div class="region-picker">
    <el-cascader v-if="!failed" v-model="value" :options="choices" :props="settings" clearable filterable
                 :disabled="disabled || loading" :placeholder="placeholder" :filter-method="match"
                 :separator="' / '" :key="revision" @visible-change="refresh" @change="changed"/>
    <async-button kind="refresh" v-else @click="load">重新加载</async-button>
  </div>
</template>
<script setup lang="ts">
import type {RegionIndex} from '@shared/ui-fields'
import type {Ref, ShallowRef, ComputedRef, ModelRef} from 'vue'
import {regionOptions, type RegionOption} from '@/api/system/region'
import {regionIndex, rootRegion} from '@shared/ui-fields'

withDefaults(defineProps<{disabled?: boolean, placeholder?: string}>(), {placeholder: '选择地区或搜索名称、代码、简称、邮编'})
const value: ModelRef<string | undefined> = defineModel<string>()
const emit: (evt: 'change', region: RegionOption | null) => void = defineEmits<{change: [region: RegionOption | null]}>()
const rows: ShallowRef<RegionOption[]> = shallowRef<RegionOption[]>([])
const failed: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const revision: Ref<number> = ref<number>(0)
const settings: { emitPath: boolean; expandTrigger: 'click' } = {emitPath: false, expandTrigger: 'click' as const}
type Choice = {value: string, label: string, disabled: boolean, children?: Choice[]}

const regions: ComputedRef<RegionIndex<RegionOption>> = computed<RegionIndex<RegionOption>>((): RegionIndex<RegionOption> => regionIndex(rows.value))
const choices: ComputedRef<Choice[]> = computed<Choice[]>((): Choice[] => {
  const index: RegionIndex<RegionOption> = regions.value
  const selected: Set<string> = new Set<string>(index.path(value.value).map((item: RegionOption): string => item.regionCode))
  function nest(parent: string, disabled: boolean): Choice[] {
    const list: Choice[] = []
    for (const item of index.children.get(parent) ?? []) {
      const inactive: boolean = disabled || !index.selectable.has(item.regionCode)
      if (inactive && !selected.has(item.regionCode)) continue
      const children: Choice[] = nest(item.regionCode, inactive)
      list.push({value: item.regionCode, label: item.regionName, disabled: inactive,
        children: children.length ? children : undefined})
    }
    return list
  }
  return nest(rootRegion, false)
})
function match(node: {value: unknown, isDisabled: boolean}, word: string): boolean {
  return !node.isDisabled && regions.value.matches(String(node.value), word)
}
function changed(code: unknown): void {
  emit('change', typeof code === 'string' ? regions.value.byCode.get(code) ?? null : null)
}
async function load(): Promise<void> {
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
function refresh(visible: boolean): void {
  if (visible && !rows.value.length) load()
}
onMounted(load)
defineExpose({refresh: load})
</script>
<style scoped>
.region-picker, .region-picker :deep(.el-cascader) { width: 100%; min-width: 0; }
</style>
