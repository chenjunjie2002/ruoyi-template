<template>
  <view>
    <view v-show="showSearch" class="work-card">
      <view class="query-fields">
        <view v-for="field in visible" :key="field.key" :id="'field-' + field.key" class="query-field" :class="{'query-date': field.end}">
          <field-label :label="field.label" form/>
          <uni-datetime-picker v-if="field.end" type="daterange" :model-value="range(field)"
                               start-placeholder="开始时间" end-placeholder="结束时间" range-separator="至"
                               :calendar-extras="calendarOpen === field.key ? calendarExtras : emptyCalendar"
                               @show="showCalendar({key: field.key, range: range(field)})" @mask-click="calendarOpen = ''"
                               @calendar-click="previewRange" @month-switch="calendarMonthChanged" @retry="retryCalendar"
                               @change="setRange(field, $event)"/>
          <uni-data-checkbox v-else-if="field.kind === 'sys_normal_disable'" class="mac-options" mode="tag"
                             :model-value="draft[field.param] ?? ''" :localdata="field.options"
                             @update:model-value="updateFilter(draft, field, $event)"/>
          <uni-data-select v-else-if="field.options.length" :model-value="draft[field.param]" :localdata="field.options"
                           :placeholder="field.label" @update:model-value="updateFilter(draft, field, $event)"/>
          <uni-easyinput v-else :model-value="draft[field.param] || ''" :placeholder="field.label"
                         :type="field.kind === 'integer' ? 'number' : 'text'" confirm-type="search"
                         :error-message="invalid(field)" @update:model-value="updateFilter(draft, field, $event)"
                         @blur="updateFilter(draft, field, $event.detail.value)" @confirm="submit"/>
          <text v-if="invalid(field)" class="invalid" role="alert">{{ field.kind === 'decimal' ? '请输入有效的坐标' : '请输入最多 20 位的整数' }}</text>
        </view>
      </view>
      <view class="work-tools-row">
        <button class="mobile-action" :class="buttonActions.filter.tone" :aria-expanded="more" @click="more = !more">
          <uni-icons :type="buttonActions.filter.mobileIcon" size="18" color="var(--action-tone)"/>
          {{ more ? '收起' : '更多筛选' }}{{ !more && extra ? ' ' + extra : '' }}
        </button>
        <button class="mobile-action" :class="buttonActions.reset.tone" :disabled="loading" @click="reset">
          <uni-icons :type="buttonActions.reset.mobileIcon" size="18" color="var(--action-tone)"/>重置
        </button>
        <button class="mobile-action" :class="buttonActions.search.tone" :disabled="loading" @click="submit">
          <uni-icons :type="buttonActions.search.mobileIcon" size="18" color="var(--action-tone)"/>搜索
        </button>
      </view>
    </view>
    <view v-if="!more || !showSearch" class="work-tools-row">
      <button v-for="chip in chips" :key="chip.field.key" class="mobile-action" :disabled="loading"
              :aria-label="'移除' + chip.field.label" @click="remove(chip.field)">
        {{ chip.field.label }} · {{ chip.value }} <uni-icons type="closeempty" size="16" color="inherit"/>
      </button>
    </view>
    <view class="work-tools-row">
      <button class="mobile-action" :class="buttonActions.search.tone" :aria-expanded="showSearch" @click="showSearch = !showSearch">
        <uni-icons :type="buttonActions.search.mobileIcon" size="18" color="var(--action-tone)"/>{{ showSearch ? '隐藏筛选' : '显示筛选' }}
      </button>
      <button class="mobile-action" :class="buttonActions.columns.tone" :aria-expanded="columns" @click="columns = !columns">
        <uni-icons :type="buttonActions.columns.mobileIcon" size="18" color="var(--action-tone)"/>显隐列
      </button>
      <slot/>
    </view>
    <view v-if="columns" class="work-card">
      <checkbox-group class="work-tools-row" @change="toggle">
        <label v-for="field in columnOptions" :key="field.key" class="column">
          <checkbox :value="field.key" :checked="!excluded.includes(field.key)" :disabled="field.key === columnOptions[0].key"/>
          {{ field.label }}
        </label>
      </checkbox-group>
      <button class="mobile-action" :class="buttonActions.reset.tone" @click="save([])">恢复默认</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import {computed, nextTick, ref, type ComputedRef, type Ref} from 'vue'
import {filterFields, filterValue, updateFilter, invalidInteger, clearFilters, type FilterField, type FilterOption} from '@shared/table-filters'
import {activeFilter, quickFilters} from '@shared/utils/query'
import {regionLevels} from '@shared/ui-fields'
import type {DictOption} from '@/store/modules/dict'
import {buttonActions, statusTone} from '@shared/button-actions'
import FieldLabel from '@/components/FieldLabel.vue'
import {useUserStore} from '@/store'
import {locateField, toast} from '@/utils/common'
import {useWorkCalendar, type WorkCalendar} from '@/utils/workCalendar'

/** 地区、文件和任务列表筛选状态。 */
interface Props {
  /** 列表类型。 */
  resource: 'files' | 'uploads' | 'region'
  /** 地区状态选项。 */
  statuses?: DictOption[]
  /** 当前已应用条件。 */
  applied: Record<string, string>
  /** 是否在回收站分类。 */
  trash?: boolean
  /** 请求期间暂停提交。 */
  loading?: boolean
  /** 当前隐藏的可选列。 */
  excluded: string[]
}
const props: Readonly<Props> = defineProps<Props>()
const emit: {
  /** 提交新的筛选条件。 */
  (event: 'search', value: Record<string, string>, reset: boolean): void
  /** 保存隐藏列。 */
  (event: 'update:excluded', value: string[]): void
} = defineEmits<{
  search: [value: Record<string, string>, reset: boolean]
  'update:excluded': [value: string[]]
}>()
const {calendarOpen, calendarExtras, emptyCalendar, showCalendar, calendarMonthChanged, previewRange, retryCalendar}: WorkCalendar = useWorkCalendar()
const more: Ref<boolean> = ref<boolean>(false)
const showSearch: Ref<boolean> = ref<boolean>(true)
const columns: Ref<boolean> = ref<boolean>(false)
const draft: Ref<Record<string, string>> = ref<Record<string, string>>({...props.applied})
const fields: ComputedRef<FilterField[]> = computed<FilterField[]>((): FilterField[] =>
  filterFields(props.resource).filter((field: FilterField): boolean => field.key !== 'trashTime' || !!props.trash)
    .map((field: FilterField): FilterField => {
      if (field.kind === 'sys_normal_disable') {
        const options: DictOption[] = [...(props.statuses || []), {value: '', text: '全部'}]
        return {...field, options: options.map((item: DictOption): DictOption & {tagClass: string} => ({...item, tagClass: statusTone(item.text)}))}
      }
      if (field.kind !== 'regionLevel') return field
      return {...field, options: regionLevels.map(({value, label}: {value: number; label: string}): FilterOption =>
        ({value: String(value), text: label}))}
    }))
const visible: ComputedRef<FilterField[]> = computed<FilterField[]>((): FilterField[] => more.value ? fields.value : quickFilters(fields.value))
const extra: ComputedRef<number> = computed<number>((): number => fields.value.filter(
  (field: FilterField): boolean => field.quick < 0 && activeFilter(draft.value, field)).length)
/** 列设置和筛选摘要的显示数据。 */
type Column = Pick<FilterField, 'key' | 'label'>
/** 当前筛选项及其显示文本。 */
type Chip = {field: FilterField; value: string}
const columnOptions: ComputedRef<Column[]> = computed<Column[]>((): Column[] => props.resource !== 'uploads'
  ? fields.value.filter((field: FilterField): boolean => !['fileId', 'ownerId'].includes(field.key))
  : [...fields.value, {key: 'speed', label: '上传速度'}, {key: 'remaining', label: '剩余时间'}])
const storageKey: string = 'work-columns:' + useUserStore().id + ':' + props.resource
const chips: ComputedRef<Chip[]> = computed<Chip[]>((): Chip[] => fields.value
  .filter((field: FilterField): boolean => activeFilter(props.applied, field) && (!showSearch.value || field.quick < 0 || !same(field)))
  .map((field: FilterField): Chip => {
    const from: string = filterValue(props.applied, field)
    const value: string = field.end ? from.slice(0, 10) + ' 至 ' + filterValue(props.applied, field, true).slice(0, 10)
      : field.options.find((option: FilterOption): boolean => option.value === from)?.text || from
    return {field, value}
  }))

const cached: unknown = uni.getStorageSync(storageKey)
if (Array.isArray(cached)) emit('update:excluded', cached.filter((key: unknown): key is string =>
  typeof key === 'string' && key !== fields.value[0].key))

/**
 * 比较单项草稿和已提交条件。
 *
 * @param field - 待检查字段
 * @returns 当前值是否一致
 */
function same(field: FilterField): boolean {
  return draft.value[field.param] === props.applied[field.param] && (!field.end || draft.value[field.end] === props.applied[field.end])
}

/**
 * 取日期选择器需要的自然日起止日。
 *
 * @param field - 日期字段
 * @returns 不含时分秒的日期区间
 */
function range(field: FilterField): string[] {
  return draft.value[field.param] ? [draft.value[field.param].slice(0, 10), draft.value[field.end]?.slice(0, 10)] : []
}

/**
 * 选择整日区间，含首尾。
 *
 * @param field - 日期字段
 * @param dates - 选择器返回的日期
 */
function setRange(field: FilterField, dates: string[] | string): void {
  calendarOpen.value = ''
  clearFilters(draft.value, [field])
  if (!Array.isArray(dates) || dates.length !== 2) return
  draft.value[field.param] = dates[0] + ' 00:00:00'
  draft.value[field.end] = dates[1] + ' 23:59:59'
}

/**
 * 按输入类型检查整数和地区坐标。
 *
 * @param field - 当前筛选项
 * @returns 当前草稿是否无效
 */
function invalid(field: FilterField): boolean {
  const value: string = filterValue(draft.value, field)
  if (field.kind !== 'decimal' || !value) return invalidInteger(draft.value, field)
  const limit: number = field.key === 'centerLongitude' ? 180 : 90
  return !/^-?\d+(\.\d+)?$/.test(value) || Math.abs(Number(value)) > limit
}

/** 在输入框更新并失焦后按最终值提交。 */
async function submit(): Promise<void> {
  await nextTick()
  if (props.loading) return
  const bad: FilterField | undefined = fields.value.find(invalid)
  if (bad) {
    more.value = true
    return locateField(bad.key)
  }
  more.value = false
  emit('search', {...draft.value}, false)
}

/** 重置筛选和排序。 */
function reset(): void {
  more.value = false
  draft.value = {}
  emit('search', {}, true)
}

/**
 * 移除条件时保留其他尚未提交的修改。
 *
 * @param field - 已生效的条件
 */
function remove(field: FilterField): void {
  const applied: Record<string, string> = {...props.applied}
  if (same(field)) clearFilters(draft.value, [field])
  clearFilters(applied, [field])
  emit('search', applied, false)
}

/**
 * 解析当前勾选，名称列始终显示。
 *
 * @param event - 勾选事件
 */
function toggle(event: {detail: {value: string[]}}): void {
  save(columnOptions.value.slice(1).map((field: Column): string => field.key)
    .filter((key: string): boolean => !event.detail.value.includes(key)))
}

/**
 * 按账号和页面保存列偏好。
 *
 * @param keys - 隐藏列键名
 */
function save(keys: string[]): void {
  emit('update:excluded', keys)
  try {
    uni.setStorageSync(storageKey, keys)
  } catch {
    toast('本机无法保存列设置')
  }
}
</script>

<style scoped>
.query-fields { display: grid; gap: 12px; grid-template-columns: repeat(auto-fit, minmax(min(100%, 176px), 1fr)); }
.query-field { min-width: 0; }
.query-date { grid-column: 1 / -1; }
.column { display: flex; align-items: center; gap: 4px; min-height: 44px; }
.invalid { color: var(--btn-red); font-size: 13px; }
</style>
