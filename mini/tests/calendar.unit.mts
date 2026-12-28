import assert from 'node:assert/strict'
import {test} from 'node:test'
import {capture, noop, unit, type Invoke} from './page.mts'
import {
  createHolidaySource, dateKey, dayType, eventType, firstHolidayYear, lastHolidayYear, festivalNames,
  holidayPeriods, shortDate, type HolidayCalendar, type HolidayDay, type HolidaySource
} from '../../shared/holiday.ts'

/** 移动端年度日历页面。 */
const page: string = 'pages/work/calendar.vue'
const invoke: Invoke = unit(page, 'weekdays localDate annualEntries inMonth monthCells',
  {dateKey, firstHolidayYear, lastHolidayYear, festivalNames, holidayPeriods, shortDate})

test('日历翻月钳制短月与年度边界，兼容闰日', (): void => {
  assert.equal(dateKey(invoke('inMonth', new Date(2024, 0, 31), 2024, 1)), '2024-02-29')
  assert.equal(dateKey(invoke('inMonth', new Date(2024, 1, 29), 2025, 1)), '2025-02-28')
  const first: Date = new Date(firstHolidayYear, 0, 1)
  const last: Date = new Date(lastHolidayYear, 11, 31)
  assert.equal(invoke('inMonth', first, firstHolidayYear, -1), first)
  assert.equal(invoke('inMonth', last, lastHolidayYear, 12), last)
})

test('月历按完整周显示，最早年份之前的格子禁选，节日与节气保留详情', async (): Promise<void> => {
  const source: HolidaySource = createHolidaySource(async (year: number): Promise<{data: HolidayCalendar}> => ({data: {
    year, syncedAt: null, days: [{date: '2007-01-01', dayType: dayType.workday, weekend: false,
      events: [{type: eventType.solar, name: '示例节日'}, {type: eventType.term, name: '示例节气'}]}]
  }}), <V,>(map: Map<number, V>): Map<number, V> => map)
  await source.loadHolidays(firstHolidayYear)
  const cells: unknown = invoke('monthCells', new Date(firstHolidayYear, 0, 1), source.calendarDay)
  assert.ok(Array.isArray(cells))
  assert.equal(cells.length % 7, 0)
  assert.equal(cells[0].disabled, true)
  assert.equal(cells[1].disabled, false)
  assert.match(cells[1].description, /示例节日 · 示例节气/)
})

test('年表合并连续假期，保留补班与同日多个节日和节气', (): void => {
  const days: HolidayDay[] = ['01', '02', '03'].map((suffix: string, index: number): HolidayDay => ({
    date: '2024-01-' + suffix, dayType: index === 2 ? dayType.makeup : dayType.rest, weekend: false,
    events: [{type: index === 2 ? eventType.makeup : eventType.holiday, name: '元旦'}]
  }))
  days[0].events.push({type: eventType.solar, name: '节日'}, {type: eventType.term, name: '节气'})
  const rows: unknown = invoke('annualEntries', days, 'schedule', days[1].date)
  assert.ok(Array.isArray(rows))
  assert.equal(rows.length, 2)
  assert.equal(rows[0].active, true)
  assert.equal(rows[0].note, '2 天')
  assert.equal(rows[1].tag, '班')
  for (const [group, name] of [['terms', '节气'], ['festivals', '节日']]) {
    const entries: unknown = invoke('annualEntries', days, group, days[0].date)
    assert.ok(Array.isArray(entries))
    assert.equal(entries.length, 1)
    assert.equal(entries[0].name, name)
  }
})

test('日历重试只读，手动同步须有权限，防重复提交并刷新已读上一年', async (): Promise<void> => {
  const reads: unknown[][] = []
  const writes: unknown[][] = []
  const canSync: {value: boolean} = {value: false}
  const syncing: {value: boolean} = {value: false}
  const run: Invoke = unit(page, 'retry synchronize', {
    authorized: {value: true}, canSync, syncing, year: {value: 2025}, loading: {value: false},
    api: {syncHolidayCalendar: capture(writes)}, modal: {msgSuccess: noop}, isNotified: (): boolean => false,
    source: {loadHolidays: capture(reads), calendars: new Set<number>([2024]), pending: new Map<number, Promise<void>>(),
      calendarErrors: new Map<number, string>()}
  })
  run('retry')
  await run('synchronize')
  assert.deepEqual(writes, [])
  assert.deepEqual(reads, [[2025, true]])
  canSync.value = true
  await Promise.all([run('synchronize'), run('synchronize')])
  assert.deepEqual(writes, [[2025]])
  assert.deepEqual(reads, [[2025, true], [2025, true], [2024, true]])
  assert.equal(syncing.value, false)
})
