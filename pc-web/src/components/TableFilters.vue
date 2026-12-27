<template>
  <el-form ref="form" :model="draft" inline class="table-filters" :aria-busy="loading"
           :class="{ 'is-expanded': expanded, 'stack-actions': stacked, 'has-edits': hasEdits }"
           :style="{ '--filter-columns': columnCount }"
           @submit.prevent @keydown.enter.capture="onEnter" @keydown.enter.stop>
    <el-scrollbar :max-height="expanded ? 'min(40dvh, 27rem, max(6rem, var(--filter-limit, 40dvh)))' : undefined" class="filter-area">
      <div class="filter-grid" :id="id">
        <div v-for="item in visible" :key="item.key" class="filter-field"
             :class="{ 'filter-range': item.end, 'has-value': active(draft, item) }">
          <span v-if="isRadio(item)" class="filter-label" :id="id + item.key">{{ item.label }}</span>
          <label v-else class="filter-label" :for="id + item.key">{{ item.label }}</label>
          <holiday-date-picker v-if="item.end" type="datetimerange" popper-class="filter-range-panel"
                          :id="[id + item.key, id + item.key + '-end']"
                          :model-value="rangeValue(item)" clearable
                          start-placeholder="开始时间" end-placeholder="结束时间" range-separator="至"
                          :format="width < 550 ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss'"
                          value-format="YYYY-MM-DD HH:mm:ss"
                          @update:model-value="setRange(item, $event)"/>
          <el-input v-else-if="['text', 'integer', 'decimal', 'context'].includes(item.kind)"
                    :id="id + item.key" :disabled="item.kind === 'context'" clearable
                    :inputmode="item.kind === 'integer' ? 'numeric' : item.kind === 'decimal' ? 'decimal' : 'text'"
                    :pattern="item.kind === 'integer' ? '-?[0-9]{1,20}' : undefined"
                    :aria-invalid="invalidInteger(draft, item)"
                    :model-value="filterValue(draft, item)"
                    :placeholder="'请输入' + item.label"
                    @update:model-value="edit(item, $event)"/>
          <el-radio-group v-else-if="isRadio(item)" :aria-labelledby="id + item.key"
                          :model-value="filterValue(draft, item)"
                          @update:model-value="edit(item, $event)">
            <el-radio v-for="option in item.options" :class="statusTone(option.text)" :key="option.value" :value="option.value">
              {{ option.text }}
            </el-radio>
            <el-radio value="" class="tone-gray">全部</el-radio>
          </el-radio-group>
          <el-select v-else :id="id + item.key" :aria-label="item.label"
                     :clearable="item.kind !== 'dictTypes'" :filterable="item.options.length > 6"
                     :placeholder="'请选择' + item.label"
                     :model-value="filterValue(draft, item) || undefined"
                     @update:model-value="edit(item, $event)">
            <el-option v-for="option in item.options" :key="option.value" :value="option.value" :label="option.text"/>
          </el-select>
        </div>
      </div>
    </el-scrollbar>
    <div class="filter-actions">
      <slot/>
      <async-button v-if="fields.length > compact.length" :aria-controls="id" :aria-expanded="expanded"
                 class="filter-more"
                 :kind="expanded ? 'collapse' : 'filter'" @click="expanded = !expanded">
        {{ expanded ? '收起' : '更多筛选' }}<span v-if="hiddenCount && !expanded" class="filter-count">{{ hiddenCount }}</span>
      </async-button>
      <async-button kind="reset" :disabled="loading" @click="reset"/>
      <async-button kind="search" :loading="loading" :title="hasEdits ? '搜索以应用修改' : undefined" @click="search"/>
    </div>
    <el-scrollbar v-if="!expanded && summary.length" class="filter-summary" max-height="6rem">
      <div class="filter-applied" role="group" aria-label="已应用的其他筛选条件">
        <div v-for="{field, text} in summary" :key="field.key" class="condition">
          <span>{{ field.label }}</span>
          <strong v-if="text" :title="text">{{ text }}</strong>
          <button type="button" :disabled="loading" :aria-label="'移除' + field.label + '筛选'" title="移除此条件"
                  @click="removeCondition(field, $event)">
            <el-icon aria-hidden="true"><Close/></el-icon>
          </button>
        </div>
      </div>
    </el-scrollbar>
  </el-form>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef} from 'vue'
import {activeFilter as active, quickFilters, radioFilter} from '@shared/utils/query'
import {statusTone} from '@shared/button-actions'
import {useId} from 'vue'
import HolidayDatePicker from '@/components/HolidayDatePicker.vue'
import {useElementSize} from '@vueuse/core'
import {type FilterField as Filter, type FilterOption, type FilterResource, clearFilters, filterFields, filterLabelOnly, filterValue, invalidInteger, updateFilter} from '@shared/table-filters'

/** 已应用的筛选项和显示摘要。 */
type FilterSummary = {
  /** 对应的筛选字段。 */
  field: Filter,
  /** 已应用条件的摘要。 */
  text: string
}
/** 列表搜索组件所需的查询模型及字段选项。 */
interface Props {
  /** 列表查询是否进行中。 */
  loading?: boolean
  /** 共享筛选配置的资源标识。 */
  resource: FilterResource
  /** 绑定的业务查询对象。 */
  model: Record<string, unknown>
  /** 按字典标识组织的候选项。 */
  dicts?: Record<string, {
    /** 可提交的字典值。 */
    value: string,
    /** 字典显示名称。 */
    label: string
  }[]>
  /** 可选的字典类型。 */
  types?: {
    /** 字典名称。 */
    dictName?: string,
    /** 字典类型标识。 */
    dictType?: string
  }[]
  /** 本页不提供的筛选字段键。 */
  exclude?: string[]
}
const props: Props = defineProps<Props>()
const emit: ((evt: 'search') => void) & ((evt: 'reset') => void) = defineEmits<{
  /** 确认条件后请求搜索。 */
  search: [],
  /** 请求还原列表查询条件。 */
  reset: []
}>()
const form: Ref<{ $el: HTMLElement } | undefined> = ref<{ $el: HTMLElement }>()
const {width: measuredWidth}: ReturnType<typeof useElementSize> = useElementSize((): HTMLElement | undefined => form.value?.$el)
// v-show 隐藏时宽度是 0，保留原列数，避免重新显示时先切成单列再撑高列表。
const width: ComputedRef<number> = computed<number>((previous: number | undefined): number => measuredWidth.value || previous || 0)
const id: string = useId()
const expanded: Ref<boolean> = ref<boolean>(false)

// 表格、导出和分页继续使用上次提交的条件。草稿只保留改动项，undefined 表示主动清空。
const edits: Ref<Record<string, unknown>> = ref<Record<string, unknown>>({})
const draft: ComputedRef<Record<string, unknown>> = computed<Record<string, unknown>>((): Record<string, unknown> => ({...props.model, ...edits.value}))
const hasEdits: ComputedRef<boolean> = computed<boolean>((): boolean => Object.keys(edits.value).length > 0)
/**
 * 将规范化后的单个字段值写入筛选草稿。
 *
 * @param field - 字段定义
 * @param value - 输入值
 * @param end - 是否编辑区间结束值
 */
function edit(field: Filter, value: unknown, end: boolean = false): void {
  const key: string = end ? field.end : field.param
  const normalized: Record<string, unknown> = {}
  updateFilter(normalized, field, value, end)
  if (filterValue(normalized, field, end) === filterValue(props.model, field, end)) delete edits.value[key]
  else edits.value[key] = normalized[key]
}

// 关联入口（如操作人、字典类型）可直接切换查询范围，只同步受影响的字段。
watch((): Record<string, unknown> => ({...props.model}), (next: Record<string, unknown>, previous: Record<string, unknown>): void => {
  for (const key of Object.keys(edits.value)) {
    if (next[key] !== previous[key]) delete edits.value[key]
  }
})

/**
 * 从草稿内读取日期区间的两个端点。
 *
 * @param field - 日期筛选字段
 * @returns 起止值，未设置时为 null
 */
function rangeValue(field: Filter): [string, string] | null {
  const start: string = filterValue(draft.value, field)
  const end: string = filterValue(draft.value, field, true)
  return start && end ? [start, end] : null
}

/**
 * 写入或清除日期筛选的开始值与结束值。
 *
 * @param field - 日期筛选字段
 * @param range - 选择的日期区间或清空值
 */
function setRange(field: Filter, range: string | string[] | null): void {
  edit(field, range?.[0])
  edit(field, range?.[1], true)
}
const fields: ComputedRef<Filter[]> = computed<Filter[]>((): Filter[] => filterFields(props.resource).filter((field: Filter): boolean => !props.exclude?.includes(field.key)).map((field: Filter): Filter => {
  if (field.kind === 'dictTypes') {
    field.options = (props.types ?? []).map((type: { dictName?: string; dictType?: string }): FilterOption => ({value: type.dictType!, text: type.dictName!}))
  } else if (props.dicts?.[field.kind]) {
    field.options = props.dicts[field.kind].map(({value, label}: { value: string; label: string }): FilterOption => ({value: String(value), text: label}))
  }
  return field
}))
const quick: ComputedRef<Filter[]> = computed<Filter[]>((): Filter[] => quickFilters<Filter>(fields.value))
// 已读统计与较长的组合标签也占用行内宽度。
const availableWidth: ComputedRef<number> = computed<number>((): number => width.value - (props.resource === 'read' ? 175 : 0))
const compact: ComputedRef<Filter[]> = computed<Filter[]>((): Filter[] => {
  const count: 1 | 3 | 2 = availableWidth.value >= 1090 ? 3 : availableWidth.value >= 800 ? 2 : 1
  return quick.value.slice(0, count)
})
const visible: ComputedRef<Filter[]> = computed<Filter[]>((): Filter[] => expanded.value ? fields.value : compact.value)
const stacked: ComputedRef<boolean> = computed<boolean>((): boolean => expanded.value || availableWidth.value < 565)
const columnCount: ComputedRef<number> = computed<number>((): number => expanded.value ? Math.min(4, Math.max(1, Math.floor(width.value / 275))) : compact.value.length)

/**
 * 根据字段类型和候选项数量决定是否平铺单选。
 *
 * @param item - 筛选项定义
 * @returns 应使用单选组时为 true
 */
function isRadio(item: Filter): boolean {
  return radioFilter(item.kind, item.options.length)
}

const extra: ComputedRef<Filter[]> = computed<Filter[]>((): Filter[] => fields.value.filter((item: Filter): boolean => !compact.value.includes(item)))
const hiddenCount: ComputedRef<number> = computed<number>((): number => extra.value.filter((item: Filter): boolean => active(draft.value, item)).length)
// 仅概括收起的已应用条件。变更日志已有独立的操作人、操作编号标签。
const summary: ComputedRef<FilterSummary[]> = computed<FilterSummary[]>((): FilterSummary[] => extra.value.filter((field: Filter): boolean => active(props.model, field)
    && !(props.resource === 'changes' && ['actorId', 'operationId'].includes(field.key)))
    .map((field: Filter): FilterSummary => ({field, text: summaryText(field)})))

/**
 * 生成已应用条件的摘要，对敏感或长文本字段隐藏具体值。
 *
 * @param field - 已应用的筛选字段
 * @returns 可显示的条件值，仅展示字段名时为空字符串
 */
function summaryText(field: Filter): string {
  if (filterLabelOnly.has(field.key)) return ''
  const value: string = filterValue(props.model, field)
  if (!field.end) return field.options.find((option: FilterOption): boolean => option.value === value)?.text ?? value
  const end: string = filterValue(props.model, field, true)
  if (value.endsWith(' 00:00:00') && end.endsWith(' 23:59:59')) {
    const first: string = value.slice(0, 10), last: string = end.slice(0, 10)
    return first === last ? first : first + ' 至 ' + last
  }
  return [value, end].filter(Boolean).join(' 至 ')
}

/**
 * 移除一个已应用条件，保留其他未提交的输入。
 *
 * @param field - 需要移除的字段
 * @param event - 移除操作的触发事件
 */
function removeCondition(field: Filter, event: MouseEvent): void {
  if (props.loading) return
  window.clearTimeout(enterTimer)
  clearFilters(props.model, [field])
  if (!event.detail) form.value?.$el.querySelector<HTMLElement>('.filter-more')?.focus({preventScroll: true})
  emit('search')
}

let enterTimer: number | undefined
onBeforeUnmount((): void => window.clearTimeout(enterTimer))
onDeactivated((): void => window.clearTimeout(enterTimer))

/**
 * 合并回车搜索请求，避免输入法、下拉框或日期选择重复提交。
 *
 * @param event - 筛选区键盘事件
 */
function onEnter(event: KeyboardEvent): void {
  if (event.isComposing || event.keyCode === 229 || event.repeat || (event.target as Element).closest('button, textarea, .el-date-editor, .el-select')) return
  // 日期和下拉列表的回车只确认当前选值。文本搜索不冒泡，避免同时提交外层授权弹窗。
  window.clearTimeout(enterTimer)
  enterTimer = window.setTimeout(search, 0)
}

/** 检查筛选草稿后同步到查询模型并触发搜索。 */
function search(): void {
  if (props.loading) return
  window.clearTimeout(enterTimer)
  for (const field of fields.value) {
    if (invalidInteger(draft.value, field)) {
      expanded.value = true
      nextTick((): boolean | undefined => form.value?.$el.querySelector<HTMLInputElement>('input:invalid')?.reportValidity())
      return
    }
    if (!field.end) continue
    const start: string = filterValue(draft.value, field)
    const end: string = filterValue(draft.value, field, true)
    if (start && end && start > end) {
      setRange(field, [end, start])
    }
  }
  for (const [key, value] of Object.entries(edits.value)) {
    if (value === undefined) delete props.model[key]
    else props.model[key] = value
  }
  edits.value = {}
  expanded.value = false
  emit('search')
}

/** 清理筛选值、编辑草稿和待执行搜索，保留业务上下文。 */
function resetFields(): void {
  window.clearTimeout(enterTimer)
  edits.value = {}
  clearFilters(props.model, fields.value)
  expanded.value = false
}

/** 在可操作状态下通知父组件重置查询。 */
function reset(): void {
  if (!props.loading) emit('reset')
}

// 只有真正参与查询、且能由本表单重置的项目才提供恢复入口。
const resetApplied: ComputedRef<(() => void) | undefined> = computed<(() => void) | undefined>((): (() => void) | undefined => fields.value.some((field: Filter): boolean => active(props.model, field)) ? reset : undefined)
defineExpose({resetFields, resetApplied})
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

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

    > .filter-label {
      flex-shrink: 0;
      font-size: var(--admin-font-sm);
      font-weight: 520;
      color: var(--admin-body);
    }
    &.has-value > .filter-label, &:focus-within > .filter-label { color: var(--mac-blue); }
    &:has(input:invalid) > .filter-label { color: var(--admin-danger); }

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
    .filter-count {
      --tag-tone: var(--action-tone);
      padding-inline: .3rem;
      margin-inline-start: .35rem;
      line-height: 1.25;
      @include platinum.tag;
    }
  }

  &.has-edits .filter-actions [data-action=search]:not(.is-loading) {
    position: relative;
    &::after {
      @include platinum.status-dot;
      position: absolute;
      top: 3px;
      right: 3px;
      pointer-events: none;
    }
  }

  .filter-summary {
    grid-column: 1 / -1;
    min-width: 0;
    height: auto;
    border-top: 1px solid var(--glass-line);
  }

  .filter-applied {
    display: flex;
    flex-wrap: wrap;
    gap: .5rem;
    padding: .625rem .625rem 0 .25rem;
  }

  .condition {
    --tag-tone: var(--btn-blue);
    display: inline-flex;
    align-items: center;
    max-width: min(100%, 21rem);
    gap: .375rem;
    padding-inline-start: .625rem;
    @include platinum.tag;
    > span { flex: none; }
    strong {
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      color: var(--admin-fg);
      font-weight: 500;
      font-variant-numeric: tabular-nums;
    }
    button {
      display: grid;
      flex: none;
      place-items: center;
      border: 0;
      border-radius: inherit;
      background: transparent;
      color: var(--admin-muted);
      font-size: .875rem;
      height: 26px;
      width: 26px;
      padding: 0;
      cursor: pointer;
      &:is(:hover, :focus-visible):enabled { color: var(--btn-blue); background: var(--accent-wash); }
      &:focus-visible { outline: 2px solid var(--btn-blue); outline-offset: -2px; }
      &:disabled { cursor: wait; opacity: .5; }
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

@media (max-width: 768px), (pointer: coarse) {
  .table-filters .condition button { width: 44px; height: 44px; }
}
</style>
