import {shallowReactive} from 'vue'
import {getHolidayCalendar, syncHolidayCalendar} from '@/api/system/holiday'
import {createHolidaySource} from '@shared/holiday'

const source: ReturnType<typeof createHolidaySource> = createHolidaySource(getHolidayCalendar, shallowReactive)
export const {calendars, calendarErrors, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo}: typeof source = source
const {pending}: typeof source = source
export const calendarLoading: (year: number) => boolean = (year: number): boolean => pending.has(year)

export async function syncHolidays(year: number): Promise<void> {
    await syncHolidayCalendar(year)
    // 元旦调休可能修改上年十二月。只重读已访问过的相邻年度。
    const affected: number[] = [year]
    if (calendars.has(year - 1) || pending.has(year - 1)) affected.push(year - 1)
    await Promise.all(affected.map(async (value: number): Promise<void> => {
        await pending.get(value)
        await loadHolidays(value, true)
    }))
}
