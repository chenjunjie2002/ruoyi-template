<template>
  <main class="app-container holiday-page">
    <section ref="monthCard" class="month-card">
      <el-calendar v-model="selected">
        <template #header>
          <div class="month-bar">
            <div class="navigation">
              <el-button :icon="ArrowLeft" aria-label="上个月" :disabled="firstMonth" @click="move(-1)"/>
              <el-select :model-value="year" aria-label="选择年份" class="year" @change="go($event, month)">
                <el-option v-for="value in years" :key="value" :label="value + ' 年'" :value="value"/>
              </el-select>
              <el-select :model-value="month" aria-label="选择月份" class="month" @change="go(year, $event)">
                <el-option v-for="value in 12" :key="value" :label="value + ' 月'" :value="value - 1"/>
              </el-select>
              <el-button :icon="ArrowRight" aria-label="下个月" :disabled="lastMonth" @click="move(1)"/>
              <el-button @click="date = new Date()">今天</el-button>
            </div>
            <div v-if="calendar?.syncedAt" class="legend">
              <span class="weekend" title="不含放假及补班的周六、周日">周末休息 {{ counts.weekend }} 天</span>
              <span class="rest">放假 {{ counts.rest }} 天</span>
              <span class="work">补班 {{ counts.work }} 天</span>
            </div>
          </div>
        </template>
        <template #date-cell="{data}">
          <button v-for="day in [calendarDay(data.day)]" :key="data.day" type="button" class="day" :class="day.kind"
                  :title="description(data.day, data.date, day.description)" :aria-label="description(data.day, data.date, day.description)"
                  :aria-pressed="data.isSelected" :disabled="outside(data.date)"
                  :tabindex="data.isSelected ? 0 : -1" @keydown="moveDay($event, data.date)">
            <span class="number">{{ data.date.getDate() }}</span>
            <strong v-if="day.mark">{{ day.mark }}</strong>
            <span v-if="day.label" class="label" :class="{'festival-name': day.festival, 'multi-name': day.compact.length}">
              <span class="full-name">{{ day.label }}</span>
              <span v-for="name in day.compact" :key="name" class="short-name">{{ name }}</span>
            </span>
          </button>
        </template>
      </el-calendar>
      <footer aria-live="polite">
        <span class="selection">{{ selection }}</span>
        <span v-if="error" role="status" class="error">
          {{ error }}
          <el-button link type="primary" @click="loadHolidays(year, true)">重试</el-button>
        </span>
        <span v-else-if="loading">正在读取节假日安排…</span>
        <span v-else-if="calendar?.syncedAt">同步于 {{ calendar.syncedAt.slice(0, 16).replace('T', ' ') }}</span>
        <span v-else-if="calendar">尚未同步当年放假调休安排</span>
      </footer>
    </section>

    <aside ref="yearCard" class="year-card">
      <header>
        <h2>{{ year }} 年安排</h2>
        <async-button v-hasPermi="['tool:calendar:sync']" kind="sync" :disabled="loading" :action="synchronize"/>
      </header>
      <el-radio-group v-model="agenda" class="agenda-mode" aria-label="年度安排分类">
        <el-radio value="schedule">放假调休</el-radio>
        <el-radio value="festivals">常见节日</el-radio>
        <el-radio value="terms">节气</el-radio>
      </el-radio-group>
      <el-scrollbar v-if="agenda === 'schedule'" class="agenda" v-loading="loading">
        <button v-for="item in periods" :key="item.date" class="period" type="button"
                :class="{active: item.date <= currentDay && currentDay <= item.end}"
                :title="item.name" :data-day="item.date" :aria-pressed="item.date <= currentDay && currentDay <= item.end" @click="choose(item.date)">
          <span :class="item.isOffDay ? 'rest' : 'work'">{{ item.isOffDay ? '休' : '班' }}</span>
          <span class="period-name">{{ item.name }}
            <small>{{ shortDate(item.date) }}{{ item.end === item.date ? '' : ' 至 ' + shortDate(item.end) }}</small>
          </span>
          <small>{{ item.count }} 天</small>
        </button>
        <el-empty v-if="!loading && !periods.length" :image-size="72" description="暂无年度安排"/>
      </el-scrollbar>
      <el-scrollbar v-else :key="year + agenda" v-loading="loading" class="agenda">
        <button v-for="{day, name} in festivals" :key="day" class="period" type="button"
                :class="{active: day === currentDay}" :title="name" :data-day="day" :aria-pressed="day === currentDay" @click="choose(day)">
          <span v-if="agenda === 'terms'" class="term">节气</span>
          <span v-else class="festival">节</span>
          <span class="period-name">{{ name }}<small>{{ shortDate(day) }}</small></span>
          <small>{{ weekdayName.format(new Date(day + 'T12:00:00')) }}</small>
        </button>
        <el-empty v-if="!loading && !festivals.length" :image-size="72"
                  :description="agenda === 'terms' ? '暂无节气' : '暂无节日'"/>
      </el-scrollbar>
    </aside>
  </main>
</template>

<script setup lang="ts" name="Calendar">
import type {ComputedRef, Ref, WritableComputedRef} from 'vue'
import type {HolidayCalendar, HolidayDay, HolidayPeriod} from '@shared/holiday'
import modal from '@/plugins/modal'
import {ArrowLeft, ArrowRight} from '@element-plus/icons-vue'
import {festivalNames, firstHolidayYear, holidayPeriods, lastHolidayYear, shortDate} from '@shared/holiday'
import {calendarDay, calendarErrors, calendarLoading, calendars, loadHolidays, loadPanelDates, syncHolidays} from '@/utils/holiday'

/** 日历中的节日记录。 */
type Festival = {
  /** 节日对应的公历日期 */
  day: string,
  /** 节日名称 */
  name: string
}
/** 所选月份的工作和休息天数统计。 */
type DayCounts = {
  /** 周末天数 */
  weekend: number,
  /** 休息天数，含放假安排 */
  rest: number,
  /** 工作天数，含调休上班 */
  work: number
}

const monthCard: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const yearCard: Ref<HTMLElement | undefined> = ref<HTMLElement>()
const date: Ref<Date> = ref<Date>(new Date())
const agenda: Ref<string> = ref<string>('schedule')
/** 按本地日期生成中文星期名称的格式化器。 */
const weekdayName: Intl.DateTimeFormat = new Intl.DateTimeFormat('zh-CN', {weekday: 'long'})
const year: ComputedRef<number> = computed<number>((): number => date.value.getFullYear())
const month: ComputedRef<number> = computed<number>((): number => date.value.getMonth())
/** 从最新到最早排列的可选公历年份。 */
const years: number[] = Array.from({length: lastHolidayYear - firstHolidayYear + 1}, (_: unknown, i: number): number => lastHolidayYear - i)
const firstMonth: ComputedRef<boolean> = computed<boolean>((): boolean => year.value === firstHolidayYear && month.value === 0)
const lastMonth: ComputedRef<boolean> = computed<boolean>((): boolean => year.value === lastHolidayYear && month.value === 11)
const calendar: ComputedRef<HolidayCalendar | undefined> = computed<HolidayCalendar | undefined>((): HolidayCalendar | undefined => calendars.get(year.value))
const error: ComputedRef<string | undefined> = computed<string | undefined>((): string | undefined => calendarErrors.get(year.value))
const loading: ComputedRef<boolean> = computed<boolean>((): boolean => calendarLoading(year.value))
const selected: WritableComputedRef<Date> = computed<Date>({
  /**
   * 读取日历当前选中的日期。
   *
   * @returns 当前选中日期
   */
  get: (): Date => date.value,
  /**
   * 仅在目标年份受支持时切换日历选中日期。
   *
   * @param value - 新的选中日期
   */
  set(value: Date): void {
    if (!outside(value)) date.value = value
  }
})

/**
 * 将月份或日期补齐为两位。
 *
 * @param value - 月份或日期数值
 * @returns 补零后的两位文本
 */
const pad: (value: number) => string = (value: number): string => String(value).padStart(2, '0')
const currentMonth: ComputedRef<string> = computed<string>((): string => year.value + '-' + pad(month.value + 1))
const currentDay: ComputedRef<string> = computed<string>((): string => currentMonth.value + '-' + pad(date.value.getDate()))
const selection: ComputedRef<string> = computed<string>((): string => description(currentDay.value, date.value, calendarDay(currentDay.value).description))
const days: ComputedRef<HolidayDay[]> = computed<HolidayDay[]>((): HolidayDay[] => calendar.value?.days ?? [])
const festivals: ComputedRef<Festival[]> = computed<Festival[]>((): Festival[] => days.value
  .map((item: HolidayDay): Festival => ({day: item.date, name: festivalNames(item, agenda.value === 'terms').join(' · ')}))
  .filter((item: Festival): string => item.name))
const counts: ComputedRef<DayCounts> = computed<DayCounts>((): DayCounts => {
  const total: DayCounts = {weekend: 0, rest: 0, work: 0}
  for (const day of days.value) {
    if (!day.date.startsWith(currentMonth.value)) continue
    const {kind}: ReturnType<typeof calendarDay> = calendarDay(day.date)
    if (kind === 'weekend' || kind === 'rest' || kind === 'work') total[kind]++
  }
  return total
})
const periods: ComputedRef<HolidayPeriod[]> = computed<HolidayPeriod[]>((): HolidayPeriod[] => holidayPeriods(days.value))

watch(year, (value: number): void => {
  void loadHolidays(value, true)
}, {immediate: true})
watch(date, (value: Date): Promise<void> => loadPanelDates(value), {immediate: true})

/**
 * 检查目标日期是否超出可查询的节假日年份。
 *
 * @param value - 目标日期
 * @returns 年份超出范围时为 true
 */
function outside(value: Date): boolean {
  return value.getFullYear() < firstHolidayYear || value.getFullYear() > lastHolidayYear
}

/**
 * 组合日期、星期和节假日状态，供日期单元格朗读。
 *
 * @param day - 日期文本
 * @param value - 用于计算星期的日期
 * @param status - 工作或休息状态
 * @returns 日期单元格的完整说明
 */
function description(day: string, value: Date, status: string): string {
  return [day, weekdayName.format(value), status].filter(Boolean).join('  ')
}

/**
 * 切换到指定年月，原日期超过该月天数时改选月末。
 *
 * @param targetYear - 公历年份
 * @param targetMonth - 从 0 开始的月份，可跨年
 */
function go(targetYear: number, targetMonth: number): void {
  const last: number = new Date(targetYear, targetMonth + 1, 0).getDate()
  selected.value = new Date(targetYear, targetMonth, Math.min(date.value.getDate(), last))
}

// 一个 Tab 停靠点进入月历。移动焦点时只让日期进入视区，保留顶部工具与右侧列表的位置。
/**
 * 响应日期网格的方向键、首尾键和翻页键并移动焦点。
 *
 * @param event - 日期单元格键盘事件
 * @param from - 按键时的焦点日期
 * @returns 日期切换与焦点同步任务
 */
async function moveDay(event: KeyboardEvent, from: Date): Promise<void> {
  if (event.isComposing || event.altKey || event.ctrlKey || event.metaKey || event.shiftKey) return
  const offsets: Record<string, number> = {
    ArrowLeft: -1, ArrowRight: 1, ArrowUp: -7, ArrowDown: 7,
    Home: -from.getDay(), End: 6 - from.getDay()
  }
  if (event.key === 'PageUp' || event.key === 'PageDown') move(event.key === 'PageUp' ? -1 : 1)
  else if (offsets[event.key] !== undefined) {
    selected.value = new Date(from.getFullYear(), from.getMonth(), from.getDate() + offsets[event.key])
  } else return
  event.preventDefault()
  await nextTick()
  const button: HTMLButtonElement | null | undefined = monthCard.value?.querySelector<HTMLButtonElement>('.day[aria-pressed=true]')
  button?.focus({preventScroll: true})
  button?.scrollIntoView({block: 'nearest', inline: 'nearest'})
}

// 日历切月、切换年度安排分类时定位对应日期，滚动仅限年表内部，避免窄屏跳页。
/** 滚动年度安排列表使选中时段或当前月首个时段可见。 */
function revealPeriod(): void {
  const list: HTMLElement | null | undefined = yearCard.value?.querySelector<HTMLElement>('.agenda .el-scrollbar__wrap')
  if (!list) return
  const item: HTMLElement | null = list.querySelector<HTMLElement>('.period.active')
    ?? list.querySelector<HTMLElement>('.period[data-day^="' + currentMonth.value + '"]')
  if (!item) return
  const frame: DOMRect = list.getBoundingClientRect()
  const row: DOMRect = item.getBoundingClientRect()
  if (row.top < frame.top || row.bottom > frame.bottom) {
    list.scrollTop += row.top - frame.top - (frame.height - row.height) / 2
  }
}
onMounted(revealPeriod)
watch([currentDay, agenda, calendar], revealPeriod, {flush: 'post'})

/**
 * 按月向前或向后切换日历。
 *
 * @param offset - 相对当前月份的有符号偏移量
 */
function move(offset: number): void {
  go(year.value, month.value + offset)
}

/**
 * 将年度安排中的日期设为当前选中日期。
 *
 * @param day - 格式为 YYYY-MM-DD 的日期
 */
function choose(day: string): void {
  const [y, m, d]: number[] = day.split('-').map(Number)
  selected.value = new Date(y, m - 1, d)
}

/**
 * 同步当前年份的放假调休安排，提示是否需要重新读取日历。
 *
 * @returns 年度节假日同步任务
 */
async function synchronize(): Promise<void> {
  const target: number = year.value
  await syncHolidays(target)
  if (calendarErrors.has(target)) modal.msgWarning('同步完成，请重新读取日历')
  else modal.msgSuccess(target + ' 年节假日已同步')
}
</script>

<style scoped lang="scss">
@use '../../../../shared/platinum';

.holiday-page {
  display: grid;
  grid-template-columns: minmax(0, 1fr) clamp(17rem, 23%, 22rem);
  gap: 1rem;
  align-items: stretch;
  color: var(--el-text-color-primary);
}

.month-card, .year-card {
  min-width: 0;
  border: 1px solid var(--glass-edge);
  border-radius: var(--admin-panel-radius);
  background: var(--glass-sheen), var(--glass-panel);
  box-shadow: var(--glass-shadow);
  overflow: hidden;
}

.month-card {
  :deep(.el-calendar) {
    --el-calendar-border: 1px solid var(--glass-line);
    --el-calendar-cell-width: clamp(4.65rem, 9.25dvh, 7rem);
    background: transparent;
  }
  :deep(.el-calendar__header) { padding: 1rem 1.25rem; border: 0; }
  :deep(.el-calendar__body) { padding: 0 1rem; }
  :deep(.el-calendar-table thead th) { padding: .65rem 0; color: var(--admin-muted); }
  :deep(.el-calendar-table td) { background: transparent; }
  :deep(.el-calendar-table .el-calendar-day) { padding: .2rem; background: transparent; }
  :deep(.el-calendar-table .is-selected .day) {
    @include platinum.liquid-row;
    @include platinum.liquid-card;
  }
  :deep(.el-calendar-table .is-today .number) {
    color: var(--btn-blue);
    box-shadow: inset 0 0 0 1px currentColor;
  }
  :deep(.el-calendar-table .is-selected .number) { @include platinum.dew-check; }
  :deep(.prev .day), :deep(.next .day) { opacity: .52; }
}

.month-bar, .navigation, .legend, footer, header {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: .5rem;
}
.month-bar, footer, header { justify-content: space-between; width: 100%; }
.navigation {
  .year { width: 7rem; }
  .month { width: 5.5rem; }
  .el-button { margin: 0; }
}
.rest { --tone: var(--btn-green); }
.work { --tone: var(--btn-yellow); }
.weekend { --tone: var(--admin-muted); }
.festival { --tone: var(--btn-violet); }
.term { --tone: var(--mac-teal); }
.legend span, .period > :first-child, .day strong {
  --tag-tone: var(--tone);
  padding: .2rem .45rem;
  @include platinum.tag;
}

.day, .period {
  appearance: none;
  border: 0;
  background: transparent;
  font: inherit;
  color: inherit;
  width: 100%;
  border-radius: .7rem;
  cursor: pointer;
  &:enabled:hover:not([aria-pressed=true]) {
    @include platinum.liquid-hover(.7rem) { @include platinum.liquid-card; }
  }
  &:focus-visible { outline: 2px solid var(--mac-blue); outline-offset: -2px; }
}
.day {
  display: grid;
  container-type: inline-size;
  height: 100%;
  grid-template-columns: minmax(0, 1fr) auto;
  grid-template-rows: auto 1fr;
  align-items: center;
  gap: .25rem;
  padding: .35rem .5rem;
  text-align: left;
  font-weight: 600;
  &.weekend, &.rest, &.work, &.festival {
    color: var(--tone);
    background: color-mix(in srgb, var(--tone) 6%, transparent);
  }
  &.weekend { background: color-mix(in srgb, var(--tone) 4%, transparent); }
  .festival-name { color: var(--btn-violet); }
  strong { padding: .125rem .3rem; }
}
.number {
  display: grid;
  place-content: center;
  width: 1.85rem;
  height: 1.85rem;
  font-size: 1.0625rem;
  font-variant-numeric: tabular-nums;
  border-radius: .625rem;
}
.label {
  grid-column: 1 / -1;
  min-width: 0;
  max-width: 100%;
  line-height: 1.15;
  font-size: .8125rem;
  padding-inline: .25rem;
  .full-name, .short-name {
    display: block;
    text-overflow: ellipsis;
    white-space: nowrap;
    overflow: hidden;
  }
  .short-name { display: none; }
}
@container (max-width: 6.5rem) {
  .label.multi-name {
    .full-name { display: none; }
    .short-name { display: block; }
  }
}
footer {
  padding: 1rem 1.25rem;
  color: var(--admin-muted);
  font-size: .8125rem;
  .selection { color: var(--mac-blue); font-weight: 600; overflow-wrap: anywhere; }
  .error { color: var(--mac-orange); }
}
.year-card {
  contain: size;
  display: flex;
  flex-direction: column;
  header { padding: 1rem 1rem .75rem; }
  h2 { font-size: 1rem; margin: 0; }
  .agenda-mode {
    display: flex;
    margin: 0 .75rem .75rem;
    :deep(.el-radio) { flex: 1 1 auto; justify-content: center; margin: 0; }
    :deep(.el-radio__label) { padding-inline: .4rem; font-size: .8125rem; }
  }
  .agenda { height: 0; flex: 1; min-height: 0; }
}
.period {
  display: grid;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  text-align: left;
  padding: .625rem;
  gap: .75rem;
  width: calc(100% - 1.5rem);
  margin: .375rem .75rem;
  &.active {
    @include platinum.liquid-row;
    @include platinum.liquid-card;
  }
  small { display: block; font-size: .8125rem; color: var(--admin-muted); }
}
.period-name {
  white-space: normal;
  overflow-wrap: anywhere;
  font-size: .875rem;
  font-weight: 600;
  small { margin-top: .3rem; font-weight: 400; }
}
@media (max-width: 1160px) {
  .holiday-page { grid-template-columns: minmax(0, 1fr); }
  .year-card { contain: none; }
  .year-card .agenda { min-height: 19rem; }
}
@media (max-width: 700px) {
  .month-card :deep(.el-calendar__body) { padding: 0 .25rem; }
  .month-card :deep(.el-calendar__header) { padding: .75rem; }
  .month-card :deep(.el-calendar-table .el-calendar-day) { padding: .1rem; height: 4.4rem; }
  .navigation {
    display: grid;
    grid-template-columns: auto minmax(0, 1.2fr) minmax(0, 1fr) auto auto;
    width: min(100%, 21rem);
    gap: .25rem;
    .year, .month { width: 100%; }
    :deep(.el-select__wrapper) { padding-inline: .4rem; gap: .25rem; }
  }
  .navigation .el-button { padding: .45rem; }
  .day {
    padding: .125rem 0;
    gap: 0;
    grid-template-columns: 1fr;
    grid-template-rows: 1.35rem 1rem minmax(0, 1fr);
    justify-items: center;
  }
  .day strong { padding: 0 .16rem; line-height: 1rem; font-size: .6875rem; }
  .number { font-size: .875rem; width: 1.4rem; height: 1.4rem; border-radius: .5rem; }
  .label { max-width: 100%; padding: 0; font-size: .6875rem; }
}
@media (max-width: 382px) {
  .label { font-size: 10px; letter-spacing: -.075em; }
  .month-card :deep(.el-calendar-table .el-calendar-day) { padding-inline: 0; }
}
</style>
