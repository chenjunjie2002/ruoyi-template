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

withDefaults(defineProps<{
  /** 是否禁止选择地区。 */
  disabled?: boolean,
  /** 未选择地区时的提示。 */
  placeholder?: string
}>(), {placeholder: '选择地区或搜索名称、代码、简称、邮编'})
const value: ModelRef<string | undefined> = defineModel<string>()
const emit: (evt: 'change', region: RegionOption | null) => void = defineEmits<{
  /** 选中地区时返回地区信息，清空时为 null。 */
  change: [region: RegionOption | null]
}>()
const rows: ShallowRef<RegionOption[]> = shallowRef<RegionOption[]>([])
const failed: Ref<boolean> = ref<boolean>(false)
const loading: Ref<boolean> = ref<boolean>(false)
const revision: Ref<number> = ref<number>(0)
/** 地区级联器单击展开，只提交最后一级的区划代码。 */
const settings: { emitPath: boolean; expandTrigger: 'click' } = {emitPath: false, expandTrigger: 'click' as const}
/** 地区级联选择器的树形候选项。 */
type Choice = {
  /** 地区区划代码。 */
  value: string,
  /** 地区名称。 */
  label: string,
  /** 是否禁止选择该地区。 */
  disabled: boolean,
  /** 下级地区。 */
  children?: Choice[]
}

const regions: ComputedRef<RegionIndex<RegionOption>> = computed<RegionIndex<RegionOption>>((): RegionIndex<RegionOption> => regionIndex(rows.value))
const choices: ComputedRef<Choice[]> = computed<Choice[]>((): Choice[] => {
  const index: RegionIndex<RegionOption> = regions.value
  const selected: Set<string> = new Set<string>(index.path(value.value).map((item: RegionOption): string => item.regionCode))
  // 从指定上级开始构建级联地区选项并传递停用状态。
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
/**
 * 在未停用的地区节点中按关键词筛选。
 *
 * @param node - 级联选择器节点
 * @param word - 地区搜索词
 * @returns 节点可选且匹配时为 true
 */
function match(node: {value: unknown, isDisabled: boolean}, word: string): boolean {
  return !node.isDisabled && regions.value.matches(String(node.value), word)
}
/**
 * 将新地区代码转换为对应地区对象并向外通知。
 *
 * @param code - 选中的地区代码或清空值
 */
function changed(code: unknown): void {
  emit('change', typeof code === 'string' ? regions.value.byCode.get(code) ?? null : null)
}
/**
 * 请求地区候选数据并维护加载状态。
 *
 * @returns 地区选项加载任务
 */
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
/**
 * 面板打开且尚无候选数据时重新加载。
 *
 * @param visible - 面板是否已打开
 */
function refresh(visible: boolean): void {
  if (visible && !rows.value.length) load()
}
onMounted(load)
defineExpose({refresh: load})
</script>
<style scoped>
.region-picker, .region-picker :deep(.el-cascader) { width: 100%; min-width: 0; }
</style>
