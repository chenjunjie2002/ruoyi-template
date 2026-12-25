import {computed, shallowReactive} from 'vue'
import {
    dayType, eventType, getHolidayCalendar, syncHolidayCalendar,
    type HolidayCalendar, type HolidayDay, type HolidayEvent
} from '@/api/system/holiday'

export const firstHolidayYear = 2007
export const lastHolidayYear = new Date().getFullYear() + 1
export const calendars = shallowReactive(new Map<number, HolidayCalendar>())
export const calendarErrors = shallowReactive(new Map<number, string>())
const fetchedOn = new Map<number, string>()
const pending = shallowReactive(new Map<number, Promise<void>>())
export const calendarLoading = (year: number) => pending.has(year)

function isAnnouncement(event: HolidayEvent) {
    return event.type === eventType.holiday || event.type === eventType.makeup
}

function names(events: HolidayEvent[]) {
    return [...new Set(events.map(event => event.name))]
}

export function scheduleName(day: HolidayDay) {
    return names(day.events.filter(isAnnouncement)).join(' · ')
}

export function festivalNames(day: HolidayDay, terms: boolean) {
    return names(day.events.filter(event => !isAnnouncement(event) && (event.type === eventType.term) === terms))
}

// 休班、节日和节气均来自公历年接口。此处只合并同名标签，保留接口中的不同类型。
function presentDay(day?: HolidayDay) {
    const events = day?.events ?? []
    const regular = names(events.filter(event => !isAnnouncement(event)))
    const announced = names(events.filter(isAnnouncement))
    const holiday = day?.dayType === dayType.rest
    const makeup = day?.dayType === dayType.makeup
    const weekend = day?.dayType === dayType.weekend
    const kind = holiday ? 'rest' : makeup ? 'work' : weekend ? 'weekend' : regular.length ? 'festival' : ''
    const mark = holiday || weekend ? '休' : makeup ? '班' : regular.length ? '节' : ''
    const status = holiday ? '放假' : makeup ? '补班' : weekend ? '周末休息' : ''
    const labels = [...new Set([...regular, ...announced])]
    const display = regular.length ? regular : announced
    return {
        kind, mark,
        festival: regular.join(' · '),
        festivalCount: regular.length,
        label: display.join(' · '),
        compact: display.length <= 1 ? [] : !regular.length ? [makeup ? '补班' : '假期']
            : regular.length === 2 ? regular : [regular.length + ' 项'],
        description: [...labels.filter(label => !labels.includes(label + '节')), status].filter(Boolean).join(' · ')
    }
}

const emptyDay = presentDay()
const holidayDays = computed(() => {
    const index = new Map<string, ReturnType<typeof presentDay>>()
    for (const year of calendars.values()) {
        for (const day of year.days) index.set(day.date, presentDay(day))
    }
    return index
})

export function calendarDay(date: string) {
    return holidayDays.value.get(date) ?? emptyDay
}

export function loadHolidays(year: number, reload = false): Promise<void> {
    if (year < firstHolidayYear || year > lastHolidayYear || !Number.isInteger(year)) return Promise.resolve()
    const loading = pending.get(year)
    if (loading) return loading
    const today = new Date().toDateString()
    if (!reload && fetchedOn.get(year) === today) return Promise.resolve()
    calendarErrors.delete(year)
    const result = getHolidayCalendar(year).then(({data}) => {
        calendars.set(year, data)
        fetchedOn.set(year, today)
    }).catch((error: Error) => {
        calendarErrors.set(year, error.message || '暂时无法读取节假日安排')
    }).finally(() => pending.delete(year))
    pending.set(year, result)
    return result
}

export async function syncHolidays(year: number) {
    await syncHolidayCalendar(year)
    // 元旦调休可能修改上年十二月。只重读已访问过的相邻年度。
    const affected = [year]
    if (calendars.has(year - 1) || pending.has(year - 1)) affected.push(year - 1)
    await Promise.all(affected.map(async value => {
        await pending.get(value)
        await loadHolidays(value, true)
    }))
}

// 同时照顾双月面板及前后月补白中的跨年日期。
export function loadPanelDates(dates: Date | Date[]) {
    for (const date of [dates].flat()) {
        const year = date.getFullYear()
        void loadHolidays(year)
        if (date.getMonth() >= 10) void loadHolidays(year + 1)
        if (date.getMonth() === 0) void loadHolidays(year - 1)
    }
}
