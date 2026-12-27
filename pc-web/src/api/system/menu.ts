import {createMenuApi, type MenuApi} from '@shared/api/system/menu'
import {apiClient, post} from '@/utils/request'
import type {R, MenuSortParams} from '@/types'

export const {
    listMenu, getMenu, treeselect, roleMenuTreeselect, addMenu, updateMenu, delMenu
}: MenuApi = createMenuApi(apiClient())

/**
 * 批量调整菜单顺序。 `POST /system/menu/updateSort`
 * 菜单编号、顺序和版本按数组下标对应，任一记录冲突时整批回滚。
 *
 * @param data - 等长的菜单编号、显示顺序和版本号数组
 * @returns 排序保存结果，data 为空
 */
export function updateMenuSort(data: MenuSortParams): Promise<R<void>> {
    return post<R<void>>('/system/menu/updateSort', data)
}
