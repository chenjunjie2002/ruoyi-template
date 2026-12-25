<template>
  <el-form ref="form" :model="model" inline class="table-filters"
           :class="{ 'is-expanded': expanded, 'stack-actions': stacked }"
           :style="{ '--filter-columns': columnCount }"
           @submit.prevent @keydown.enter.capture="onEnter">
    <el-scrollbar :max-height="expanded ? 'min(40dvh, 27rem, max(6rem, var(--filter-limit, 40dvh)))' : undefined" class="filter-area">
      <div class="filter-grid" :id="id">
        <div v-for="item in visible" :key="item.key" class="filter-field"
             :class="{ 'filter-range': item.end, 'has-value': active(item) }">
          <label :for="id + item.key">{{ item.label }}</label>
          <holiday-date-picker v-if="item.end" type="datetimerange" popper-class="filter-range-panel"
                          :popper-options="rangePopper"
                          :id="[id + item.key, id + item.key + '-end']"
                          :model-value="rangeValue(item)" :default-time="dayBounds" :single-panel="singleMonth" clearable
                          start-placeholder="开始时间" end-placeholder="结束时间" range-separator="至"
                          :format="width < 550 ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'"
                          value-format="YYYY-MM-DD HH:mm:ss"
                          @update:model-value="setRange(item, $event)"/>
          <el-input v-else-if="['text', 'integer', 'decimal', 'context'].includes(item.kind)"
                    :id="id + item.key" :disabled="item.kind === 'context'" clearable
                    :inputmode="item.kind === 'integer' ? 'numeric' : item.kind === 'decimal' ? 'decimal' : 'text'"
                    :pattern="item.kind === 'integer' ? '-?[0-9]{1,20}' : undefined"
                    :aria-invalid="invalidInteger(model, item)"
                    :model-value="filterValue(model, item)"
                    :placeholder="'请输入' + item.label"
                    @update:model-value="updateFilter(model, item, $event)"/>
          <el-radio-group v-else-if="item.options.length > 0 && item.options.length <= 2 && item.kind !== 'dictTypes'"
                          :id="id + item.key" :aria-label="item.label"
                          :model-value="String(filterValue(model, item))"
                          @update:model-value="updateFilter(model, item, $event)">
            <el-radio v-for="option in item.options" :key="option.value" :value="option.value">
              {{ option.text }}
            </el-radio>
            <el-radio value="">全部</el-radio>
          </el-radio-group>
          <el-select v-else :id="id + item.key" :aria-label="item.label"
                     :clearable="item.kind !== 'dictTypes'" :filterable="item.options.length > 6"
                     :placeholder="'请选择' + item.label"
                     :model-value="filterValue(model, item) || undefined"
                     @update:model-value="updateFilter(model, item, $event)">
            <el-option v-for="option in item.options" :key="option.value" :value="option.value" :label="option.text"/>
          </el-select>
        </div>
      </div>
    </el-scrollbar>
    <div class="filter-actions">
      <slot/>
      <async-button v-if="fields.length > compact.length" :aria-controls="id" :aria-expanded="expanded"
                 class="filter-more" :class="{'is-active': hiddenCount || expanded}"
                 :kind="expanded ? 'collapse' : 'filter'" @click="expanded = !expanded">
        {{ expanded ? '收起' : '更多筛选' }}<span v-if="hiddenCount && !expanded">{{ hiddenCount }}</span>
      </async-button>
      <async-button kind="reset" :disabled="loading" @click="emit('reset')"/>
      <async-button kind="search" :disabled="loading" @click="search"/>
    </div>
  </el-form>
</template>

<script setup lang="ts">
import {useId} from 'vue'
import HolidayDatePicker from '@/components/HolidayDatePicker.vue'
import {useElementSize, useMediaQuery} from '@vueuse/core'
import {clearFilters, filterFields, filterValue, invalidInteger, updateFilter} from '@shared/table-filters.js'

type Filter = ReturnType<typeof filterFields>[number]
interface Props {
  loading?: boolean
  resource: Parameters<typeof filterFields>[0]
  model: Record<string, any>
  dicts?: Record<string, {value: string, label: string}[]>
  types?: {dictName?: string, dictType?: string}[]
  exclude?: string[]
}
const props: Props = defineProps<Props>()
const emit = defineEmits<{search: [], reset: []}>()
const form = ref<{ $el: HTMLElement }>()
const {width: measuredWidth} = useElementSize(() => form.value?.$el)
// v-show 隐藏时宽度是 0，保留原列数，避免重新显示时先切成单列再撑高列表。
const width = computed<number>(previous => measuredWidth.value || previous || 0)
const id = useId()
const expanded = ref(false)
const singleMonth = useMediaQuery('(max-width: 768px)')
const rangePopper = {modifiers: [{name: 'preventOverflow', options: {altAxis: true, padding: 8, tether: false}}]}
const dayBounds: [Date, Date] = [new Date(2000, 0, 1), new Date(2000, 0, 1, 23, 59, 59)]

function rangeValue(field: Filter): [string, string] | null {
  const start = filterValue(props.model, field)
  const end = filterValue(props.model, field, true)
  return start && end ? [start, end] : null
}

function setRange(field: Filter, range: string[] | null) {
  updateFilter(props.model, field, range?.[0])
  updateFilter(props.model, field, range?.[1], true)
}
const fields = computed(() => filterFields(props.resource).filter(field => !props.exclude?.includes(field.key)).map(field => {
  if (field.kind === 'dictTypes') {
    field.options = (props.types ?? []).map(type => ({value: type.dictType!, text: type.dictName!}))
  } else if (props.dicts?.[field.kind]) {
    field.options = props.dicts[field.kind].map(({value, label}) => ({value: String(value), text: label}))
  }
  return field
}))
const quick = computed(() => fields.value.filter((field: Filter) => field.quick >= 0).sort((a: Filter, b: Filter) => a.quick - b.quick))
// 已读统计与较长的组合标签也占用行内宽度。
const availableWidth = computed(() => width.value - (props.resource === 'read' ? 175 : 0))
const compact = computed(() => {
  const count = availableWidth.value >= 1090 ? 3 : availableWidth.value >= 800 ? 2 : 1
  return quick.value.slice(0, count)
})
const visible = computed(() => expanded.value ? fields.value : compact.value)
const stacked = computed(() => expanded.value || availableWidth.value < 565)
const columnCount = computed(() => expanded.value ? Math.min(4, Math.max(1, Math.floor(width.value / 275))) : compact.value.length)

function active(item: Filter) {
  if (item.kind === 'context' || item.kind === 'dictTypes') return false
  return filterValue(props.model, item) !== '' || (!!item.end && filterValue(props.model, item, true) !== '')
}

const hiddenCount = computed(() => fields.value.filter((item: Filter) => !compact.value.includes(item) && active(item)).length)

let enterTimer: number | undefined
onBeforeUnmount(() => window.clearTimeout(enterTimer))

function onEnter(event: KeyboardEvent) {
  if (event.isComposing || event.keyCode === 229 || event.repeat || (event.target as Element).closest('button, textarea')) return
  // 日期和下拉选择器在当前键盘事件的微任务中写入值，下一轮再提交。
  window.clearTimeout(enterTimer)
  enterTimer = window.setTimeout(search, 0)
}

function search() {
  if (props.loading) return
  window.clearTimeout(enterTimer)
  for (const field of fields.value) {
    if (invalidInteger(props.model, field)) {
      expanded.value = true
      nextTick(() => form.value?.$el.querySelector<HTMLInputElement>('input:invalid')?.reportValidity())
      return
    }
    if (!field.end) continue
    const start = filterValue(props.model, field)
    const end = filterValue(props.model, field, true)
    if (start && end && start > end) {
      updateFilter(props.model, field, end)
      updateFilter(props.model, field, start, true)
    }
  }
  expanded.value = false
  emit('search')
}

function resetFields() {
  window.clearTimeout(enterTimer)
  clearFilters(props.model, fields.value)
  expanded.value = false
}

defineExpose({resetFields})
</script>

<style scoped lang="scss">
.table-filters {
  --segment-padding: .625rem;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: .65rem 1rem;
  padding: .8rem 1rem;
  margin-bottom: var(--admin-space-3);
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);
  background: var(--glass-sheen), var(--glass-panel);
  backdrop-filter: var(--glass-panel-filter);
  box-shadow: var(--glass-shadow);
  container-type: inline-size;

  &.stack-actions { grid-template-columns: minmax(0, 1fr); }
  .filter-area { min-width: 0; height: auto; }
  .filter-grid {
    display: grid;
    grid-template-columns: repeat(var(--filter-columns), minmax(0, 1fr));
    gap: .875rem 1rem;
    padding: .25rem;
  }

  .filter-field {
    min-width: 0;
    display: flex;
    align-items: center;
    gap: .5rem;

    > label {
      flex-shrink: 0;
      font-size: var(--admin-font-sm);
      font-weight: 520;
      color: var(--admin-body);
    }
    &.has-value > label { color: var(--mac-blue); }
    &:has(input:invalid) > label { color: var(--admin-danger); }

    :deep(.el-input), :deep(.el-select), :deep(.el-date-editor) {
      min-width: 0;
      width: 100%;
    }
  }

  .filter-range :deep(.el-range-editor) {
    flex: 1 1 auto;
    .el-range-separator { color: var(--admin-muted); }
  }

  .filter-actions {
    display: flex;
    gap: .5rem;
    flex-wrap: wrap;
    align-items: center;
    justify-content: flex-end;
    .el-button { margin: 0; }
    .filter-more {
      &.is-active { border-color: var(--action-tone); }
      span {
        padding-inline: .3rem;
        margin-inline-start: .35rem;
        border-radius: .5rem;
        color: var(--el-color-white);
        background: var(--btn-primary-bg);
      }
    }
  }

  &.is-expanded {
    .filter-grid { padding-inline-end: .875rem; align-items: start; }
    .filter-field { flex-direction: column; align-items: stretch; }
    .filter-actions { border-top: 1px solid var(--admin-border); padding-top: .75rem; }
    @container (min-width: 550px) {
      .filter-range { grid-column: span 2; }
    }
  }
}

@container (width < 440px) {
  .table-filters .filter-actions {
    gap: .375rem;
    .el-button { flex: 1 1 auto; padding-inline: .45rem; }
  }
}
</style>
