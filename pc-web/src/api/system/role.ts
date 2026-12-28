import {createRoleApi, type RoleApi} from '@shared/api/system/role'
import {apiClient} from '@/utils/request'

export const {
    listRole, getRole, addRole, updateRole, delRole, dataScope,
    changeRoleStatus, allocatedUserList, unallocatedUserList, authUserCancel, authUserCancelAll, authUserSelectAll, deptTreeSelect
}: RoleApi = createRoleApi(apiClient())
