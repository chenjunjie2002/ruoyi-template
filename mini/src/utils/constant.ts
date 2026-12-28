/** 移动端按用户缓存个人资料和权限的存储键。 */
type SessionKeys = {
    /** 头像地址存储键 */
    readonly avatar: 'user_avatar'
    /** 用户编号存储键 */
    readonly id: 'user_id'
    /** 登录账号存储键 */
    readonly name: 'user_name'
    /** 角色列表存储键 */
    readonly roles: 'user_roles'
    /** 权限列表存储键 */
    readonly permissions: 'user_permissions'
}

/** 移动端会话资料的持久化键名映射。 */
const constant: SessionKeys = {
    avatar: 'user_avatar',
    id: 'user_id',
    name: 'user_name',
    roles: 'user_roles',
    permissions: 'user_permissions'
}

export default constant

/**
 * 支持新增与编辑的工作台模块标识。
 *
 * @see {@link workPages}
 */
export type EditablePage = 'user' | 'role' | 'menu' | 'dept' | 'post' | 'dict' | 'data' | 'config' | 'notice'
/**
 * 工作台可访问的业务和日志模块标识。
 *
 * @see {@link workPages}
 */
export type WorkPage = EditablePage | 'operlog' | 'logininfor' | 'changes' | 'online' | 'read' | 'allocated' | 'unallocated'

/** 匹配后台菜单、校验权限及读取记录编号所需的页面配置。 */
export interface WorkPageConfig {
    /** 模块标题 */
    name: string
    /** 用于拼接查询和写入权限的前缀 */
    permission: string
    /** 列表记录的标识字段名 */
    id: string
    /** 移动端入口图标 */
    icon?: string
    /** 匹配后端菜单的组件路径 */
    component?: string
}

/** 工作台页面标识与后端组件、权限前缀及记录编号字段的映射。 */
export const workPages: Record<WorkPage, WorkPageConfig> = {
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
    online: {name: '在线用户', icon: 'staff', component: 'monitor/online/index', permission: 'monitor:online', id: 'tokenId'},
    read: {name: '阅读用户', permission: 'system:notice', id: 'readId'},
    allocated: {name: '已授权用户', permission: 'system:role', id: 'userId'},
    unallocated: {name: '待授权用户', permission: 'system:role', id: 'userId'},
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

/** 工作台只提供查询或清理操作的日志模块。 */
export const logPages: WorkPage[] = ['operlog', 'logininfor', 'changes']
/** 支持查询变更历史的工作台业务模块。 */
export const changePages: EditablePage[] = ['user', 'role', 'menu', 'dept', 'post', 'dict', 'data', 'config', 'notice']
/** 用于判断变更日志入口可见性的业务查询权限。 */
export const changePermissions: string[] = [...new Set<string>(changePages.map((key: EditablePage): string => workPages[key].permission + ':query'))]
export {menuSwitch, menuType, normalStatus, rootId, yesNo} from '@shared/ui-fields'
/** 移动端可选图片的 MIME 类型。 */
export const imageMimeTypes: string[] = ['image/png', 'image/jpeg', 'image/jpg', 'image/gif', 'image/bmp']

/** 仅允许后端菜单指向这些已注册的端内工具。 */
export const workTools: Record<string, {
    /** 后台菜单配置的 Vue 组件。 */
    component: string
    /** 入口所需权限。 */
    permission: string
    /** 工作台下的固定相对路由。 */
    path: string
    /** 备用图标。 */
    icon: string
}> = {
    druid: {component: 'monitor/druid/index', permission: 'monitor:druid:list', path: 'druid', icon: 'link'},
    swagger: {component: 'tool/swagger/index', permission: 'tool:swagger:list', path: 'swagger', icon: 'link'},
    region: {component: 'system/region', permission: 'system:region:list', path: 'region', icon: 'location'},
    calendar: {component: 'tool/calendar', permission: 'tool:calendar:list', path: 'calendar', icon: 'calendar'},
    files: {component: 'tool/files', permission: 'system:file:list', path: 'files', icon: 'folder-add'},
    uploads: {component: 'tool/uploads', permission: 'system:upload:list', path: 'uploads', icon: 'upload'},
    cacheList: {component: 'monitor/cache/list', permission: 'monitor:cache:list', path: 'monitor?type=cacheList', icon: 'list'},
    cache: {component: 'monitor/cache/index', permission: 'monitor:cache:list', path: 'monitor?type=cache', icon: 'settings'},
    server: {component: 'monitor/server/index', permission: 'monitor:server:list', path: 'monitor?type=server', icon: 'cloud'}
}
