import {computed, ref, shallowReactive, type Ref, type ComputedRef} from 'vue'
import {createHolidaySource, dateKey} from '@shared/holiday'
import {getHolidayCalendar} from '@/api/system/work'

/** 日历数据尚未加载时的空状态。 */
const emptyCalendar: {failed: number[]} = {failed: []}
/** 自然日上展示的日历标记。 */
type CalendarMark = {
  /** 日期标记类别。 */
  kind: string;
  /** 日历格子显示的短标记。 */
  mark: string;
  /** 日期提示标题。 */
  caption: string;
  /** 节日及调休说明。 */
  description: string
}
/** 区间选择器的节假日数据及加载失败信息。 */
type CalendarExtras = typeof emptyCalendar | (ReturnType<ReturnType<typeof createHolidaySource>['pickerInfo']> & {
  /** 按日期键索引的日历提示。 */
  marks: Record<string, CalendarMark>
})

/** 工作台日期区间的节假日和调休数据。 */
export interface WorkCalendar {
  /** 展开中的日期区间字段。 */
  calendarOpen: Ref<string>
  /** 当前显示月份的日期标注。 */
  calendarExtras: ComputedRef<CalendarExtras>
  /** 隐藏面板的空数据。 */
  emptyCalendar: typeof emptyCalendar
  /**
   * 打开日期面板并预取标注。
   *
   * @param field - 当前条件与已选日期
   */
  showCalendar(field: {key: string; range: string[]}): void
  /**
   * 切换所选月份。
   *
   * @param event - 目标年和月
   */
  calendarMonthChanged(event: {year: number; month: number}): void
  /**
   * 仅预览假期统计，不发出列表请求。
   *
   * @param event - 当前选择区间及点选日期
   */
  previewRange(event: {range: {before: string; after: string}; fulldate: string}): void
  /** 重新加载缺失的节假日。 */
  retryCalendar(): void
}

/**
 * 创建独立于其他列表的日期区间状态。
 *
 * @returns 本页面共用的日历标记和选择操作
 */
export function useWorkCalendar(): WorkCalendar {
  const holiday: ReturnType<typeof createHolidaySource> = createHolidaySource(getHolidayCalendar, shallowReactive)
  const calendarOpen: Ref<string> = ref<string>('')
  const calendarMonth: Ref<string> = ref<string>(dateKey(new Date()).slice(0, 7))
  const previewDates: Ref<string[]> = ref<string[]>([])
  const inspectedDate: Ref<string> = ref<string>('')
  const calendarExtras: ComputedRef<CalendarExtras> = computed<CalendarExtras>((): CalendarExtras => {
    if (!calendarOpen.value) return emptyCalendar
    const [start = '', end = '']: typeof previewDates.value = previewDates.value
    const month: string = calendarMonth.value
    const year: number = Number(month.slice(0, 4))
    const info: ReturnType<typeof holiday.pickerInfo> = holiday.pickerInfo(year, start, end || start, inspectedDate.value)
    // 微信只向视图传当月标记，不把整年数据放入 setData。
    const marks: Record<string, CalendarMark> = {}
    for (const day of holiday.calendars.get(year)?.days ?? []) {
      if (!day.date.startsWith(month)) continue
      const {kind, mark, caption, description}: ReturnType<typeof holiday.calendarDay> = holiday.calendarDay(day.date)
      if (kind) marks[day.date] = {kind, mark, caption, description}
    }
    // 单日已展示完整日期；跨日保留焦点日期，便于区分首尾的休班安排。
    const detail: string = start && (!end || end === start) ? holiday.calendarDay(start).description : info.detail
    return {...info, marks, detail}
  })

  /**
   * 加载当前日期筛选项的区间和日历面板数据。
   *
   * @param field - 正在编辑的日期区间筛选项
   */
  function showCalendar(field: {key: string; range: string[]}): void {
    calendarOpen.value = field.key
    previewDates.value = field.range
    const [start = '', end = '']: typeof field.range = field.range
    inspectedDate.value = end
    calendarMonth.value = (start || dateKey(new Date())).slice(0, 7)
    const [year, month]: number[] = calendarMonth.value.split('-').map(Number)
    holiday.loadPanelDates(new Date(year, month - 1, 1))
    if (start && end) void holiday.loadRange(start, end)
  }

  /**
   * 更新当前显示月份并补加载相邻日期的节假日信息。
   *
   * @param event - 日历面板发出的 year 和 month
   */
  function calendarMonthChanged({year, month}: {year: number; month: number}): void {
    calendarMonth.value = dateKey(new Date(year, month - 1, 1)).slice(0, 7)
    holiday.loadPanelDates(new Date(year, month - 1, 1))
  }

  /**
   * 预览点选日期与起止区间，暂不提交筛选。
   *
   * @param event - 包含 range 和 fulldate 的选日事件
   */
  function previewRange({range, fulldate}: {range: {before: string; after: string}; fulldate: string}): void {
    const {before, after}: typeof range = range
    inspectedDate.value = fulldate
    previewDates.value = after ? [before, after].sort() : [before]
    if (after) void holiday.loadRange(previewDates.value[0], previewDates.value[1])
  }

  /** 按当前显示月份重试加载缺失年度的日历数据。 */
  function retryCalendar(): void {
    const [year, month]: number[] = calendarMonth.value.split('-').map(Number)
    for (const failed of calendarExtras.value.failed) void holiday.loadHolidays(failed, true)
    holiday.loadPanelDates(new Date(year, month - 1, 1))
  }
  return {calendarOpen, calendarExtras, emptyCalendar, showCalendar, calendarMonthChanged, previewRange, retryCalendar}
}
