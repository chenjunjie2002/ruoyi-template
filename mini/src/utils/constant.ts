const constant = {
    avatar: 'user_avatar',
    id: 'user_id',
    name: 'user_name',
    roles: 'user_roles',
    permissions: 'user_permissions'
} as const

export default constant

export type EditablePage = 'user' | 'role' | 'menu' | 'dept' | 'post' | 'dict' | 'data' | 'config' | 'notice'
export type WorkPage = EditablePage | 'operlog' | 'logininfor' | 'changes'

export const workPages: Record<WorkPage, {
    name: string;
    permission: string;
    id: string;
    icon?: string;
    component?: string
}> = {
    user: {name: '用户管理', icon: 'person', component: 'system/user/index', permission: 'system:user', id: 'userId'},
    role: {name: '角色管理', icon: 'auth', component: 'system/role/index', permission: 'system:role', id: 'roleId'},
    menu: {name: '菜单管理', icon: 'bars', component: 'system/menu/index', permission: 'system:menu', id: 'menuId'},
    dept: {name: '部门管理', icon: 'staff', component: 'system/dept/index', permission: 'system:dept', id: 'deptId'},
    post: {name: '岗位管理', icon: 'medal', component: 'system/post/index', permission: 'system:post', id: 'postId'},
    dict: {name: '字典管理', icon: 'list', component: 'system/dict/index', permission: 'system:dict', id: 'dictId'},
    data: {name: '字典数据', permission: 'system:dict', id: 'dictCode'},
    config: {
        name: '参数设置',
        icon: 'settings',
        component: 'system/config/index',
        permission: 'system:config',
        id: 'configId'
    },
    notice: {
        name: '通知公告',
        icon: 'notification',
        component: 'system/notice/index',
        permission: 'system:notice',
        id: 'noticeId'
    },
    changes: {
        name: '变更日志',
        icon: 'calendar',
        component: 'monitor/operlog/changes',
        permission: 'monitor:changelog',
        id: 'rowKey'
    },
    operlog: {
        name: '操作日志',
        icon: 'compose',
        component: 'monitor/operlog/index',
        permission: 'monitor:operlog',
        id: 'operId'
    },
    logininfor: {
        name: '登录日志',
        icon: 'calendar',
        component: 'monitor/logininfor/index',
        permission: 'monitor:logininfor',
        id: 'infoId'
    }
}

export const logPages: WorkPage[] = ['operlog', 'logininfor', 'changes']
export const changePages: EditablePage[] = ['user', 'role', 'menu', 'dept', 'post', 'dict', 'data', 'config', 'notice']
export const changePermissions = [...new Set(changePages.map(key => workPages[key].permission + ':query'))]
export const menuType = {directory: 'M', page: 'C', button: 'F'}
export const normalStatus = '0'
export {yesNo} from '@shared/ui-fields'
export const menuSwitch = {yes: '0', no: '1'}
export {passwordLength, rootId} from '@shared/ui-fields'
export const imageMimeTypes = ['image/png', 'image/jpeg', 'image/jpg', 'image/gif', 'image/bmp']
