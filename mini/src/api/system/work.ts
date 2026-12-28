import type {
    BasePageDto, ChangeRow, ChangeOptions, Menu, Department, NoticeDetail, PageRes, R,
    UserFormDataResult as UserDetail
} from '@shared/types'
import {apiClient} from '@/utils/request'
import type {HttpClient} from '@shared/api/client'
import {userApi as user} from './user'
import type {TreeRow} from '@shared/tree-branches'
import {createOnlineApi, type OnlineApi} from '@shared/api/monitor/online'
import {createRoleApi, type RoleApi} from '@shared/api/system/role'
import {createMenuApi, type MenuApi} from '@shared/api/system/menu'
import {createDeptApi, type DeptApi} from '@shared/api/system/dept'
import {createPostApi, type PostApi} from '@shared/api/system/post'
import {createConfigApi, type ConfigApi} from '@shared/api/system/config'
import {createNoticeApi, type NoticeApi} from '@shared/api/system/notice'
import {createOperlogApi, type OperlogApi} from '@shared/api/monitor/operlog'
import {createLogininforApi, type LogininforApi} from '@shared/api/monitor/logininfor'
import {createHolidayApi, type HolidayApi} from '@shared/api/system/holiday'
import {addType, delType, getType, listType, updateType} from './dict/type'
import {addData, delData, getData, listData, updateData} from './dict/data'

export type {
    ChangeField, ChangeRow, ChangeOptions, Menu, Department, TreeSelect as TreeOption,
    NoticeDetail, NoticeItem, UserFormDataResult as UserDetail
} from '@shared/types'

// 工作台由字段配置驱动，保留动态表单和树形列表的显示状态。
/** 工作台已应用的顶层筛选条件，保留数字 0 和布尔值 false。 */
export type Filters = Record<string, string | number | boolean | undefined>
/** 需在服务端分页的工作台查询参数。 */
export type PageQuery = Filters & BasePageDto

/** 动态表单内容，交由各业务接口筛选可提交的字段。 */
export interface WorkForm {
    /** 由工作台当前模块决定的扩展字段 */
    [key: string]: string | number | boolean | string[] | undefined
    /** 读取记录时返回的版本号，更新时原样提交 */
    version?: number
    /** 勾选的岗位编号 */
    postIds?: string[]
    /** 勾选的角色编号 */
    roleIds?: string[]
    /**
     * 菜单节点类型，M 目录，C 菜单，F 按钮
     *
     * @see [menuType](../../../../shared/ui-fields.ts)
     * @see [MenuType.value](../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuType.java)
     */
    menuType?: Menu['menuType']
    /** 公告富文本正文 */
    noticeContent?: string
}

/** 使用读取记录时的版本号提交的工作台编辑表单。 */
export interface WorkEdit extends WorkForm {
    /** 编辑前读取的记录版本，更新时原样提交 */
    version: number
}

/** 工作台列表记录，包含动态列和端内树形显示状态。 */
export interface WorkRow {
    /** 由工作台当前模块决定的扩展字段 */
    [key: string]: unknown
    /** 读取记录时返回的版本号，更新时原样提交 */
    version?: number
    /** 是否为内置管理员账号或角色 */
    admin?: boolean
    /** 所属部门摘要 */
    dept?: {
        /** 所属部门名称 */
        deptName?: string
    }
    /** 上级菜单或部门编号 */
    parentId?: string
    /** 上级菜单或部门名称 */
    parentName?: string
    /** 操作日志错误信息 */
    errorMsg?: string | null
    /** 所属字典类型标识 */
    dictType?: string
    /** 公告富文本正文 */
    noticeContent?: string
    /** 树形行的连线及展开信息，仅用于展示 */
    branch?: Pick<TreeRow<WorkRow>, 'lines' | 'open'>
}

/** 工作台对单条业务记录的读取、新增、更新与删除操作。 */
interface EditApi<T = WorkRow> {
    /**
     * 读取当前模块的单条记录。
     *
     * @param id - 记录的字符串编号
     * @returns 详情或编辑表单所需的数据
     */
    get(id: string): Promise<R<T>>
    /**
     * 提交工作台新增表单。
     *
     * @param data - 由共享接口筛选可写字段的表单
     * @returns 新增回执
     */
    add(data: WorkForm): Promise<R<void>>
    /**
     * 提交工作台编辑表单，版本冲突后需重新读取。
     *
     * @param data - 包含原记录编号和版本号的表单
     * @returns 修改回执
     */
    update(data: WorkEdit): Promise<R<void>>
    /**
     * 删除当前模块的一条记录。
     *
     * @param id - 记录的字符串编号
     * @returns 删除回执
     */
    remove(id: string): Promise<R<void>>
}

/** 工作台的服务端分页查询接口。 */
interface PageApi<T = WorkRow> {
    /**
     * 根据筛选条件分页查询工作台记录。
     *
     * @param data - 已应用的筛选条件、页码和每页条数
     * @returns 当页记录和顶层分页信息
     */
    list(data: PageQuery): Promise<PageRes<T>>
}

/** 菜单和部门使用的全量列表与单条记录操作。 */
interface TreeApi<T> extends EditApi<T> {
    /**
     * 读取部门或菜单的完整筛选结果，分组与分页在端内完成。
     *
     * @param data - 可选筛选条件
     * @returns 当前账号可访问的节点列表
     */
    list(data?: Filters): Promise<R<T[]>>
}

/** 按工作台模块组织的接口集合，日志模块只提供受支持的操作。 */
interface WorkApi {
    /** 用户管理和表单详情 */
    user: PageApi & EditApi<UserDetail>
    /** 角色管理 */
    role: PageApi & EditApi
    /** 菜单树和节点管理 */
    menu: TreeApi<Menu>
    /** 部门树和节点管理 */
    dept: TreeApi<Department>
    /** 岗位管理 */
    post: PageApi & EditApi
    /** 系统参数管理 */
    config: PageApi & EditApi
    /** 通知公告管理 */
    notice: PageApi & EditApi<NoticeDetail>
    /** 字典类型管理 */
    dict: PageApi & EditApi
    /** 字典项管理 */
    data: PageApi & EditApi
    /** 操作日志列表、详情和清理 */
    operlog: PageApi & {
        /**
         * 查看操作日志的错误信息。 `POST /monitor/operlog/detail`
         *
         * @param operId - 操作编号
         * @returns 操作详情，正常操作可能无错误信息
         */
        detail(operId: string): Promise<R<{
            /** 详情中的异常摘要 */
            errorMsg?: string
        }>>
        /**
         * 尝试删除可清理的操作日志。 `POST /monitor/operlog/remove`
         *
         * @param operId - 操作编号
         * @returns data 为实际删除条数
         */
        remove(operId: string): Promise<R<number>>
    }
    /** 在线会话、公告阅读名单和角色授权对象。 */
    online: PageApi
    /** 指定公告的阅读记录。 */
    read: PageApi
    /** 角色已有成员。 */
    allocated: PageApi
    /** 角色可添加的用户。 */
    unallocated: PageApi
    /** 登录日志查询和删除 */
    logininfor: PageApi & Pick<EditApi, 'remove'>
    /** 变更事件分页及筛选选项 */
    changes: PageApi<ChangeRow> & {
        /**
         * 获取可见的变更筛选项。 `POST /monitor/operlog/changes/options`
         *
         * @returns 来源、动作、字段与对象选项
         */
        options(): Promise<R<ChangeOptions>>
    }
}

/** 工作台各模块共用的移动端请求客户端。 */
const http: HttpClient = apiClient()
/** 工作台角色管理接口。 */
export const role: RoleApi = createRoleApi(http)
/** 工作台菜单管理接口。 */
const menu: MenuApi = createMenuApi(http)
/** 工作台部门管理接口。 */
const dept: DeptApi = createDeptApi(http)
/** 工作台岗位管理接口。 */
const post: PostApi = createPostApi(http)
/** 工作台系统参数接口。 */
const config: ConfigApi = createConfigApi(http)
/** 工作台通知公告接口。 */
const notice: NoticeApi = createNoticeApi(http)
/** 工作台操作日志和变更审计接口。 */
export const operlog: OperlogApi = createOperlogApi(http)
/** 工作台登录日志接口。 */
export const logininfor: LogininforApi = createLogininforApi(http)
/** 工作台日期选择器使用的年度日历查询接口。 */
const holiday: HolidayApi = createHolidayApi(http)

/** 在线用户查询与强退。 */
export const online: OnlineApi = createOnlineApi(http)
/** 按接口实际的批量删除入参绑定可勾选模块。 */
export const batchDelete: Partial<Record<import('@/utils/constant').WorkPage, (ids: string[]) => Promise<R<void | number>>>> = {
    user: user.delUser, role: role.delRole, post: post.delPost, dict: delType, data: delData,
    notice: notice.delNotice, config: config.delConfig, operlog: operlog.delOperlog, logininfor: logininfor.delLogininfor
}
export const {refreshCache: refreshConfig, getConfigKey}: ConfigApi = config
export const {updateMenuSort}: MenuApi = menu
export const {updateDeptSort}: DeptApi = dept

/** 工作台模块与共享 API 的对应关系，菜单与部门读完整列表，其余模块按页请求。 */
export const workApi: WorkApi = {
    user: {
        list: user.listUser, get: user.getUser, add: user.addUser,
        update: user.updateUser, remove: user.delUser
    },
    role: {
        list: role.listRole, get: role.getRole, add: role.addRole,
        update: role.updateRole, remove: role.delRole
    },
    menu: {
        list: menu.listMenu, get: menu.getMenu, add: menu.addMenu,
        update: menu.updateMenu, remove: menu.delMenu
    },
    dept: {
        list: dept.listDept, get: dept.getDept, add: dept.addDept,
        update: dept.updateDept, remove: dept.delDept
    },
    post: {
        list: post.listPost, get: post.getPost, add: post.addPost,
        update: post.updatePost, remove: post.delPost
    },
    config: {
        list: config.listConfig, get: config.getConfig, add: config.addConfig,
        update: config.updateConfig, remove: config.delConfig
    },
    notice: {
        list: notice.listNotice, get: notice.getNotice, add: notice.addNotice,
        update: notice.updateNotice, remove: notice.delNotice
    },
    dict: {
        list: listType, get: getType, add: addType,
        update: updateType, remove: delType
    },
    data: {
        list: listData, get: getData, add: addData,
        update: updateData, remove: delData
    },
    online: {list: async (params: PageQuery): Promise<PageRes<WorkRow>> => {
        const result: Awaited<ReturnType<OnlineApi['list']>> = await online.list(params)
        return {...result, data: result.data.map((item: typeof result.data[number]): WorkRow => ({...item}))}
    }},
    read: {list: async (params: PageQuery): Promise<PageRes<WorkRow>> => {
        const result: Awaited<ReturnType<NoticeApi['listNoticeReadUsers']>> = await notice.listNoticeReadUsers(params)
        return {...result, data: result.data.map((item: typeof result.data[number]): WorkRow => ({...item}))}
    }},
    allocated: {list: (params: PageQuery): Promise<PageRes<WorkRow>> => role.allocatedUserList({...params, roleId: String(params.roleId)})},
    unallocated: {list: (params: PageQuery): Promise<PageRes<WorkRow>> => role.unallocatedUserList({...params, roleId: String(params.roleId)})},
    operlog: {list: operlog.list, detail: operlog.getOperlog, remove: operlog.delOperlog},
    logininfor: {list: logininfor.list, remove: logininfor.delLogininfor},
    changes: {list: operlog.listChanges, options: operlog.changeOptions}
}

export const {deptTreeSelect: getDeptTree}: typeof user = user
export const {listDeptExcludeChild: getDeptParents}: DeptApi = dept
export const {treeselect: getMenuTree, roleMenuTreeselect: getRoleMenuTree}: MenuApi = menu
export const {listNoticeTop, markNoticeRead, markNoticeReadAll}: NoticeApi = notice
export const {getHolidayCalendar}: HolidayApi = holiday
