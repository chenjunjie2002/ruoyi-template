import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {apiClient} from '@/utils/request'
export type {HolidayEvent, HolidayDay, HolidayCalendar} from '@shared/holiday'

export const {getHolidayCalendar, syncHolidayCalendar}: HolidayApi = createHolidayApi(apiClient())
