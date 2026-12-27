import {useUserStore} from '@/store'
import {usePermission, type PermissionState, type PermissionChecks} from '@shared/hooks/usePermission'

const auth: PermissionChecks = usePermission((): PermissionState => useUserStore(), {allowEmptyAnd: false})

export default auth
