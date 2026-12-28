<template>
  <!-- #ifdef MP-WEIXIN -->
  <page-meta :page-style="$appearance.pageStyle" :background-color="$appearance.navigationColor">
    <navigation-bar :background-color="$appearance.navigationColor" :front-color="$appearance.dark ? '#ffffff' : '#000000'"/>
  </page-meta>
  <!-- #endif -->
  <mobile-navigation title="节假日日历" back fallback-tab="/pages/work/index">
    <view class="work-panel">
      <view v-if="!authorized" class="page-state">{{ forbiddenMessage }}</view>
      <template v-else>
        <view class="work-tools-row calendar-bar">
          <button class="mobile-action" aria-label="上个月" :disabled="month === firstMonth" @click="move(-1)">
            <uni-icons type="left" color="var(--admin-fg)" size="19"/>
          </button>
          <picker mode="date" fields="month" :value="selected" :start="firstMonth + '-01'" :end="lastMonth + '-31'"
                  aria-label="选择年月" @change="pickMonth($event.detail.value)">
            <view class="month-title">{{ year }} 年 {{ date.getMonth() + 1 }} 月
              <uni-icons type="bottom" size="14" color="var(--admin-muted)"/>
            </view>
          </picker>
          <button class="mobile-action" aria-label="下个月" :disabled="month === lastMonth" @click="move(1)">
            <uni-icons type="right" color="var(--admin-fg)" size="19"/>
          </button>
          <button class="mobile-action" :class="buttonActions.detail.tone" @click="today">今天</button>
        </view>
        <view v-if="calendar?.syncedAt" class="work-tools-row summary">
          <text class="weekend">周末休息 {{ counts.weekend }} 天</text>
          <text class="rest">放假 {{ counts.rest }} 天</text>
          <text class="work">补班 {{ counts.work }} 天</text>
        </view>
        <view class="month-grid">
          <text v-for="name in weekdays" :key="name" class="weekday">{{ name }}</text>
          <button v-for="cell in cells" :key="cell.key" :id="'day-' + cell.key" class="calendar-cell"
                  :disabled="cell.disabled" :class="[cell.kind, {'other-month': cell.adjacent, selected: cell.key === selected}]"
                  :aria-label="cell.description" :aria-pressed="cell.key === selected" :tabindex="cell.key === selected ? 0 : -1"
                  @click="choose(cell.key)" @keydown="moveKey">
            <view class="date-number">{{ cell.day }}<text v-if="cell.mark" class="mark">{{ cell.mark }}</text></view>
            <text class="caption">{{ cell.caption }}</text>
          </button>
        </view>
        <view class="work-card selection" aria-live="polite">
          <text>{{ selection }}</text>
          <view v-if="error" class="work-tools-row">
            <text class="error">{{ error }}</text>
            <button class="mobile-action" :class="buttonActions.refresh.tone" :disabled="loading || syncing" @click="retry">
              <uni-icons :type="buttonActions.refresh.mobileIcon" color="var(--action-tone)" size="18"/>重试
            </button>
          </view>
          <text v-else-if="loading" class="muted">正在读取节假日安排…</text>
          <text v-else-if="calendar?.syncedAt" class="muted">同步于 {{ calendar.syncedAt.slice(0, 16).replace('T', ' ') }}</text>
          <text v-else-if="calendar" class="muted">尚未同步当年放假调休安排</text>
        </view>
        <view class="work-tools-row year-heading">
          <text>{{ year }} 年安排</text>
          <button v-if="canSync" class="mobile-action" :class="buttonActions.sync.tone" :disabled="loading || syncing"
                  :loading="syncing" @click="synchronize">
            <uni-icons v-if="!syncing" :type="buttonActions.sync.mobileIcon" color="var(--action-tone)" size="18"/>立即同步
          </button>
        </view>
        <view class="mobile-tabs">
          <button v-for="tab in tabs" :key="tab.key" class="mobile-tab" :class="{'is-current': agenda === tab.key}"
                  :aria-pressed="agenda === tab.key" @click="agenda = tab.key">{{ tab.label }}</button>
        </view>
        <scroll-view v-if="entries.length" scroll-y class="agenda" :scroll-into-view="anchor">
          <button v-for="entry in entries" :key="entry.day" :id="'period-' + entry.day" class="period"
                  :class="{ selected: entry.active }" :aria-pressed="entry.active" @click="choose(entry.day)">
            <text :class="entry.kind">{{ entry.tag }}</text>
            <view class="period-name"><text>{{ entry.name }}</text><text class="muted">{{ entry.date }}</text></view>
            <text class="muted">{{ entry.note }}</text>
          </button>
        </scroll-view>
        <view v-else-if="!loading && !error" class="page-state">{{ emptyText }}</view>
      </template>
    </view>
    <page-feedback/>
  </mobile-navigation>
</template>

<script setup lang="ts">
import {computed, nextTick, ref, shallowReactive, watch, type ComputedRef, type Ref} from 'vue'
import MobileNavigation from '@/components/MobileNavigation.vue'
import PageFeedback from '@/components/PageFeedback.vue'
import {apiClient} from '@/utils/request'
import {workTools} from '@/utils/constant'
import auth from '@/plugins/auth'
import modal from '@/plugins/modal'
import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {buttonActions} from '@shared/button-actions'
import {forbiddenMessage, isNotified} from '@shared/error-code'
import {
  createHolidaySource, dateKey, firstHolidayYear, lastHolidayYear, holidayPeriods, shortDate, festivalNames,
  type CalendarDay, type HolidayCalendar, type HolidayDay, type HolidaySource, type HolidayPeriod
} from '@shared/holiday'

/** 年表查看的三类安排。 */
type Agenda = 'schedule' | 'festivals' | 'terms'

/** 月历中的一个日期及其出勤和节日标记。 */
interface Cell {
  /** 本地日期，格式 YYYY-MM-DD。 */
  key: string
  /** 公历日号。 */
  day: number
  /** 日历标记使用的语义色。 */
  kind: CalendarDay['kind']
  /** 休班或节日标记。 */
  mark: CalendarDay['mark']
  /** 格内精简名称。 */
  caption: string
  /** 包含所有节日、节气和安排的可读日期。 */
  description: string
  /** 是否来自相邻月份。 */
  adjacent: boolean
  /** 是否超出支持年份。 */
  disabled: boolean
}

/** 年度安排中的一行。 */
interface Entry {
  /** 点击后定位的日期。 */
  day: string
  /** 调休、节日或节气文字。 */
  name: string
  /** 单日或连续区间。 */
  date: string
  /** 标签样式。 */
  kind: string
  /** 可读类型。 */
  tag: string
  /** 天数或星期。 */
  note: string
  /** 当前日期是否命中此安排。 */
  active: boolean
}

/** 周日起始的星期表头。 */
const weekdays: string[] = ['日', '一', '二', '三', '四', '五', '六']
/** 年度安排切换选项。 */
const tabs: {key: Agenda; label: string}[] = [
  {key: 'schedule', label: '放假调休'}, {key: 'festivals', label: '常见节日'}, {key: 'terms', label: '节气'}
]
const api: HolidayApi = createHolidayApi(apiClient())
const source: HolidaySource = createHolidaySource(api.getHolidayCalendar, shallowReactive)
const authorized: ComputedRef<boolean> = computed<boolean>((): boolean => auth.hasPermi(workTools.calendar.permission))
const canSync: ComputedRef<boolean> = computed<boolean>((): boolean => authorized.value && auth.hasPermi('tool:calendar:sync'))
const agenda: Ref<Agenda> = ref<Agenda>('schedule')
const syncing: Ref<boolean> = ref<boolean>(false)
const date: Ref<Date> = ref<Date>(new Date())
const selected: ComputedRef<string> = computed<string>((): string => dateKey(date.value))
const month: ComputedRef<string> = computed<string>((): string => selected.value.slice(0, 7))
const year: ComputedRef<number> = computed<number>((): number => date.value.getFullYear())
const firstMonth: string = firstHolidayYear + '-01'
const lastMonth: string = lastHolidayYear + '-12'
const calendar: ComputedRef<HolidayCalendar | undefined> = computed<HolidayCalendar | undefined>(
  (): HolidayCalendar | undefined => source.calendars.get(year.value))
const loading: ComputedRef<boolean> = computed<boolean>((): boolean => source.pending.has(year.value))
const error: ComputedRef<string | undefined> = computed<string | undefined>((): string | undefined => source.calendarErrors.get(year.value))
const cells: ComputedRef<Cell[]> = computed<Cell[]>((): Cell[] => monthCells(date.value, source.calendarDay))
const selection: ComputedRef<string> = computed<string>((): string => cells.value.find((cell: Cell): boolean =>
  cell.key === selected.value)?.description || selected.value)
type DayCounts = Record<'rest' | 'work' | 'weekend', number>
const counts: ComputedRef<DayCounts> = computed<DayCounts>((): DayCounts => {
  const result: DayCounts = {rest: 0, work: 0, weekend: 0}
  for (const cell of cells.value) {
    if (!cell.adjacent && (cell.kind === 'rest' || cell.kind === 'work' || cell.kind === 'weekend')) result[cell.kind]++
  }
  return result
})
const entries: ComputedRef<Entry[]> = computed<Entry[]>((): Entry[] => annualEntries(calendar.value?.days || [], agenda.value, selected.value))
const anchor: ComputedRef<string> = computed<string>((): string => {
  const target: Entry | undefined = entries.value.find((row: Entry): boolean => row.active)
    || entries.value.find((row: Entry): boolean => row.day.startsWith(month.value)) || entries.value[0]
  return target ? 'period-' + target.day : ''
})
const emptyText: ComputedRef<string> = computed<string>((): string => agenda.value === 'schedule' ? '暂无年度安排'
  : agenda.value === 'terms' ? '暂无节气' : '暂无节日')

watch([authorized, month], (): void => {
  if (authorized.value) void source.loadPanelDates(date.value)
}, {immediate: true})

/**
 * 将日期键转换为本地公历日期，避免小程序按 UTC 解析字符串。
 *
 * @param key - 形如 YYYY-MM-DD 的日期键
 * @returns 对应的本地日期
 */
function localDate(key: string): Date {
  const [y, m, d]: number[] = key.split('-').map(Number)
  return new Date(y, m - 1, d)
}

/**
 * 从周日开始补齐整周，保留相邻月份的可选日期。
 *
 * @param current - 当前选中日期
 * @param lookup - 年度日历的按日查询函数
 * @returns 当前月历所有可见日期
 */
function monthCells(current: Date, lookup: HolidaySource['calendarDay']): Cell[] {
  const y: number = current.getFullYear()
  const m: number = current.getMonth()
  const start: number = new Date(y, m, 1).getDay()
  const size: number = Math.ceil((start + new Date(y, m + 1, 0).getDate()) / weekdays.length) * weekdays.length
  return Array.from({length: size}, (_: unknown, offset: number): Cell => {
    const value: Date = new Date(y, m, 1 - start + offset)
    const key: string = dateKey(value)
    const info: CalendarDay = lookup(key)
    return {
      key, day: value.getDate(), kind: info.kind, mark: info.mark, caption: info.caption || info.label,
      description: [key, '星期' + weekdays[value.getDay()], info.description].filter(Boolean).join('  '),
      adjacent: m !== value.getMonth(), disabled: value.getFullYear() < firstHolidayYear || value.getFullYear() > lastHolidayYear
    }
  })
}

/**
 * 生成年度安排，节日、节气和调休可在同一天独立显示。
 *
 * @param days - 服务器返回的全年数据
 * @param kind - 年表分类
 * @param current - 选中的日期键
 * @returns 可点按定位的安排列表
 */
function annualEntries(days: HolidayDay[], kind: Agenda, current: string): Entry[] {
  if (kind === 'schedule') {
    return holidayPeriods(days).map((period: HolidayPeriod): Entry => ({
      day: period.date, name: period.name, active: period.date <= current && current <= period.end,
      tag: period.isOffDay ? '休' : '班', kind: period.isOffDay ? 'rest' : 'work', note: period.count + ' 天',
      date: shortDate(period.date) + (period.date === period.end ? '' : ' 至 ' + shortDate(period.end))
    }))
  }
  const terms: boolean = kind === 'terms'
  return days.map((day: HolidayDay): Entry => ({
    day: day.date, name: festivalNames(day, terms).join(' · '), tag: terms ? '节气' : '节',
    kind: terms ? 'term' : 'festival', active: current === day.date,
    date: shortDate(day.date), note: '星期' + weekdays[localDate(day.date).getDay()]
  })).filter((entry: Entry): boolean => !!entry.name)
}

/**
 * 切换年月时保留日号，遇到短月份时选择当月最后一天。
 *
 * @param current - 当前选中日期
 * @param y - 公历年
 * @param m - 从零开始的月序，允许跨年
 * @returns 超出年度范围时返回原日期
 */
function inMonth(current: Date, y: number, m: number): Date {
  const value: Date = new Date(y, m, Math.min(current.getDate(), new Date(y, m + 1, 0).getDate()))
  return value.getFullYear() >= firstHolidayYear && value.getFullYear() <= lastHolidayYear ? value : current
}

/** 选择今天。 */
function today(): void {
  date.value = new Date()
}

/**
 * 切换月历。
 *
 * @param offset - 目标月相对当前月的偏移量
 */
function move(offset: number): void {
  date.value = inMonth(date.value, year.value, date.value.getMonth() + offset)
}

/**
 * 处理原生年月选择。
 *
 * @param key - 年月选择器的值
 */
function pickMonth(key: string): void {
  const [y, m]: number[] = key.split('-').map(Number)
  date.value = inMonth(date.value, y, m - 1)
}

/**
 * 点按月历或年度安排时定位目标日。
 *
 * @param key - 目标日的本地日期键
 */
function choose(key: string): void {
  const value: Date = localDate(key)
  if (value.getFullYear() >= firstHolidayYear && value.getFullYear() <= lastHolidayYear) date.value = value
}

/**
 * 在 H5 用方向键、首尾键和翻页键移动单一焦点。
 *
 * @param event - 日期按钮收到的键盘事件
 * @returns 更新日期和键盘焦点后的任务
 */
async function moveKey(event: KeyboardEvent): Promise<void> {
  // #ifdef H5
  if (event.isComposing || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return
  const from: Date = date.value
  const offsets: Record<string, number> = {ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7, Home: -from.getDay(), End: 6 - from.getDay()}
  if (event.key === 'PageUp' || event.key === 'PageDown') move(event.key === 'PageUp' ? -1 : 1)
  else if (event.key in offsets) choose(dateKey(new Date(year.value, from.getMonth(), from.getDate() + offsets[event.key])))
  else return
  event.preventDefault()
  await nextTick()
  document.getElementById('day-' + selected.value)?.focus()
  // #endif
}

/** 失败后仅读取当前年度。 */
function retry(): void {
  if (authorized.value && !syncing.value) void source.loadHolidays(year.value, true)
}

/**
 * 仅允许有权限的手动同步，提交后重读当前年和已访问的上一年。
 *
 * @returns 同步与缓存更新结束后的任务
 */
async function synchronize(): Promise<void> {
  if (!canSync.value || syncing.value || loading.value) return
  const target: number = year.value
  syncing.value = true
  try {
    await api.syncHolidayCalendar(target)
    const years: number[] = [target]
    if (source.calendars.has(target - 1) || source.pending.has(target - 1)) years.push(target - 1)
    await Promise.all(years.map(async (value: number): Promise<void> => {
      await source.pending.get(value)
      await source.loadHolidays(value, true)
    }))
    if (source.calendarErrors.has(target)) modal.msgWarning('同步完成，请重新读取日历')
    else modal.msgSuccess(target + ' 年节假日已同步')
  } catch (failure: unknown) {
    if (!isNotified(failure)) modal.msgError(failure instanceof Error ? failure.message : '同步失败')
  } finally {
    syncing.value = false
  }
}
</script>

<style lang="scss" scoped>
@use '../../../../shared/platinum';

.calendar-bar, .summary, .year-heading { justify-content: space-between; }
.calendar-bar .mobile-action { padding: 0 5px; }
.month-title, .year-heading {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 17px;
  font-weight: 600;
  min-height: 44px;
}
.summary { font-size: 13px; margin: 8px 0; }
.month-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  margin: 0 -8px;
}
.weekday { text-align: center; padding: 10px 0; font-size: 13px; color: var(--admin-muted); }
.calendar-cell, .period, .mobile-tab {
  margin: 0;
  padding: 0;
  border-radius: 12px;
  font-weight: 500;
  color: var(--admin-fg);
  background: transparent;
  font-size: 15px;
  &::after { border: 0; }
  &:active { background: var(--control-pressed); }
  &:focus-visible { outline: 2px solid var(--admin-primary); outline-offset: -2px; }
}
.calendar-cell {
  padding: 7px 1px;
  font-variant-numeric: tabular-nums;
  &.other-month { color: var(--admin-muted); }
  &.selected { @include platinum.liquid-selection; }
}
.date-number { display: flex; align-items: center; justify-content: center; gap: 2px; }
.mark, .caption, .muted { font-size: 12px; }
.caption { display: block; min-height: 18px; overflow: hidden; white-space: nowrap; text-overflow: ellipsis; }
.muted, .weekend { color: var(--admin-muted); }
.rest, .error { color: var(--btn-red); }
.work { color: var(--btn-green); }
.festival { color: var(--btn-violet); }
.term { color: var(--btn-teal); }
.selection, .period-name { display: flex; flex-direction: column; gap: 5px; }
.selection { min-height: 78px; font-size: 14px; line-height: 1.55; }
.mobile-tabs { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px; margin-bottom: 8px; }
.agenda { height: 40vh; min-height: 160px; max-height: 420px; }
.period {
  display: grid;
  grid-template-columns: 38px 1fr auto;
  align-items: center;
  gap: 8px;
  width: 100%;
  padding: 10px;
  border-bottom: 1px solid var(--glass-line);
  &.selected { @include platinum.liquid-row; }
}
.period-name { min-width: 0; text-align: left; }
</style>
