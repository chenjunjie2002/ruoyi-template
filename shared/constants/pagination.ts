import type {BasePageDto} from '../types/common'

export const FIRST_PAGE: number = 1
export const DEFAULT_PAGINATION: Readonly<BasePageDto> = {pageNum: FIRST_PAGE, pageSize: 10}
