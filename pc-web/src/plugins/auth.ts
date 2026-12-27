import useUserStore from '@/store/modules/user'
import {usePermission, type PermissionState, type PermissionChecks} from '@shared/hooks/usePermission'

const auth: PermissionChecks = usePermission((): PermissionState => useUserStore(), {allowEmptyAnd: true})

export default auth
