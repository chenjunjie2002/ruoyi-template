import type {BasePageDto} from '../types/common'

/** 分页请求的首个页码。 */
export const FIRST_PAGE: number = 1
/** 各端初次查询使用的页码及每页条数。 */
export const DEFAULT_PAGINATION: Readonly<BasePageDto> = {pageNum: FIRST_PAGE, pageSize: 10}
