import type {HttpClient} from '../client'
import type {R} from '../../types'
import type {HolidayCalendar} from '../../holiday'
import {HOLIDAY_TIMEOUT} from '../../constants/request'

/** 年度日历的跨端调用接口。 */
export interface HolidayApi {
    /**
     * 获取年度日历。 `POST /system/holiday/detail`
     * 只读本地日历，失败时由日期选择器提供重试。
     *
     * @param year - 公历年份，范围为 2007 年至下一年
     * @returns 全年逐日数据和最近一次公告同步时间
     */
    getHolidayCalendar(year: number): Promise<R<HolidayCalendar>>
    /**
     * 同步年度节假日公告。 `POST /system/holiday/sync`
     * 拉取并校验指定年份的放假与调休安排，成功后可重新查询日历。
     *
     * @param year - 需要同步的公历年份，范围为 2007 年至下一年
     * @returns 公告同步结果，data 为空
     */
    syncHolidayCalendar(year: number): Promise<R<void>>
}

/**
 * 将年度日历接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的年度日历接口
 */
export function createHolidayApi(http: HttpClient): HolidayApi {
    return {
        // 日期选择器中的节假日是辅助信息，数据源不可用时仍须能选普通日期。
        getHolidayCalendar(year: number): Promise<R<HolidayCalendar>> {
            return http.query<R<HolidayCalendar>>('/system/holiday/detail', {year}, {silentError: true, timeout: HOLIDAY_TIMEOUT})
        },

        syncHolidayCalendar(year: number): Promise<R<void>> {
            return http.post<R<void>>('/system/holiday/sync', {year}, {timeout: HOLIDAY_TIMEOUT})
        }
    }
}
