import {FIRST_PAGE} from '../constants/pagination'
import type {BasePageDto, PageRes} from '../types/common'

// 编辑后记录可能移出筛选结果。仅在页数缩小时向前补查，空结果无需重试。
export async function loadAvailablePage<T, Q extends BasePageDto>(list: (params: Q) => Promise<PageRes<T>>, params: Q): Promise<PageRes<T>> {
  let result: PageRes<T> = await list(params)
  while (result.pages > 0 && result.pages < params.pageNum) {
    params = {...params, pageNum: result.pages}
    result = await list(params)
  }
  return result
}

export type LocalPage<T> = Pick<PageRes<T>, 'pageNum' | 'data' | 'total'>

export function localPage<T>(rows: readonly T[], current: number, pageSize: number): LocalPage<T> {
  const total: number = rows.length
  const pageNum: number = Math.min(current, Math.ceil(total / pageSize) || FIRST_PAGE)
  return {total, pageNum, data: rows.slice((pageNum - 1) * pageSize, pageNum * pageSize)}
}
