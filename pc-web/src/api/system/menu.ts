import {createMenuApi, type MenuApi} from '@shared/api/system/menu'
import {apiClient} from '@/utils/request'

export const {
    listMenu, getMenu, treeselect, roleMenuTreeselect, addMenu, updateMenu, delMenu,
    updateMenuSort
}: MenuApi = createMenuApi(apiClient())
