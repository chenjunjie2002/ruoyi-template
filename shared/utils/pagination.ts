import {FIRST_PAGE} from '../constants/pagination'
import type {BasePageDto, PageRes} from '../types/common'

/**
 * 查询列表，记录移出筛选结果导致末页缩减时补查新的末页。
 *
 * @param list - 分页接口
 * @param params - 本次查询条件及页码
 * @returns 仍然有效的目标页或空结果
 */
export async function loadAvailablePage<T, Q extends BasePageDto>(list: (params: Q) => Promise<PageRes<T>>, params: Q): Promise<PageRes<T>> {
  let result: PageRes<T> = await list(params)
  while (result.pages > 0 && result.pages < params.pageNum) {
    params = {...params, pageNum: result.pages}
    result = await list(params)
  }
  return result
}

/** 本地切页的页码、当前页数据和总条数。 */
export type LocalPage<T> = Pick<PageRes<T>, 'pageNum' | 'data' | 'total'>

/**
 * 对当前端持有的完整列表分页，页码超出范围时退回末页。
 *
 * @param rows - 完整有序记录
 * @param current - 从 1 开始的目标页码
 * @param pageSize - 每页显示条数
 * @returns 当前页码、该页记录及总条数
 */
export function localPage<T>(rows: readonly T[], current: number, pageSize: number): LocalPage<T> {
  const total: number = rows.length
  const pageNum: number = Math.min(current, Math.ceil(total / pageSize) || FIRST_PAGE)
  return {total, pageNum, data: rows.slice((pageNum - 1) * pageSize, pageNum * pageSize)}
}
