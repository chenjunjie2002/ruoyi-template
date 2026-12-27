import {useUserStore} from '@/store'
import {usePermission, type PermissionState, type PermissionChecks} from '@shared/hooks/usePermission'

/** 当前端基于登录用户权限标识及角色的访问判断入口。 */
const auth: PermissionChecks = usePermission((): PermissionState => useUserStore(), {allowEmptyAnd: false})

export default auth
