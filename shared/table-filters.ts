import {rootId} from './ui-fields'

const schema = {
    "options": {
        "fileSource": {
            "resource": "文件资源中心",
            "attachment": "通用附件",
            "avatar": "个人头像",
            "notice": "通知公告"
        },
        "transferState": {
            "waiting": "等待上传",
            "uploading": "上传中",
            "done": "已完成",
            "failed": "上传失败",
            "cancelled": "已取消",
            "interrupted": "已中断"
        },
        "userType": {"00": "系统用户"},
        "passwordSet": {"0": "未设置", "1": "已设置"},
        "dataScope": {
            "1": "全部数据权限",
            "2": "自定数据权限",
            "3": "本部门数据权限",
            "4": "本部门及以下数据权限",
            "5": "仅本人数据权限"
        },
        "strict": {"0": "否", "1": "是"},
        "menuType": {"M": "目录", "C": "菜单", "F": "按钮"},
        "isFrame": {"0": "是", "1": "否"},
        "isCache": {"0": "缓存", "1": "不缓存"},
        "listClass": {
            "default": "默认",
            "primary": "主要",
            "success": "成功",
            "info": "信息",
            "warning": "警告",
            "danger": "危险"
        },
        "logSource": {"CONTROLLER": "Controller", "FEIGN": "Feign", "XXL_JOB": "定时任务"},
        "clearable": {"1": "可清除", "0": "不可清除"},
        "operatorType": {"0": "其它", "1": "后台用户", "2": "手机端用户", "3": "定时任务"},
        "requestMethod": {
            "GET": "GET",
            "POST": "POST",
            "PUT": "PUT",
            "DELETE": "DELETE",
            "PATCH": "PATCH",
            "HEAD": "HEAD",
            "OPTIONS": "OPTIONS"
        }
    },
    "tables": {
        "region": {
            "quick": ["regionName", "regionCode", "status"],
            "direct": ["regionName", "regionCode", "regionLevel", "parentCode", "regionAbbr", "postalCode", "centerLongitude", "centerLatitude", "orderNum", "status", "remark", "createBy", "createTime", "updateBy", "updateTime"],
            "fields": [
                ["regionName", "地区名称", "text"], ["regionCode", "地区代码", "text"],
                ["regionLevel", "行政级别", "regionLevel"], ["parentCode", "上级代码", "text"],
                ["regionAbbr", "地区简称", "text"], ["postalCode", "默认邮编", "text"],
                ["centerLongitude", "中心经度", "decimal"], ["centerLatitude", "中心纬度", "decimal"],
                ["orderNum", "显示顺序", "integer"], ["status", "状态", "sys_normal_disable"],
                ["remark", "备注", "text"], ["createBy", "创建者", "text"], ["createTime", "创建时间", "time"],
                ["updateBy", "更新者", "text"], ["updateTime", "更新时间", "time"]
            ]
        },
        "files": {
            "quick": ["fileName", "ownerName", "sourceKey"],
            "direct": ["fileName", "extension", "fileSize", "ownerName", "sourceKey", "referenceCount", "uploadTime", "trashTime", "fileId", "ownerId"],
            "fields": [
                ["fileName", "文件名称", "text"],
                ["extension", "文件格式", "text"],
                ["fileSize", "大小（字节）", "integer"],
                ["ownerName", "上传人", "text"],
                ["sourceKey", "来源", "fileSource"],
                ["referenceCount", "引用次数", "integer"],
                ["uploadTime", "上传时间", "time"],
                ["trashTime", "回收时间", "time"],
                ["fileId", "文件编号", "text"],
                ["ownerId", "上传人编号", "text"]
            ]
        },
        "uploads": {
            "quick": ["name", "source", "status"],
            "direct": ["name", "size", "source", "status", "createdAt"],
            "fields": [
                ["name", "文件名称", "text"],
                ["size", "大小（字节）", "integer"],
                ["source", "来源", "fileSource"],
                ["status", "上传状态", "transferState"],
                ["createdAt", "创建时间", "time"]
            ]
        },
        "changes": {
            "quick": ["actorName", "actionKey", "objectName"],
            "direct": ["actorName", "actorId", "actionKey", "sourceKey", "objectName", "objectType", "objectId", "time", "fieldKey", "operationId"],
            "fields": [
                ["actorName", "操作人员", "text"],
                ["actorId", "操作人编号", "text"],
                ["actionKey", "变更动作", "actions"],
                ["sourceKey", "发起功能", "sources"],
                ["objectName", "记录名称", "text"],
                ["objectType", "对象类型", "objects"],
                ["objectId", "记录编号", "text"],
                ["fieldKey", "变更字段", "fields"],
                ["time", "操作时间", "time"],
                ["operationId", "操作编号", "text"]
            ]
        },
        "user": {
            "quick": ["userName", "phonenumber", "status"],
            "direct": ["userName", "phonenumber", "status"],
            "fields": [
                ["userId", "用户编号", "text"],
                ["userName", "用户名称", "text"],
                ["nickName", "用户昵称", "text"],
                ["deptId", "部门ID", "text"],
                ["phonenumber", "手机号码", "text"],
                ["status", "状态", "sys_normal_disable"],
                ["createTime", "创建时间", "time"],
                ["userType", "用户类型", "userType"],
                ["email", "用户邮箱", "text"],
                ["sex", "用户性别", "sys_user_sex"],
                ["avatar", "头像地址", "text"],
                ["passwordSet", "密码", "passwordSet"],
                ["loginIp", "最后登录IP", "text"],
                ["loginDate", "最后登录时间", "time"],
                ["pwdUpdateDate", "密码更新时间", "time"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"],
                ["remark", "备注", "text"]
            ]
        },
        "role": {
            "quick": ["roleName", "roleKey", "status"],
            "direct": ["roleName", "roleKey", "status"],
            "fields": [
                ["roleId", "角色编号", "text"],
                ["roleName", "角色名称", "text"],
                ["roleKey", "权限字符", "text"],
                ["roleSort", "显示顺序", "integer"],
                ["status", "状态", "sys_normal_disable"],
                ["createTime", "创建时间", "time"],
                ["dataScope", "数据范围", "dataScope"],
                ["menuCheckStrictly", "菜单关联", "strict"],
                ["deptCheckStrictly", "部门关联", "strict"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"],
                ["remark", "备注", "text"]
            ]
        },
        "menu": {
            "quick": ["menuName", "menuType", "status"],
            "direct": ["menuName", "status", "visible"],
            "fields": [
                ["menuId", "菜单编号", "text"],
                ["menuName", "菜单名称", "text"],
                ["menuType", "菜单类型", "menuType"],
                ["orderNum", "显示排序", "integer"],
                ["perms", "权限标识", "text"],
                ["component", "组件路径", "text"],
                ["status", "状态", "sys_normal_disable"],
                ["parentId", "上级菜单ID", "text"],
                ["path", "路由地址", "text"],
                ["query", "路由参数", "text"],
                ["routeName", "路由名称", "text"],
                ["isFrame", "是否外链", "isFrame"],
                ["isCache", "是否缓存", "isCache"],
                ["visible", "显示状态", "sys_show_hide"],
                ["icon", "菜单图标", "text"],
                ["createBy", "创建者", "text"],
                ["createTime", "创建时间", "time"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"],
                ["remark", "备注", "text"]
            ]
        },
        "dept": {
            "quick": ["deptName", "status", "leader"],
            "direct": ["deptName", "status"],
            "fields": [
                ["deptId", "部门编号", "text"],
                ["deptName", "部门名称", "text"],
                ["orderNum", "显示排序", "integer"],
                ["status", "状态", "sys_normal_disable"],
                ["createTime", "创建时间", "time"],
                ["parentId", "上级部门ID", "text"],
                ["ancestors", "祖级列表", "text"],
                ["leader", "负责人", "text"],
                ["phone", "联系电话", "text"],
                ["email", "邮箱", "text"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"]
            ]
        },
        "post": {
            "quick": ["postCode", "postName", "status"],
            "direct": ["postCode", "postName", "status"],
            "fields": [
                ["postId", "岗位编号", "text"],
                ["postCode", "岗位编码", "text"],
                ["postName", "岗位名称", "text"],
                ["postSort", "显示顺序", "integer"],
                ["status", "状态", "sys_normal_disable"],
                ["createTime", "创建时间", "time"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"],
                ["remark", "备注", "text"]
            ]
        },
        "dict": {
            "quick": ["dictName", "dictType", "status"],
            "direct": ["dictName", "dictType", "status"],
            "fields": [
                ["dictId", "字典编号", "text"],
                ["dictName", "字典名称", "text"],
                ["dictType", "字典类型", "text"],
                ["status", "状态", "sys_normal_disable"],
                ["remark", "备注", "text"],
                ["createTime", "创建时间", "time"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"]
            ]
        },
        "data": {
            "quick": ["dictType", "dictLabel", "status"],
            "direct": ["dictType", "dictLabel", "status"],
            "fields": [
                ["dictType", "字典名称", "dictTypes"],
                ["dictCode", "字典编码", "text"],
                ["dictLabel", "字典标签", "text"],
                ["dictValue", "字典键值", "text"],
                ["dictSort", "字典排序", "integer"],
                ["status", "状态", "sys_normal_disable"],
                ["remark", "备注", "text"],
                ["createTime", "创建时间", "time"],
                ["cssClass", "样式属性", "text"],
                ["listClass", "回显样式", "listClass"],
                ["isDefault", "是否默认", "sys_yes_no"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"]
            ]
        },
        "config": {
            "quick": ["configName", "configKey", "configType"],
            "direct": ["configName", "configKey", "configType"],
            "fields": [
                ["configId", "参数编号", "text"],
                ["configName", "参数名称", "text"],
                ["configKey", "参数键名", "text"],
                ["configValue", "参数键值", "text"],
                ["configType", "系统内置", "sys_yes_no"],
                ["remark", "备注", "text"],
                ["createTime", "创建时间", "time"],
                ["createBy", "创建者", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"]
            ]
        },
        "notice": {
            "quick": ["noticeTitle", "noticeType", "createBy"],
            "direct": ["noticeTitle", "noticeType", "createBy"],
            "fields": [
                ["noticeId", "公告编号", "text"],
                ["noticeTitle", "公告标题", "text"],
                ["noticeType", "公告类型", "sys_notice_type"],
                ["status", "状态", "sys_notice_status"],
                ["createBy", "操作人员", "text"],
                ["createTime", "创建时间", "time"],
                ["noticeContent", "公告内容", "text"],
                ["updateBy", "更新者", "text"],
                ["updateTime", "更新时间", "time"],
                ["remark", "备注", "text"]
            ]
        },
        "read": {
            "quick": ["keyword", "deptName", "phonenumber"],
            "direct": ["keyword", "noticeId"],
            "fields": [
                ["keyword", "登录名称/用户名称", "text"],
                ["userName", "登录名称", "text"],
                ["nickName", "用户名称", "text"],
                ["deptName", "所属部门", "text"],
                ["phonenumber", "手机号码", "text"],
                ["readTime", "阅读时间", "time"],
                ["readId", "已读编号", "text"],
                ["noticeId", "公告编号", "context"],
                ["userId", "用户编号", "text"]
            ]
        },
        "operlog": {
            "quick": ["title", "businessType", "operName"],
            "direct": ["title", "businessType", "operName", "operIp", "status", "changeEventId", "traceId", "logSource", "clearable"],
            "fields": [
                ["operId", "日志编号", "text"],
                ["title", "系统模块", "text"],
                ["businessType", "操作类型", "sys_oper_type"],
                ["logSource", "日志来源", "logSource"],
                ["operName", "操作人员", "text"],
                ["operIp", "操作地址", "text"],
                ["status", "操作状态", "sys_common_status"],
                ["operTime", "操作时间", "time"],
                ["costTime", "消耗时间", "integer"],
                ["traceId", "Trace ID", "text"],
                ["clearable", "清除类型", "clearable"],
                ["parentOperId", "父日志编号", "text"],
                ["previousOperId", "前序日志编号", "text"],
                ["changeEventId", "变更操作编号", "text"],
                ["serviceName", "服务名称", "text"],
                ["httpStatus", "HTTP 状态码", "integer"],
                ["businessCode", "业务码", "integer"],
                ["method", "操作方法", "text"],
                ["requestMethod", "请求方式", "requestMethod"],
                ["operatorType", "操作类别", "operatorType"],
                ["deptName", "部门名称", "text"],
                ["operUrl", "请求地址", "text"],
                ["operLocation", "操作地点", "text"],
                ["operParam", "请求参数", "text"],
                ["requestHeaders", "请求头", "text"],
                ["requestBody", "请求体", "text"],
                ["responseHeaders", "响应头", "text"],
                ["jsonResult", "响应体", "text"],
                ["errorMsg", "错误消息", "text"]
            ]
        },
        "logininfor": {
            "quick": ["userName", "ipaddr", "status"],
            "direct": ["userName", "ipaddr", "status"],
            "fields": [
                ["infoId", "访问编号", "text"],
                ["userName", "用户名称", "text"],
                ["ipaddr", "登录地址", "text"],
                ["loginLocation", "登录地点", "text"],
                ["os", "操作系统", "text"],
                ["browser", "浏览器", "text"],
                ["status", "登录状态", "sys_common_status"],
                ["msg", "操作信息", "text"],
                ["loginTime", "登录时间", "time"]
            ]
        },
        "online": {
            "quick": ["userName", "ipaddr", "deptName"],
            "direct": ["tokenId", "userName", "ipaddr", "deptName", "loginLocation", "os", "browser"],
            "fields": [
                ["tokenId", "会话编号", "text"],
                ["userName", "登录名称", "text"],
                ["deptName", "所属部门", "text"],
                ["ipaddr", "登录地址", "text"],
                ["loginLocation", "登录地点", "text"],
                ["os", "操作系统", "text"],
                ["browser", "浏览器", "text"],
                ["loginTime", "登录时间", "time"]
            ]
        }
    }
}

// 筛选和上传任务的状态、来源名称使用同一份选项。
export const uploadSources = schema.options.fileSource
export const uploadStatuses = schema.options.transferState
export const operLogSources = schema.options.logSource
export const operLogOperators = schema.options.operatorType
export const operLogClearable = schema.options.clearable

// 收起筛选面板后，长正文及可能含敏感信息的条件只展示字段名。
export const filterLabelOnly = new Set([
    'operParam', 'requestHeaders', 'requestBody', 'responseHeaders', 'jsonResult',
    'errorMsg', 'noticeContent', 'configValue', 'tokenId'
])

// 三端使用相同的字段顺序和参数名。表名、列名和操作符只由服务端的固定查询决定。
export type FilterResource = keyof typeof schema.tables
export type FilterField = ReturnType<typeof filterFields>[number]
type FilterModel = Record<string, unknown>

interface Choice {
    value: string | number
    text?: string
    label?: string
}

export function filterFields(resource: FilterResource) {
    const {quick, direct, fields} = schema.tables[resource]
    // 系统维护字段不向业务筛选开放。
    return fields.filter(([key]) => !['delFlag', 'version', 'lockVersion'].includes(key)).map(([key, label, kind]) => {
        const suffix = key[0].toUpperCase() + key.slice(1)
        const extra = !direct.includes(key)
        const options = schema.options[kind as keyof typeof schema.options]
        return {
            key, label, kind, quick: quick.indexOf(key),
            param: kind === 'time' ? 'begin' + suffix : extra ? 'filter' + suffix : key,
            end: kind === 'time' ? 'end' + suffix : '',
            options: options ? Object.entries(options).map(([value, text]) => ({value, text})) : []
        }
    })
}

// 详情仅展示已声明的业务字段。关联名称取详情数据，筛选用的数值和布尔选项还原为可读文本。
export function recordFields(resource: FilterResource, record: FilterModel, dictionaries: Record<string, Choice[]> = {}) {
    return filterFields(resource).filter(({key}) => key in record && !['ancestors', 'passwordSet'].includes(key))
        .map(({key, label, kind, options}) => {
            const raw = record[key]
            if (key === 'parentId' && (record.parentName || raw === rootId)) {
                return {
                    key,
                    label: label.replace(/ID$/, ''),
                    value: record.parentName || (resource === 'menu' ? '主类目' : '—')
                }
            }
            const code = typeof raw === 'boolean' ? String(Number(raw)) : String(raw)
            const choices: Choice[] = dictionaries[kind] || options
            const option = choices.find(item => String(item.value) === code)
            const value = raw == null || raw === '' ? '—' : option?.text ?? option?.label ?? raw
            return {key, label, value}
        })
}

export function filterValue(model: FilterModel, field: FilterField, end = false) {
    const value = model[end ? field.end : field.param]
    return typeof value === 'boolean' ? String(Number(value)) : String(value ?? '')
}

export function updateFilter(model: FilterModel, field: FilterField, value: unknown, end = false) {
    const param = end ? field.end : field.param
    // 编号可能超过 JS 的安全整数范围，始终以十进制字符串提交。
    if (field.kind === 'integer') value = String(value ?? '').trim()
    if (value == null || value === '') delete model[param]
    else if (field.kind === 'clearable') model[param] = value === '1'
    else model[param] = value
}

export function invalidInteger(model: FilterModel, field: FilterField) {
    if (field.kind !== 'integer') return false
    const value = filterValue(model, field)
    return value !== '' && !/^-?[0-9]{1,20}$/.test(value)
}

export function clearFilters(model: FilterModel, fields: FilterField[]) {
    for (const field of fields) {
        if (field.kind === 'context' || field.kind === 'dictTypes') continue
        updateFilter(model, field, '')
        if (field.end) updateFilter(model, field, '', true)
    }
}
