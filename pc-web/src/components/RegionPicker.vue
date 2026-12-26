<template>
  <div class="region-picker">
    <el-cascader v-if="!failed" v-model="value" :options="choices" :props="settings" clearable filterable
                 :disabled="disabled || loading" :placeholder="placeholder" :filter-method="match"
                 :separator="' / '" :key="revision" @visible-change="refresh" @change="changed"/>
    <async-button kind="refresh" v-else @click="load">重新加载</async-button>
  </div>
</template>
<script setup lang="ts">
import {type RegionOption, regionOptions} from '@/api/system/region'
import {regionIndex, rootRegion} from '@shared/ui-fields'

withDefaults(defineProps<{
  disabled?: boolean,
  placeholder?: string
}>(), {placeholder: '选择地区或搜索名称、代码、简称、邮编'})
const value = defineModel<string>()
const emit = defineEmits<{ change: [region: RegionOption | null] }>()
const rows = shallowRef<RegionOption[]>([])
const failed = ref(false)
const loading = ref(false)
const revision = ref(0)
const settings = {emitPath: false, expandTrigger: 'click' as const}
type Choice = { value: string, label: string, disabled: boolean, children?: Choice[] }

const regions = computed(() => regionIndex(rows.value))
const choices = computed(() => {
  const index = regions.value
  const selected = new Set(index.path(value.value).map((item: RegionOption) => item.regionCode))

  function nest(parent: string, disabled: boolean): Choice[] {
    const list: Choice[] = []
    for (const item of index.children.get(parent) ?? []) {
      const inactive = disabled || !index.selectable.has(item.regionCode)
      if (inactive && !selected.has(item.regionCode)) continue
      const children = nest(item.regionCode, inactive)
      list.push({
        value: item.regionCode, label: item.regionName, disabled: inactive,
        children: children.length ? children : undefined
      })
    }
    return list
  }

  return nest(rootRegion, false)
})

function match(node: { value: unknown, isDisabled: boolean }, word: string) {
  return !node.isDisabled && regions.value.matches(String(node.value), word)
}

function changed(code: unknown) {
  emit('change', typeof code === 'string' ? regions.value.byCode.get(code) ?? null : null)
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
.region-picker, .region-picker :deep(.el-cascader) {
  width: 100%;
  min-width: 0;
}
</style>
