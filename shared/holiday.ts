// 三端只使用年度接口给出的出勤状态。节日、节气与休班相互独立。
export const dayType: Readonly<{ workday: 0; weekend: 1; rest: 2; makeup: 3 }> = Object.freeze({workday: 0, weekend: 1, rest: 2, makeup: 3})
export const eventType: Readonly<{ holiday: 0; traditional: 1; solar: 2; term: 3; memorial: 4; custom: 5; makeup: 6 }> = Object.freeze({
    holiday: 0, traditional: 1, solar: 2, term: 3, memorial: 4, custom: 5, makeup: 6
})
export const firstHolidayYear: 2007 = 2007
export const lastHolidayYear: number = new Date().getFullYear() + 1

export interface HolidayEvent {
    type: (typeof eventType)[keyof typeof eventType]
    name: string
}

export interface HolidayDay {
    date: string
    dayType: (typeof dayType)[keyof typeof dayType]
    weekend: boolean
    events: HolidayEvent[]
}

export interface HolidayCalendar {
    year: number
    days: HolidayDay[]
    syncedAt: string | null
}

export interface HolidayPeriod {date: string, end: string, count: number, isOffDay: boolean, name: string}

export interface CalendarDay {
    kind: 'rest' | 'work' | 'weekend' | 'festival' | ''
    mark: '' | '休' | '班' | '节'
    festival: string
    festivalCount: number
    caption: string
    label: string
    compact: string[]
    description: string
}

export type RangeStats =
    | {total: number, complete: false, rest?: undefined, work?: undefined, makeup?: undefined}
    | {total: number, complete: true, rest: number, work: number, makeup: number}

export interface PickerPeriod extends HolidayPeriod {
    active: boolean
    title: string
}

export interface PickerInfo {
    year: number
    status: string
    failed: number[]
    stats: RangeStats | null
    summary: string
    detail: string
    periods: PickerPeriod[]
}

export interface HolidaySource {
    calendars: Map<number, HolidayCalendar>
    calendarErrors: Map<number, string>
    pending: Map<number, Promise<void>>
    calendarDay: (date: string) => CalendarDay
    loadHolidays: (year: number, reload?: boolean) => Promise<void>
    loadPanelDates: (dates: Date | Date[]) => Promise<void>
    loadRange: (start: string, end: string, reload?: boolean) => Promise<void>
    pickerInfo: (year: number, start: string, end: string, focus: string) => PickerInfo
}

const dayMs: number = 86400000
const yearOf: (date: string) => number = (date: string): number => Number(date.slice(0, 4))
const isoTime: (date: string) => number = (date: string): number => Date.parse(date + 'T00:00:00Z')
const pad: (value: number) => string = (value: number): string => String(value).padStart(2, '0')

export function dateKey(value: unknown): string {
    if (typeof value === 'string') return value.slice(0, 10)
    if (!(value instanceof Date) || !Number.isFinite(value.getTime())) return ''
    return value.getFullYear() + '-' + pad(value.getMonth() + 1) + '-' + pad(value.getDate())
}

export function shortDate(day: string): string {
    return Number(day.slice(5, 7)) + '月' + Number(day.slice(8)) + '日'
}

function isAnnouncement(event: HolidayEvent): boolean {
    return event.type === eventType.holiday || event.type === eventType.makeup
}

function names(events: HolidayEvent[]): string[] {
    return [...new Set<string>(events.map((event: HolidayEvent): string => event.name))]
}

function scheduleName(day: HolidayDay): string {
    return names(day.events.filter(isAnnouncement)).join(' · ')
}

export function festivalNames(day: HolidayDay, terms: boolean): string[] {
    return names(day.events.filter((event: HolidayEvent): boolean => !isAnnouncement(event) && (event.type === eventType.term) === terms))
}

// 休班、节日和节气均来自公历年接口。此处只合并同名标签，保留接口中的不同类型。
function presentDay(day: HolidayDay | null): CalendarDay {
    const events: HolidayEvent[] = day?.events ?? []
    const regular: string[] = names(events.filter((event: HolidayEvent): boolean => !isAnnouncement(event)))
    const announced: string[] = names(events.filter(isAnnouncement))
    const holiday: boolean = day?.dayType === dayType.rest
    const makeup: boolean = day?.dayType === dayType.makeup
    const weekend: boolean = day?.dayType === dayType.weekend
    const kind: CalendarDay['kind'] = holiday ? 'rest' : makeup ? 'work' : weekend ? 'weekend' : regular.length ? 'festival' : ''
    const mark: CalendarDay['mark'] = holiday || weekend ? '休' : makeup ? '班' : regular.length ? '节' : ''
    const status: '' | '补班' | '放假' | '周末休息' = holiday ? '放假' : makeup ? '补班' : weekend ? '周末休息' : ''
    const labels: string[] = [...new Set<string>([...regular, ...announced])]
    const display: string[] = regular.length ? regular : announced
    return {
        kind, mark,
        festival: regular.join(' · '),
        festivalCount: regular.length,
        caption: regular.length > 1 ? regular[0] + ' +' : regular[0] || '',
        label: display.join(' · '),
        compact: display.length <= 1 ? [] : !regular.length ? [makeup ? '补班' : '假期']
            : regular.length === 2 ? regular : [regular.length + ' 项'],
        description: [...labels.filter((label: string): boolean => !labels.includes(label + '节')), status].filter(Boolean).join(' · ')
    }
}

const emptyDay: CalendarDay = presentDay(null)

// 只合并连续、同名、同出勤类型的日期。补班不能延长假期。
export function holidayPeriods(days: HolidayDay[]): HolidayPeriod[] {
    const periods: HolidayPeriod[] = []
    for (const item of days) {
        if (item.dayType !== dayType.rest && item.dayType !== dayType.makeup) continue
        const name: string = scheduleName(item)
        const isOffDay: boolean = item.dayType === dayType.rest
        const last: HolidayPeriod = periods[periods.length - 1]
        if (last && last.name === name && last.isOffDay === isOffDay && isoTime(item.date) - isoTime(last.end) === dayMs) {
            last.end = item.date
            last.count++
        } else {
            periods.push({name, isOffDay, date: item.date, end: item.date, count: 1})
        }
    }
    return periods
}

// 划分自然日用 UTC 零点之差，不把本地时区、夏令时或选择的时分秒计入天数。
export function rangeStats(calendars: Map<number, HolidayCalendar>, start: string, end: string): RangeStats | null {
    const total: number = (isoTime(end) - isoTime(start)) / dayMs + 1
    if (!(total > 0)) return null
    let count: number = 0, rest: number = 0, makeup: number = 0
    for (let year: number = yearOf(start); year <= yearOf(end); year++) {
        const calendar: HolidayCalendar | undefined = calendars.get(year)
        if (!calendar?.syncedAt) break
        for (const day of calendar.days) {
            if (day.date < start || day.date > end) continue
            if (day.dayType === dayType.rest || day.dayType === dayType.weekend) rest++
            else if (day.dayType === dayType.makeup) makeup++
            else if (day.dayType !== dayType.workday) break
            count++
        }
    }
    if (count !== total) return {total, complete: false}
    return {total, complete: true, rest, work: total - rest, makeup}
}

// 年度内的任一月份都可直接点元旦，不能依赖用户先翻到十二月或一月。
function adjacentYears(calendar?: HolidayCalendar): number[] {
    if (!calendar?.syncedAt) return []
    const {year, days}: HolidayCalendar = calendar
    const neighbors: number[] = []
    if (days[0]?.dayType === dayType.rest && year > firstHolidayYear) neighbors.push(year - 1)
    if (days[days.length - 1]?.dayType === dayType.rest && year < lastHolidayYear) neighbors.push(year + 1)
    return neighbors
}

function yearsIn(start: string, end: string): number[] {
    const years: number[] = []
    const first: number = Math.max(firstHolidayYear, yearOf(start))
    const last: number = Math.min(lastHolidayYear, yearOf(end))
    for (let year: number = first; year <= last; year++) years.push(year)
    return years
}

// PC 和 uni-app 各自提供请求封装和 Vue 的 shallowReactive。
export function createHolidaySource(request: (year: number) => Promise<{data: HolidayCalendar}>,
                                    observe: <V>(value: Map<number, V>) => Map<number, V>): HolidaySource {
    const calendars: Map<number, HolidayCalendar> = observe<HolidayCalendar>(new Map<number, HolidayCalendar>())
    const calendarErrors: Map<number, string> = observe<string>(new Map<number, string>())
    const pending: Map<number, Promise<void>> = observe<Promise<void>>(new Map<number, Promise<void>>())
    const byDate: Map<number, Map<string, CalendarDay>> = new Map<number, Map<string, CalendarDay>>()
    const fetchedOn: Map<number, string> = new Map<number, string>()

    function loadHolidays(year: number, reload: boolean = false): Promise<void> {
        if (year < firstHolidayYear || year > lastHolidayYear || !Number.isInteger(year)) return Promise.resolve()
        const loading: Promise<void> | undefined = pending.get(year)
        if (loading) return loading
        const today: string = dateKey(new Date())
        if (!reload && fetchedOn.get(year) === today) return Promise.resolve()
        calendarErrors.delete(year)
        const result: Promise<void> = request(year).then(({data}: { data: HolidayCalendar }): void => {
            if (data.year !== year || !Array.isArray(data.days) || !data.days.length) throw new Error('年度日历数据不完整')
            byDate.set(year, new Map<string, CalendarDay>(data.days.map((day: HolidayDay): [string, CalendarDay] => [day.date, presentDay(day)])))
            calendars.set(year, data)
            fetchedOn.set(year, today)
        }).catch((error: Error): void => {
            calendars.delete(year)
            byDate.delete(year)
            fetchedOn.delete(year)
            calendarErrors.set(year, error.message || '暂时无法读取节假日安排')
        }).finally((): boolean => pending.delete(year))
        pending.set(year, result)
        return result
    }

    function calendarDay(date: string): CalendarDay {
        const year: number = yearOf(date)
        return (calendars.get(year) && byDate.get(year)?.get(date)) || emptyDay
    }

    async function loadPanelDates(dates: Date | Date[]): Promise<void> {
        const years: Set<number> = new Set<number>()
        const visible: Set<number> = new Set<number>()
        for (const date of [dates].flat()) {
            const year: number = date.getFullYear()
            visible.add(year)
            years.add(year)
            if (date.getMonth() >= 10) years.add(year + 1)
            if (date.getMonth() === 0) years.add(year - 1)
        }
        await Promise.all([...years].map(async (year: number): Promise<void> => {
            await loadHolidays(year)
            if (!visible.has(year)) return
            for (const neighbor of adjacentYears(calendars.get(year))) {
                if (!years.has(neighbor)) await loadHolidays(neighbor)
            }
        }))
    }

    async function loadRange(start: string, end: string, reload: boolean = false): Promise<void> {
        // 优先读可见月份，不让长区间同时占满小程序网络队列。
        for (const year of yearsIn(start, end)) await loadHolidays(year, reload)
    }

    function pickerInfo(year: number, start: string, end: string, focus: string): PickerInfo {
        const current: HolidayCalendar | undefined = calendars.get(year)
        const neighbors: number[] = adjacentYears(current)
        const years: number[] = [...new Set<number>([year, ...neighbors, ...yearsIn(start, end)])]
        const loading: boolean = years.some((value: number): boolean => pending.has(value))
        const failed: number[] = years.filter((value: number): boolean => calendarErrors.has(value))
        const stats: RangeStats | null = rangeStats(calendars, start, end)
        const status: string = failed.length ? '部分年度日历读取失败' : loading ? '正在读取节假日…'
            : year < firstHolidayYear || year > lastHolidayYear ? '该年度暂无安排'
            : !current?.syncedAt || (stats && !stats.complete) ? '调休安排尚未同步' : ''
        const detail: string = focus && calendarDay(focus).description
        // 元旦的连续休假可能从上年十二月开始，避免在一月一日截断。
        const previous: HolidayDay[] = calendars.get(year - 1)?.days ?? []
        const next: HolidayDay[] = calendars.get(year + 1)?.days ?? []
        const periods: HolidayPeriod[] = current?.syncedAt
            ? holidayPeriods([...previous, ...current.days, ...next])
                .filter((item: HolidayPeriod): boolean | '' => item.isOffDay && item.name && yearOf(item.date) <= year && yearOf(item.end) >= year)
                .filter((item: HolidayPeriod): boolean => !(item.date === year + '-01-01' && neighbors.includes(year - 1) && !calendars.has(year - 1))
                    && !(item.end === year + '-12-31' && neighbors.includes(year + 1) && !calendars.has(year + 1)))
            : []
        return {
            year, status, failed, stats,
            summary: stats ? '自然日 ' + stats.total + ' 天' + (stats.complete
                ? ' · 休息 ' + stats.rest + ' 天 · 工作 ' + stats.work + ' 天（含补班 ' + stats.makeup + ' 天）' : '') : '',
            detail: detail ? shortDate(focus) + ' · ' + detail : '',
            periods: periods.map((item: HolidayPeriod): PickerPeriod => ({
                ...item, active: item.date === start && item.end === end,
                title: item.name + ' · ' + shortDate(item.date) + (item.count > 1 ? ' 至 ' + shortDate(item.end) : '')
            }))
        }
    }

    return {calendars, calendarErrors, pending, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo}
}
