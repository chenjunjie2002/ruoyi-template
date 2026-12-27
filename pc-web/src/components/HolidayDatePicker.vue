<template>
  <el-date-picker ref="picker" v-bind="$attrs" :type="type" :model-value="modelValue" :value-format="valueFormat"
                  popper-class="filter-range-panel" :popper-options="rangePopper" :single-panel="range && singleMonth"
                  :default-time="type === 'datetimerange' ? dayBounds : undefined"
                  @update:model-value="commit" @keydown="onPickerKey"
                  @visible-change="open" @panel-change="panelChange($event)" @calendar-change="select">
    <template v-if="range" #sidebar>
      <section ref="tools" class="holiday-tools" aria-label="假期与休班">
        <div v-if="info.periods.length" class="holiday-presets" role="group" aria-label="按假期选择">
          <span>{{ info.year }} 年假期</span>
          <button v-for="period in info.periods" :key="period.date" type="button"
                  :aria-pressed="period.active" :title="period.title" :aria-label="period.title"
                  @mousedown.prevent @click="choose(period.date, period.end)">
            {{ period.name }}
          </button>
        </div>
        <div class="holiday-info" aria-live="polite">
          <span v-if="start && !end" class="holiday-guide">请选择结束日期</span>
          <span v-else-if="!info.summary && !info.status" class="calendar-key">
            <b>休</b> 放假　<b>班</b> 补班
          </span>
          <span v-if="info.summary" class="holiday-summary">{{ info.summary }}</span>
          <span v-if="info.detail && !info.status" class="holiday-detail">{{ info.detail }}</span>
          <span v-if="info.status">{{ info.status }}</span>
          <button v-if="info.failed.length" type="button" @mousedown.prevent @click="retry">重试</button>
        </div>
      </section>
    </template>
    <template #default="cell">
      <div v-if="cell.renderText != null || Number(cell.text) > 31" class="el-date-table-cell">
        <span class="el-date-table-cell__text">{{ cell.renderText ?? cell.text }}</span>
      </div>
      <div v-else v-for="day in [mark(cell)]" :key="cell.text" class="el-date-table-cell holiday-cell"
           :class="day.kind"
           :title="day.description" @pointerenter="inspect(cell)" @pointerleave="hover = ''">
        <span class="el-date-table-cell__text">{{ cell.renderText ?? cell.text }}</span>
        <span v-if="day.kind === 'rest' || day.kind === 'work'" class="day-mark" :class="day.kind"
              :aria-label="day.description">{{ day.mark }}</span>
        <span v-if="day.caption" class="festival-label" :aria-label="day.festival">{{ day.caption }}</span>
      </div>
    </template>
  </el-date-picker>
</template>

<script setup lang="ts">
import type {Ref, ComputedRef} from 'vue'
import {dayjs} from 'element-plus'
import {useEventListener, useMediaQuery} from '@vueuse/core'
import {dateKey, type PickerInfo, type CalendarDay} from '@shared/holiday'
import {calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo} from '@/utils/holiday'

defineOptions({inheritAttrs: false})
/** 日历输入值、日期格式和选择模式。 */
interface Props {
  /** 选中的日期或区间。 */
  modelValue?: string | string[] | null
  /** 绑定值使用的日期格式。 */
  valueFormat?: string
  /** 单日或区间及是否包含时间。 */
  type: 'date' | 'datetime' | 'daterange' | 'datetimerange'
}
const props: Readonly<Props> = defineProps<Props>()
const singleMonth: ReturnType<typeof useMediaQuery> = useMediaQuery('(max-width: 768px)')
/** 区间选择浮层接近视口边界时的位置修正配置。 */
const rangePopper: { modifiers: { name: string; options: { altAxis: boolean; padding: number; tether: boolean } }[] } = {modifiers: [{name: 'preventOverflow', options: {altAxis: true, padding: 8, tether: false}}]}
/** 选择整日区间时默认使用的起止时刻。 */
const dayBounds: [Date, Date] = [new Date(2000, 0, 1), new Date(2000, 0, 1, 23, 59, 59)]
const range: ComputedRef<boolean> = computed<boolean>((): boolean => props.type === 'daterange' || props.type === 'datetimerange')
/** 同步所选的单个日期、区间或清空值。 */
const emit: (event: 'update:modelValue', value: string | string[] | null) => void = defineEmits(['update:modelValue'])
const picker: Ref<{
  /** 请求底层日期选择器关闭浮层。 */
  handleClose(): void
} | undefined> = ref<{
  /** 请求底层日期选择器关闭浮层。 */
  handleClose(): void
}>()
const year: Ref<number> = ref<number>(new Date().getFullYear())
const start: Ref<string> = ref<string>('')
const end: Ref<string> = ref<string>('')
const hover: Ref<string> = ref<string>('')
const info: ComputedRef<PickerInfo> = computed<PickerInfo>((): PickerInfo => pickerInfo(year.value, start.value, end.value, hover.value || end.value || start.value))

/**
 * 切换展示年度并补读面板对应的节假日。
 *
 * @param dates - 当前面板日期或双面板日期数组
 */
function panelChange(dates: Date[] | Date): void {
  year.value = (Array.isArray(dates) ? dates[0] : dates).getFullYear()
  hover.value = ''
  void loadPanelDates(dates)
}

/**
 * 按组件的绑定格式解析日期文本或日期区间。
 *
 * @param value - 单个日期值或起止值
 * @returns 依次解析出的日期对象
 */
function parseValue(value: string | string[] | null | undefined): Date[] {
  return [value || []].flat().map((item: string): Date => dayjs(item, props.valueFormat).toDate())
    .filter((date: Date): boolean => Number.isFinite(date.getTime()))
}

// 区间编辑器会在面板关闭前连续写入值。Esc 同时覆盖输入框和传送到 body 的日历面板。
const tools: Ref<HTMLElement | undefined> = ref<HTMLElement>()
let initialRange: string[] | null | undefined
useEventListener((): HTMLElement | null | undefined => tools.value?.closest<HTMLElement>('.el-picker-panel'), 'keydown', onPickerKey, {capture: true})

/**
 * 处理日期面板内的键盘操作，取消时恢复打开前的选择。
 *
 * @param event - 输入框或外部面板的键盘事件
 */
function onPickerKey(event: KeyboardEvent): void {
  if (initialRange === undefined || event.isComposing || event.repeat) return
  // 手选第二个日期后焦点会留在日期格，此时区间已经写入草稿。月份、时间与快捷按钮仍由组件处理。
  const confirm: boolean | "" = event.key === 'Enter' && start.value && end.value
      && event.target instanceof Element && event.target.matches('.el-date-table td')
  if (!confirm && event.key !== 'Escape') return
  event.preventDefault()
  event.stopPropagation()
  if (!confirm) commit(initialRange)
  initialRange = undefined
  picker.value?.handleClose()
}

/**
 * 在面板开启时记录原选择，关闭时清除临时范围和悬停日期。
 *
 * @param visible - 面板当前是否可见
 */
function open(visible: boolean): void {
  if (!visible) {
    initialRange = undefined
    hover.value = ''
    return
  }
  if (range.value) initialRange = Array.isArray(props.modelValue) ? [...props.modelValue] : null
  const dates: Date[] = parseValue(props.modelValue)
  panelChange(dates.length ? dates : [new Date()])
  select(dates)
}

/**
 * 更新预览的起止日期并清除悬停标记。
 *
 * @param dates - 按选择顺序排列的日期
 */
function select(dates: (Date | string | null)[]): void {
  start.value = dateKey(dates[0])
  end.value = dateKey(dates[1])
  hover.value = ''
  if (start.value && end.value) void loadRange(start.value, end.value)
}

/**
 * 同步选择器内部日期并通知父组件更新绑定值。
 *
 * @param value - 本次提交的日期或日期区间
 */
function commit(value: string | string[] | null): void {
  select(parseValue(value))
  emit('update:modelValue', value)
}

/**
 * 将假期快捷区间写入当前筛选草稿。
 *
 * @param from - 假期开始日期
 * @param to - 假期结束日期
 */
function choose(from: string, to: string): void {
  // 与手选区间写入同一个筛选草稿，仍由搜索按钮提交。
  const partial: boolean | "" = start.value && !end.value
  const datesOnly: boolean = props.type === 'daterange'
  const format: string = props.valueFormat || (datesOnly ? 'YYYY-MM-DD' : 'YYYY-MM-DD HH:mm:ss')
  commit([dayjs(from).startOf('day').format(format), dayjs(to).endOf('day').format(format)])
  if (partial || datesOnly) picker.value?.handleClose()
}

/** 重新获取失败年度的数据并补齐当前面板所需日期。 */
function retry(): void {
  for (const value of info.value.failed) void loadHolidays(value, true)
  void loadPanelDates(new Date(year.value, 0, 1))
}

/** 提取日期键所需的日历单元格信息。 */
type Cell = {
  /** 用于生成日期键的日期对象。 */
  dayjs?: {
  /**
   * 按日期格式生成日历单元格的日期文本。
   *
   * @param pattern - 日期格式模板
   * @returns 格式化后的日期
   */
  format(pattern: string): string
}
}
/**
 * 根据单元格公历日期读取日历标记。
 *
 * @param cell - 日期选择器的单元格
 * @returns 对应日期的节假日信息
 */
function mark(cell: Cell): CalendarDay {
  return calendarDay(cell.dayjs?.format('YYYY-MM-DD') ?? '')
}
/**
 * 更新用于展示详情的悬停日期。
 *
 * @param cell - 当前指向的日期格
 */
function inspect(cell: Cell): void {
  hover.value = cell.dayjs?.format('YYYY-MM-DD') ?? ''
}
</script>

<style scoped lang="scss">
@use '../../../shared/platinum';

.holiday-tools {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 7px;
  padding: 10px var(--calendar-gutter);
  color: var(--admin-muted);
  border-bottom: 1px solid var(--glass-line);
  background: linear-gradient(112deg, var(--accent-wash), transparent 65%);
  border-radius: var(--admin-panel-radius) var(--admin-panel-radius) 0 0;

  button {
    padding-inline: 10px;
    color: var(--btn-blue);
    font: inherit;
    font-weight: 550;
    background: var(--glass-panel);
    border: 1px solid var(--glass-line);
    min-height: var(--calendar-control);
    min-width: 44px;
    border-radius: 10px;
    cursor: pointer;
    flex: none;
    &:hover:not([aria-pressed=true]) { @include platinum.liquid-hover(10px); }
    &[aria-pressed=true] { @include platinum.liquid-selection; }
  }
}
.holiday-presets {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  line-height: 1.4;
  flex-wrap: wrap;
  white-space: nowrap;
  > span { font-weight: 550; padding-right: 4px; }
}
.holiday-info {
  display: flex;
  gap: 4px 12px;
  flex-wrap: wrap;
  align-items: center;
  line-height: 1.5;
  min-height: 20px;
  font-size: 12px;
}
.calendar-key b { color: var(--btn-green); font-weight: 650; }
.calendar-key b + b { color: var(--btn-yellow); }
.holiday-summary { color: var(--admin-fg); font-variant-numeric: tabular-nums; font-weight: 550; }
.holiday-detail { color: var(--btn-violet); }
.holiday-info .holiday-guide { color: var(--btn-blue); font-weight: 550; }

.el-date-table-cell.holiday-cell {
  display: grid;
  grid-template-columns: minmax(0,1fr) 24px minmax(11px,1fr);
  grid-template-rows: 26px 15px;
  align-content: center;
  height: 42px;
  padding: 0;
  align-items: center;
  .el-date-table-cell__text {
    grid-area: 1 / 2;
    position: static;
    transform: none;
    width: 24px;
    height: 24px;
    line-height: 24px;
    border-radius: 9px;
    font-size: 13px;
    font-weight: 550;
    font-variant-numeric: tabular-nums;
  }
  .day-mark {
    grid-area: 1 / 3;
    place-self: start center;
    font-size: 10px;
    line-height: 1.4;
    font-weight: 650;
    color: var(--btn-green);
    &.work { color: var(--btn-yellow); }
  }
  .festival-label {
    grid-area: 2 / 1 / 3 / -1;
    min-width: 0;
    text-align: center;
    color: var(--btn-violet);
    font-size: 11px;
    line-height: 15px;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}
@media (max-width: 768px) {
  .holiday-tools { gap: 4px; padding-block: 6px; }
  .holiday-presets {
    display: grid;
    grid-template-columns: repeat(4, minmax(0, 1fr));
    gap: 4px;
    > span { font-size: 12px; padding: 0; text-align: center; }
    button { padding-inline: 3px; }
  }
  .holiday-info { min-height: 40px; align-content: center; }
  .holiday-info .holiday-detail { flex-basis: 100%; }
  .el-date-table-cell.holiday-cell { height: 44px; }
}
@media (max-width: 370px) {
  .el-date-table-cell.holiday-cell .festival-label { font-size: 10px; letter-spacing: -.06em; }
}
@media (max-width: 768px) and (max-height: 640px) {
  .holiday-tools { padding-block: 4px; }
  .holiday-presets button { min-height: 34px; }
}
</style>
