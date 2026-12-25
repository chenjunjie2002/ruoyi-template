import {shallowReactive} from 'vue'
import {getHolidayCalendar, syncHolidayCalendar} from '@/api/system/holiday'
import {createHolidaySource} from '@shared/holiday.js'

const source = createHolidaySource(getHolidayCalendar, shallowReactive)
export const {calendars, calendarErrors, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo} = source
const {pending} = source
export const calendarLoading = (year: number) => pending.has(year)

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
