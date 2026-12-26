// 三端只使用年度接口给出的出勤状态。节日、节气与休班相互独立。
export const dayType = Object.freeze({workday: 0, weekend: 1, rest: 2, makeup: 3})
export const eventType = Object.freeze({
    holiday: 0, traditional: 1, solar: 2, term: 3, memorial: 4, custom: 5, makeup: 6
})
export const firstHolidayYear = 2007
export const lastHolidayYear = new Date().getFullYear() + 1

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

export interface HolidayPeriod {
    date: string,
    end: string,
    count: number,
    isOffDay: boolean,
    name: string
}

const dayMs = 86400000
const yearOf = (date: string) => Number(date.slice(0, 4))
const isoTime = (date: string) => Date.parse(date + 'T00:00:00Z')
const pad = (value: number) => String(value).padStart(2, '0')

export function dateKey(value: unknown) {
    if (typeof value === 'string') return value.slice(0, 10)
    if (!(value instanceof Date) || !Number.isFinite(value.getTime())) return ''
    return value.getFullYear() + '-' + pad(value.getMonth() + 1) + '-' + pad(value.getDate())
}

export function shortDate(day: string) {
    return Number(day.slice(5, 7)) + '月' + Number(day.slice(8)) + '日'
}

function isAnnouncement(event: HolidayEvent) {
    return event.type === eventType.holiday || event.type === eventType.makeup
}

function names(events: HolidayEvent[]) {
    return [...new Set(events.map(event => event.name))]
}

function scheduleName(day: HolidayDay) {
    return names(day.events.filter(isAnnouncement)).join(' · ')
}

export function festivalNames(day: HolidayDay, terms: boolean) {
    return names(day.events.filter(event => !isAnnouncement(event) && (event.type === eventType.term) === terms))
}

// 休班、节日和节气均来自公历年接口。此处只合并同名标签，保留接口中的不同类型。
function presentDay(day: HolidayDay | null) {
    const events = day?.events ?? []
    const regular = names(events.filter(event => !isAnnouncement(event)))
    const announced = names(events.filter(isAnnouncement))
    const holiday = day?.dayType === dayType.rest
    const makeup = day?.dayType === dayType.makeup
    const weekend = day?.dayType === dayType.weekend
    const kind: 'rest' | 'work' | 'weekend' | 'festival' | '' = holiday ? 'rest' : makeup ? 'work' : weekend ? 'weekend' : regular.length ? 'festival' : ''
    const mark = holiday || weekend ? '休' : makeup ? '班' : regular.length ? '节' : ''
    const status = holiday ? '放假' : makeup ? '补班' : weekend ? '周末休息' : ''
    const labels = [...new Set([...regular, ...announced])]
    const display = regular.length ? regular : announced
    return {
        kind, mark,
        festival: regular.join(' · '),
        festivalCount: regular.length,
        caption: regular.length > 1 ? regular[0] + ' +' : regular[0] || '',
        label: display.join(' · '),
        compact: display.length <= 1 ? [] : !regular.length ? [makeup ? '补班' : '假期']
            : regular.length === 2 ? regular : [regular.length + ' 项'],
        description: [...labels.filter(label => !labels.includes(label + '节')), status].filter(Boolean).join(' · ')
    }
}

const emptyDay = presentDay(null)

// 只合并连续、同名、同出勤类型的日期。补班不能延长假期。
export function holidayPeriods(days: HolidayDay[]) {
    const periods: HolidayPeriod[] = []
    for (const item of days) {
        if (item.dayType !== dayType.rest && item.dayType !== dayType.makeup) continue
        const name = scheduleName(item)
        const isOffDay = item.dayType === dayType.rest
        const last = periods[periods.length - 1]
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
export function rangeStats(calendars: Map<number, HolidayCalendar>, start: string, end: string) {
    const total = (isoTime(end) - isoTime(start)) / dayMs + 1
    if (!(total > 0)) return null
    let count = 0, rest = 0, makeup = 0
    for (let year = yearOf(start); year <= yearOf(end); year++) {
        const calendar = calendars.get(year)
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
function adjacentYears(calendar?: HolidayCalendar) {
    if (!calendar?.syncedAt) return []
    const {year, days} = calendar
    const neighbors = []
    if (days[0]?.dayType === dayType.rest && year > firstHolidayYear) neighbors.push(year - 1)
    if (days[days.length - 1]?.dayType === dayType.rest && year < lastHolidayYear) neighbors.push(year + 1)
    return neighbors
}

function yearsIn(start: string, end: string) {
    const years = []
    const first = Math.max(firstHolidayYear, yearOf(start))
    const last = Math.min(lastHolidayYear, yearOf(end))
    for (let year = first; year <= last; year++) years.push(year)
    return years
}

// PC 和 uni-app 各自提供请求封装和 Vue 的 shallowReactive。
export function createHolidaySource(request: (year: number) => Promise<{ data: HolidayCalendar }>,
                                    observe: <V>(value: Map<number, V>) => Map<number, V>) {
    const calendars = observe(new Map<number, HolidayCalendar>())
    const calendarErrors = observe(new Map<number, string>())
    const pending = observe(new Map<number, Promise<void>>())
    const byDate = new Map<number, Map<string, ReturnType<typeof presentDay>>>()
    const fetchedOn = new Map<number, string>()

    function loadHolidays(year: number, reload = false) {
        if (year < firstHolidayYear || year > lastHolidayYear || !Number.isInteger(year)) return Promise.resolve()
        const loading = pending.get(year)
        if (loading) return loading
        const today = dateKey(new Date())
        if (!reload && fetchedOn.get(year) === today) return Promise.resolve()
        calendarErrors.delete(year)
        const result = request(year).then(({data}) => {
            if (data.year !== year || !Array.isArray(data.days) || !data.days.length) throw new Error('年度日历数据不完整')
            byDate.set(year, new Map(data.days.map(day => [day.date, presentDay(day)])))
            calendars.set(year, data)
            fetchedOn.set(year, today)
        }).catch(error => {
            calendars.delete(year)
            byDate.delete(year)
            fetchedOn.delete(year)
            calendarErrors.set(year, error.message || '暂时无法读取节假日安排')
        }).finally(() => pending.delete(year))
        pending.set(year, result)
        return result
    }

    function calendarDay(date: string) {
        const year = yearOf(date)
        return (calendars.get(year) && byDate.get(year)?.get(date)) || emptyDay
    }

    async function loadPanelDates(dates: Date | Date[]) {
        const years = new Set<number>()
        const visible = new Set<number>()
        for (const date of [dates].flat()) {
            const year = date.getFullYear()
            visible.add(year)
            years.add(year)
            if (date.getMonth() >= 10) years.add(year + 1)
            if (date.getMonth() === 0) years.add(year - 1)
        }
        await Promise.all([...years].map(async year => {
            await loadHolidays(year)
            if (!visible.has(year)) return
            for (const neighbor of adjacentYears(calendars.get(year))) {
                if (!years.has(neighbor)) await loadHolidays(neighbor)
            }
        }))
    }

    async function loadRange(start: string, end: string, reload = false) {
        // 优先读可见月份，不让长区间同时占满小程序网络队列。
        for (const year of yearsIn(start, end)) await loadHolidays(year, reload)
    }

    function pickerInfo(year: number, start: string, end: string, focus: string) {
        const current = calendars.get(year)
        const neighbors = adjacentYears(current)
        const years = [...new Set([year, ...neighbors, ...yearsIn(start, end)])]
        const loading = years.some(value => pending.has(value))
        const failed = years.filter(value => calendarErrors.has(value))
        const stats = rangeStats(calendars, start, end)
        const status = failed.length ? '部分年度日历读取失败' : loading ? '正在读取节假日…'
            : year < firstHolidayYear || year > lastHolidayYear ? '该年度暂无安排'
                : !current?.syncedAt || (stats && !stats.complete) ? '调休安排尚未同步' : ''
        const detail = focus && calendarDay(focus).description
        // 元旦的连续休假可能从上年十二月开始，避免在一月一日截断。
        const previous = calendars.get(year - 1)?.days ?? []
        const next = calendars.get(year + 1)?.days ?? []
        const periods = current?.syncedAt
            ? holidayPeriods([...previous, ...current.days, ...next])
                .filter(item => item.isOffDay && item.name && yearOf(item.date) <= year && yearOf(item.end) >= year)
                .filter(item => !(item.date === year + '-01-01' && neighbors.includes(year - 1) && !calendars.has(year - 1))
                    && !(item.end === year + '-12-31' && neighbors.includes(year + 1) && !calendars.has(year + 1)))
            : []
        return {
            year, status, failed, stats,
            summary: stats ? '自然日 ' + stats.total + ' 天' + (stats.complete
                ? ' · 休息 ' + stats.rest + ' 天 · 工作 ' + stats.work + ' 天（含补班 ' + stats.makeup + ' 天）' : '') : '',
            detail: detail ? shortDate(focus) + ' · ' + detail : '',
            periods: periods.map(item => ({
                ...item, active: item.date === start && item.end === end,
                title: item.name + ' · ' + shortDate(item.date) + (item.count > 1 ? ' 至 ' + shortDate(item.end) : '')
            }))
        }
    }

    return {calendars, calendarErrors, pending, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo}
}
