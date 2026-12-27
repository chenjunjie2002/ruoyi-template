import {createMenuApi, type MenuApi} from '@shared/api/system/menu'
import {apiClient, post} from '@/utils/request'
import type {R, MenuSortParams} from '@/types'

export const {
    listMenu, getMenu, treeselect, roleMenuTreeselect, addMenu, updateMenu, delMenu
}: MenuApi = createMenuApi(apiClient())

// 保存菜单排序
export function updateMenuSort(data: MenuSortParams): Promise<R<void>> {
    return post<R<void>>('/system/menu/updateSort', data)
}
