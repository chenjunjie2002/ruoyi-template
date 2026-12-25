<template>
  <main class="app-container holiday-page">
    <section class="month-card">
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
                  :aria-pressed="data.isSelected" :disabled="outside(data.date)">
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

    <aside class="year-card">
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
                :title="item.name" @click="choose(item.date)">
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
                :class="{active: day === currentDay}" :title="name" @click="choose(day)">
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
import {ArrowLeft, ArrowRight} from '@element-plus/icons-vue'
import {dayType} from '@/api/system/holiday'
import {
  calendarDay, calendarErrors, calendarLoading, calendars, festivalNames, firstHolidayYear, lastHolidayYear,
  loadHolidays, loadPanelDates, scheduleName, syncHolidays
} from '@/utils/holiday'
import modal from '@/plugins/modal'

const date = ref(new Date())
const agenda = ref('schedule')
const weekdayName = new Intl.DateTimeFormat('zh-CN', {weekday: 'long'})
const year = computed(() => date.value.getFullYear())
const month = computed(() => date.value.getMonth())
const years = Array.from({length: lastHolidayYear - firstHolidayYear + 1}, (_, i) => lastHolidayYear - i)
const firstMonth = computed(() => year.value === firstHolidayYear && month.value === 0)
const lastMonth = computed(() => year.value === lastHolidayYear && month.value === 11)
const calendar = computed(() => calendars.get(year.value))
const error = computed(() => calendarErrors.get(year.value))
const loading = computed(() => calendarLoading(year.value))
const selected = computed({
  get: () => date.value,
  set(value: Date) {
    if (!outside(value)) date.value = value
  }
})

const pad = (value: number) => String(value).padStart(2, '0')
const currentMonth = computed(() => year.value + '-' + pad(month.value + 1))
const currentDay = computed(() => currentMonth.value + '-' + pad(date.value.getDate()))
const selection = computed(() => description(currentDay.value, date.value, calendarDay(currentDay.value).description))
const days = computed(() => calendar.value?.days ?? [])
const festivals = computed(() => days.value
  .map(item => ({day: item.date, name: festivalNames(item, agenda.value === 'terms').join(' · ')}))
  .filter(item => item.name))
const counts = computed(() => {
  const total = {weekend: 0, rest: 0, work: 0}
  for (const day of days.value) {
    if (!day.date.startsWith(currentMonth.value)) continue
    const {kind} = calendarDay(day.date)
    if (kind === 'weekend' || kind === 'rest' || kind === 'work') total[kind]++
  }
  return total
})
const dayMs = 24 * 60 * 60 * 1000
const periods = computed(() => {
  const list: {date: string, end: string, count: number, isOffDay: boolean, name: string}[] = []
  for (const item of days.value) {
    if (item.dayType !== dayType.rest && item.dayType !== dayType.makeup) continue
    const name = scheduleName(item)
    const isOffDay = item.dayType === dayType.rest
    const last = list.at(-1)
    if (last && last.name === name && last.isOffDay === isOffDay &&
        Date.parse(item.date) - Date.parse(last.end) === dayMs) {
      last.end = item.date
      last.count++
    } else {
      list.push({name, isOffDay, date: item.date, end: item.date, count: 1})
    }
  }
  return list
})

watch(year, (value: number) => {
  void loadHolidays(value, true)
}, {immediate: true})
watch(date, (value: Date) => loadPanelDates(value), {immediate: true})

function outside(value: Date) {
  return value.getFullYear() < firstHolidayYear || value.getFullYear() > lastHolidayYear
}

function description(day: string, value: Date, status: string) {
  return [day, weekdayName.format(value), status].filter(Boolean).join('  ')
}

function shortDate(day: string) {
  return Number(day.slice(5, 7)) + '月' + Number(day.slice(8)) + '日'
}

function go(targetYear: number, targetMonth: number) {
  selected.value = new Date(targetYear, targetMonth, 1)
}

function move(offset: number) {
  go(year.value, month.value + offset)
}

function choose(day: string) {
  const [y, m, d] = day.split('-').map(Number)
  selected.value = new Date(y, m - 1, d)
}

async function synchronize() {
  const target = year.value
  await syncHolidays(target)
  if (calendarErrors.has(target)) modal.msgWarning('同步完成，请重新读取日历')
  else modal.msgSuccess(target + ' 年节假日已同步')
}
</script>

<style scoped lang="scss">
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
  backdrop-filter: var(--glass-panel-filter);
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
  :deep(.el-calendar-table .is-selected .day) { box-shadow: inset 0 0 0 2px var(--mac-blue); }
  :deep(.el-calendar-table .is-today .number) {
    color: var(--admin-surface);
    background: var(--el-color-primary);
    border-radius: 50%;
  }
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
.rest { --tone: var(--mac-teal); }
.work { --tone: var(--mac-orange); }
.weekend { --tone: var(--mac-blue); }
.festival { --tone: var(--mac-violet); }
.term { --tone: var(--mac-teal); }
.legend span, .period > :first-child, .day strong {
  color: var(--tone);
  background: color-mix(in srgb, var(--tone) 10%, transparent);
  padding: .3rem .5rem;
  border-radius: .5rem;
  font-size: .8125rem;
  font-weight: 600;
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
  &:hover { background: var(--glass-inset); }
  &:focus-visible { outline: 2px solid var(--mac-blue); }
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
    &:hover { background: color-mix(in srgb, var(--tone) 11%, transparent); }
  }
  &.weekend { background: color-mix(in srgb, var(--tone) 4%, transparent); }
  .festival-name { color: var(--mac-violet); }
  strong { padding: .125rem .3rem; }
}
.number { display: grid; place-content: center; width: 1.85rem; height: 1.85rem; font-size: 1.0625rem; }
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
  width: calc(100% - 1rem);
  margin: .25rem .5rem;
  &.active { background: var(--glass-inset); }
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
  .number { font-size: .875rem; width: 1.4rem; height: 1.4rem; }
  .label { max-width: 100%; padding: 0; font-size: .6875rem; }
}
</style>
