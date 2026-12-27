import {shallowReactive} from 'vue'
import {getHolidayCalendar, syncHolidayCalendar} from '@/api/system/holiday'
import {createHolidaySource} from '@shared/holiday'

/** PC 日期选择器共用的年历缓存与查询入口。 */
const source: ReturnType<typeof createHolidaySource> = createHolidaySource(getHolidayCalendar, shallowReactive)
export const {calendars, calendarErrors, calendarDay, loadHolidays, loadPanelDates, loadRange, pickerInfo}: typeof source = source
const {pending}: typeof source = source
/**
 * 查询指定年份是否有未完成的日历读取。
 *
 * @param year - 公历年份
 * @returns 该年度是否正在加载
 */
export const calendarLoading: (year: number) => boolean = (year: number): boolean => pending.has(year)

/**
 * 同步指定年度的节假日公告后重新读取当年日历，按需重读上年数据。
 *
 * @param year - 需要同步的公历年份
 * @returns 同步完成并刷新受影响日历后的任务
 */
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
