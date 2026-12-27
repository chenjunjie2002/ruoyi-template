import type {LabelOption} from './stores/dict'
import {rootId} from './ui-fields'

/**
 * 业务列表筛选和详情配置中可使用的资源标识。
 *
 * @see {@link schema}
 */
export type FilterResource =
  | 'region' | 'files' | 'uploads' | 'changes' | 'user' | 'role' | 'menu' | 'dept' | 'post'
  | 'dict' | 'data' | 'config' | 'notice' | 'read' | 'operlog' | 'logininfor' | 'online'

/** 系统内置筛选选项，键为提交给接口的值，属性值为界面显示文本。 */
interface FilterOptions {
  /**
   * 文件来源，resource 文件资源中心，attachment 通用附件，avatar 个人头像，notice 通知公告
   *
   * @see {@link uploadSources}
   * @see [FileSource.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
   */
  fileSource: Record<'resource' | 'attachment' | 'avatar' | 'notice', string>
  /**
   * 传输状态，waiting 等待，uploading 上传中，done 完成，failed 失败，cancelled 已取消，interrupted 已中断
   *
   * @see {@link uploadStatuses}
   */
  transferState: Record<'waiting' | 'uploading' | 'done' | 'failed' | 'cancelled' | 'interrupted', string>
  /**
   * 用户类型，00 系统用户
   *
   * @see [UserType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/UserType.java)
   */
  userType: Record<'00', string>
  /**
   * 密码设置状态，0 未设置，1 已设置
   *
   * @see [BinaryFlag.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
   */
  passwordSet: Record<'0' | '1', string>
  /**
   * 数据范围，1 全部，2 自定义，3 本部门，4 本部门及下级，5 仅本人
   *
   * @see [DataScopeType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DataScopeType.java)
   */
  dataScope: Record<'1' | '2' | '3' | '4' | '5', string>
  /**
   * 勾选父子联动，0 否，1 是
   *
   * @see [BinaryFlag.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
   */
  strict: Record<'0' | '1', string>
  /**
   * 菜单节点类型，M 目录，C 菜单，F 按钮
   *
   * @see [MenuType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuType.java)
   */
  menuType: Record<'M' | 'C' | 'F', string>
  /**
   * 是否外链，0 是，1 否
   *
   * @see [MenuFrame.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuFrame.java)
   */
  isFrame: Record<'0' | '1', string>
  /**
   * 是否缓存页面，0 是，1 否
   *
   * @see [MenuCache.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/MenuCache.java)
   */
  isCache: Record<'0' | '1', string>
  /**
   * 字典标签样式，default 默认，primary 主要，success 成功，info 信息，warning 警告，danger 危险
   *
   * @see [DictListClass.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
   */
  listClass: Record<'default' | 'primary' | 'success' | 'info' | 'warning' | 'danger', string>
  /**
   * 日志来源，CONTROLLER 接口，FEIGN 远程调用，XXL_JOB 定时任务
   *
   * @see [LogSource.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSource.java)
   */
  logSource: Record<'CONTROLLER' | 'FEIGN' | 'XXL_JOB', string>
  /**
   * 日志可清理状态，0 不可清理，1 可清理
   *
   * @see {@link operLogClearable}
   */
  clearable: Record<'0' | '1', string>
  /**
   * 操作方，0 其他，1 后台用户，2 移动端用户，3 定时任务
   *
   * @see [OperatorType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/OperatorType.java)
   */
  operatorType: Record<'0' | '1' | '2' | '3', string>
  /**
   * 操作日志中的 HTTP 请求方法
   *
   * @see [LogRequestMethod.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogRequestMethod.java)
   */
  requestMethod: Record<'GET' | 'POST' | 'PUT' | 'DELETE' | 'PATCH' | 'HEAD' | 'OPTIONS', string>
}

/** 单个字段的原始配置，依次是记录字段名、显示名称及筛选类型。 */
type FieldDefinition = [key: string, label: string, kind: string]

/** 单个资源的快捷筛选顺序、直接入参和字段定义。 */
interface TableDefinition {
  /** 快捷筛选字段名，数组顺序决定显示顺序 */
  quick: string[]
  /** 保留原名提交的字段，其余普通条件加 filter 前缀 */
  direct: string[]
  /** 参与筛选或详情回显的字段 */
  fields: FieldDefinition[]
}

/** 共享列表筛选定义，按业务指定可查询字段、取值和默认顺序。 */
const schema: {options: FilterOptions, tables: Record<FilterResource, TableDefinition>} = {
  "options": {
    "fileSource": {"resource":"文件资源中心","attachment":"通用附件","avatar":"个人头像","notice":"通知公告"},
    "transferState": {"waiting":"等待上传","uploading":"上传中","done":"已完成","failed":"上传失败","cancelled":"已取消","interrupted":"已中断"},
    "userType": {"00":"系统用户"},
    "passwordSet": {"0":"未设置","1":"已设置"},
    "dataScope": {"1":"全部数据权限","2":"自定数据权限","3":"本部门数据权限","4":"本部门及以下数据权限","5":"仅本人数据权限"},
    "strict": {"0":"否","1":"是"},
    "menuType": {"M":"目录","C":"菜单","F":"按钮"},
    "isFrame": {"0":"是","1":"否"},
    "isCache": {"0":"缓存","1":"不缓存"},
    "listClass": {"default":"默认","primary":"主要","success":"成功","info":"信息","warning":"警告","danger":"危险"},
    "logSource": {"CONTROLLER":"Controller","FEIGN":"Feign","XXL_JOB":"定时任务"},
    "clearable": {"1":"可清除","0":"不可清除"},
    "operatorType": {"0":"其它","1":"后台用户","2":"手机端用户","3":"定时任务"},
    "requestMethod": {"GET":"GET","POST":"POST","PUT":"PUT","DELETE":"DELETE","PATCH":"PATCH","HEAD":"HEAD","OPTIONS":"OPTIONS"}
  },
  "tables": {
    "region": {
      "quick": ["regionName","regionCode","status"],
      "direct": ["regionName","regionCode","regionLevel","parentCode","regionAbbr","postalCode","centerLongitude","centerLatitude","orderNum","status","remark","createBy","createTime","updateBy","updateTime"],
      "fields": [
        ["regionName","地区名称","text"], ["regionCode","地区代码","text"],
        ["regionLevel","行政级别","regionLevel"], ["parentCode","上级代码","text"],
        ["regionAbbr","地区简称","text"], ["postalCode","默认邮编","text"],
        ["centerLongitude","中心经度","decimal"], ["centerLatitude","中心纬度","decimal"],
        ["orderNum","显示顺序","integer"], ["status","状态","sys_normal_disable"],
        ["remark","备注","text"], ["createBy","创建者","text"], ["createTime","创建时间","time"],
        ["updateBy","更新者","text"], ["updateTime","更新时间","time"]
      ]
    },
    "files": {
      "quick": ["fileName","ownerName","sourceKey"],
      "direct": ["fileName","extension","fileSize","ownerName","sourceKey","referenceCount","uploadTime","trashTime","fileId","ownerId"],
      "fields": [
        ["fileName","文件名称","text"],
        ["extension","文件格式","text"],
        ["fileSize","大小（字节）","integer"],
        ["ownerName","上传人","text"],
        ["sourceKey","来源","fileSource"],
        ["referenceCount","引用次数","integer"],
        ["uploadTime","上传时间","time"],
        ["trashTime","回收时间","time"],
        ["fileId","文件编号","text"],
        ["ownerId","上传人编号","text"]
      ]
    },
    "uploads": {
      "quick": ["name","source","status"],
      "direct": ["name","size","source","status","createdAt"],
      "fields": [
        ["name","文件名称","text"],
        ["size","大小（字节）","integer"],
        ["source","来源","fileSource"],
        ["status","上传状态","transferState"],
        ["createdAt","创建时间","time"]
      ]
    },
    "changes": {
      "quick": ["actorName","actionKey","objectName"],
      "direct": ["actorName","actorId","actionKey","sourceKey","objectName","objectType","objectId","time","fieldKey","operationId"],
      "fields": [
        ["actorName","操作人员","text"],
        ["actorId","操作人编号","text"],
        ["actionKey","变更动作","actions"],
        ["sourceKey","发起功能","sources"],
        ["objectName","记录名称","text"],
        ["objectType","对象类型","objects"],
        ["objectId","记录编号","text"],
        ["fieldKey","变更字段","fields"],
        ["time","操作时间","time"],
        ["operationId","操作编号","text"]
      ]
    },
    "user": {
      "quick": ["userName","phonenumber","status"],
      "direct": ["userName","phonenumber","status"],
      "fields": [
        ["userId","用户编号","text"],
        ["userName","用户名称","text"],
        ["nickName","用户昵称","text"],
        ["deptId","部门ID","text"],
        ["phonenumber","手机号码","text"],
        ["status","状态","sys_normal_disable"],
        ["createTime","创建时间","time"],
        ["userType","用户类型","userType"],
        ["email","用户邮箱","text"],
        ["sex","用户性别","sys_user_sex"],
        ["avatar","头像地址","text"],
        ["passwordSet","密码","passwordSet"],
        ["loginIp","最后登录IP","text"],
        ["loginDate","最后登录时间","time"],
        ["pwdUpdateDate","密码更新时间","time"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"],
        ["remark","备注","text"]
      ]
    },
    "role": {
      "quick": ["roleName","roleKey","status"],
      "direct": ["roleName","roleKey","status"],
      "fields": [
        ["roleId","角色编号","text"],
        ["roleName","角色名称","text"],
        ["roleKey","权限字符","text"],
        ["roleSort","显示顺序","integer"],
        ["status","状态","sys_normal_disable"],
        ["createTime","创建时间","time"],
        ["dataScope","数据范围","dataScope"],
        ["menuCheckStrictly","菜单关联","strict"],
        ["deptCheckStrictly","部门关联","strict"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"],
        ["remark","备注","text"]
      ]
    },
    "menu": {
      "quick": ["menuName","menuType","status"],
      "direct": ["menuName","status","visible"],
      "fields": [
        ["menuId","菜单编号","text"],
        ["menuName","菜单名称","text"],
        ["menuType","菜单类型","menuType"],
        ["orderNum","显示排序","integer"],
        ["perms","权限标识","text"],
        ["component","组件路径","text"],
        ["status","状态","sys_normal_disable"],
        ["parentId","上级菜单ID","text"],
        ["path","路由地址","text"],
        ["query","路由参数","text"],
        ["routeName","路由名称","text"],
        ["isFrame","是否外链","isFrame"],
        ["isCache","是否缓存","isCache"],
        ["visible","显示状态","sys_show_hide"],
        ["icon","菜单图标","text"],
        ["createBy","创建者","text"],
        ["createTime","创建时间","time"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"],
        ["remark","备注","text"]
      ]
    },
    "dept": {
      "quick": ["deptName","status","leader"],
      "direct": ["deptName","status"],
      "fields": [
        ["deptId","部门编号","text"],
        ["deptName","部门名称","text"],
        ["orderNum","显示排序","integer"],
        ["status","状态","sys_normal_disable"],
        ["createTime","创建时间","time"],
        ["parentId","上级部门ID","text"],
        ["ancestors","祖级列表","text"],
        ["leader","负责人","text"],
        ["phone","联系电话","text"],
        ["email","邮箱","text"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"]
      ]
    },
    "post": {
      "quick": ["postCode","postName","status"],
      "direct": ["postCode","postName","status"],
      "fields": [
        ["postId","岗位编号","text"],
        ["postCode","岗位编码","text"],
        ["postName","岗位名称","text"],
        ["postSort","显示顺序","integer"],
        ["status","状态","sys_normal_disable"],
        ["createTime","创建时间","time"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"],
        ["remark","备注","text"]
      ]
    },
    "dict": {
      "quick": ["dictName","dictType","status"],
      "direct": ["dictName","dictType","status"],
      "fields": [
        ["dictId","字典编号","text"],
        ["dictName","字典名称","text"],
        ["dictType","字典类型","text"],
        ["status","状态","sys_normal_disable"],
        ["remark","备注","text"],
        ["createTime","创建时间","time"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"]
      ]
    },
    "data": {
      "quick": ["dictType","dictLabel","status"],
      "direct": ["dictType","dictLabel","status"],
      "fields": [
        ["dictType","字典名称","dictTypes"],
        ["dictCode","字典编码","text"],
        ["dictLabel","字典标签","text"],
        ["dictValue","字典键值","text"],
        ["dictSort","字典排序","integer"],
        ["status","状态","sys_normal_disable"],
        ["remark","备注","text"],
        ["createTime","创建时间","time"],
        ["cssClass","样式属性","text"],
        ["listClass","回显样式","listClass"],
        ["isDefault","是否默认","sys_yes_no"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"]
      ]
    },
    "config": {
      "quick": ["configName","configKey","configType"],
      "direct": ["configName","configKey","configType"],
      "fields": [
        ["configId","参数编号","text"],
        ["configName","参数名称","text"],
        ["configKey","参数键名","text"],
        ["configValue","参数键值","text"],
        ["configType","系统内置","sys_yes_no"],
        ["remark","备注","text"],
        ["createTime","创建时间","time"],
        ["createBy","创建者","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"]
      ]
    },
    "notice": {
      "quick": ["noticeTitle","noticeType","createBy"],
      "direct": ["noticeTitle","noticeType","createBy"],
      "fields": [
        ["noticeId","公告编号","text"],
        ["noticeTitle","公告标题","text"],
        ["noticeType","公告类型","sys_notice_type"],
        ["status","状态","sys_notice_status"],
        ["createBy","操作人员","text"],
        ["createTime","创建时间","time"],
        ["noticeContent","公告内容","text"],
        ["updateBy","更新者","text"],
        ["updateTime","更新时间","time"],
        ["remark","备注","text"]
      ]
    },
    "read": {
      "quick": ["keyword","deptName","phonenumber"],
      "direct": ["keyword","noticeId"],
      "fields": [
        ["keyword","登录名称/用户名称","text"],
        ["userName","登录名称","text"],
        ["nickName","用户名称","text"],
        ["deptName","所属部门","text"],
        ["phonenumber","手机号码","text"],
        ["readTime","阅读时间","time"],
        ["readId","已读编号","text"],
        ["noticeId","公告编号","context"],
        ["userId","用户编号","text"]
      ]
    },
    "operlog": {
      "quick": ["title","businessType","operName"],
      "direct": ["title","businessType","operName","operIp","status","changeEventId","traceId","logSource","clearable"],
      "fields": [
        ["operId","日志编号","text"],
        ["title","系统模块","text"],
        ["businessType","操作类型","sys_oper_type"],
        ["logSource","日志来源","logSource"],
        ["operName","操作人员","text"],
        ["operIp","操作地址","text"],
        ["status","操作状态","sys_common_status"],
        ["operTime","操作时间","time"],
        ["costTime","消耗时间","integer"],
        ["traceId","Trace ID","text"],
        ["clearable","清除类型","clearable"],
        ["parentOperId","父日志编号","text"],
        ["previousOperId","前序日志编号","text"],
        ["changeEventId","变更操作编号","text"],
        ["serviceName","服务名称","text"],
        ["httpStatus","HTTP 状态码","integer"],
        ["businessCode","业务码","integer"],
        ["method","操作方法","text"],
        ["requestMethod","请求方式","requestMethod"],
        ["operatorType","操作类别","operatorType"],
        ["deptName","部门名称","text"],
        ["operUrl","请求地址","text"],
        ["operLocation","操作地点","text"],
        ["operParam","请求参数","text"],
        ["requestHeaders","请求头","text"],
        ["requestBody","请求体","text"],
        ["responseHeaders","响应头","text"],
        ["jsonResult","响应体","text"],
        ["errorMsg","错误消息","text"]
      ]
    },
    "logininfor": {
      "quick": ["userName","ipaddr","status"],
      "direct": ["userName","ipaddr","status"],
      "fields": [
        ["infoId","访问编号","text"],
        ["userName","用户名称","text"],
        ["ipaddr","登录地址","text"],
        ["loginLocation","登录地点","text"],
        ["os","操作系统","text"],
        ["browser","浏览器","text"],
        ["status","登录状态","sys_common_status"],
        ["msg","操作信息","text"],
        ["loginTime","登录时间","time"]
      ]
    },
    "online": {
      "quick": ["userName","ipaddr","deptName"],
      "direct": ["tokenId","userName","ipaddr","deptName","loginLocation","os","browser"],
      "fields": [
        ["tokenId","会话编号","text"],
        ["userName","登录名称","text"],
        ["deptName","所属部门","text"],
        ["ipaddr","登录地址","text"],
        ["loginLocation","登录地点","text"],
        ["os","操作系统","text"],
        ["browser","浏览器","text"],
        ["loginTime","登录时间","time"]
      ]
    }
  }
}

/**
 * 未指定回显样式时使用默认标签。
 *
 * @see [DictListClass.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
 */
export const defaultListClass: 'default' = 'default'

/**
 * 编辑页与筛选器从同一份回显样式表读取中文名和编码。
 *
 * @see [DictListClass.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
 */
export const listClassOptions: readonly LabelOption[] = Object.entries(schema.options.listClass)
    .map(([value, label]: [string, string]): LabelOption => ({value, label}))

// 筛选和上传任务的状态、来源名称使用同一份选项。
/**
 * 文件来源标识对应的中文名称。
 *
 * @see [FileSource.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/FileSource.java)
 */
export const uploadSources: FilterOptions['fileSource'] = schema.options.fileSource
/** 上传任务各阶段对应的显示名称。 */
export const uploadStatuses: FilterOptions['transferState'] = schema.options.transferState
/**
 * 接口、远程调用和定时任务对应的日志来源名称。
 *
 * @see [LogSource.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/LogSource.java)
 */
export const operLogSources: FilterOptions['logSource'] = schema.options.logSource
/**
 * 操作人类型编号与显示名称的映射。
 *
 * @see [OperatorType.value](../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/OperatorType.java)
 */
export const operLogOperators: FilterOptions['operatorType'] = schema.options.operatorType
/** 日志是否可清理的筛选选项。 */
export const operLogClearable: FilterOptions['clearable'] = schema.options.clearable

/** 在筛选摘要中仅显示名称的长文本或敏感字段。 */
export const filterLabelOnly: Set<string> = new Set<string>([
  'operParam', 'requestHeaders', 'requestBody', 'responseHeaders', 'jsonResult',
  'errorMsg', 'noticeContent', 'configValue', 'tokenId'
])

// 三端使用相同的字段顺序和参数名。表名、列名和操作符只由服务端的固定查询决定。
/** 筛选条件的可选项。 */
export type FilterOption = {
  /** 表单提交的选项值 */
  value: string,
  /** 移动端和内置选项使用的显示名称 */
  text: string
}
/** 按资源生成的筛选配置，包含展示信息与实际请求参数名。 */
export type FilterField = {
  /** 业务记录中的字段名 */
  key: string
  /** 用户可读的字段名称 */
  label: string
  /**
   * 筛选控件或字典类型标识
   *
   * @see {@link FilterOptions}
   */
  kind: string
  /** 快捷筛选顺序，从 0 开始，负值表示仅在全部条件中显示 */
  quick: number
  /** 单值条件或时间区间起点对应的请求参数名 */
  param: string
  /** 时间区间终点对应的请求参数名，非时间字段为空 */
  end: string
  /**
   * 内置可选值，需动态加载时为空数组
   *
   * @see {@link FilterOptions}
   */
  options: FilterOption[]
}
/** 业务详情中的单项展示数据。 */
export type RecordField = {
  /** 业务记录中的字段名 */
  key: string,
  /** 用户可读的字段名称 */
  label: string,
  /** 已回显字典标签的字段值，空值以占位符展示 */
  value: NonNullable<unknown>
}
/** 以请求参数名为键的筛选条件或按字段名索引的业务记录。 */
type FilterModel = Record<string, unknown>
/** 各端字典选项和内置筛选选项共用的值与标签。 */
interface Choice {
  /** 表单提交的选项值 */
  value: string | number
  /** 移动端和内置选项使用的显示名称 */
  text?: string
  /** PC 字典选项使用的显示名称 */
  label?: string
}

/**
 * 从资源配置生成筛选条件，排除删除标记等系统维护字段。
 *
 * @param resource - 已配置的业务列表标识
 * @returns 带请求参数名、选项及快捷顺序的字段列表
 */
export function filterFields(resource: FilterResource): FilterField[] {
  const {quick, direct, fields}: TableDefinition = schema.tables[resource]
  // 系统维护字段不向业务筛选开放。
  return fields.filter(([key]: FieldDefinition): boolean => !['delFlag', 'version', 'lockVersion'].includes(key))
    .map(([key, label, kind]: FieldDefinition): FilterField => {
      const suffix: string = key[0].toUpperCase() + key.slice(1)
      const extra: boolean = !direct.includes(key)
      const options: Record<string, string> | undefined = schema.options[kind as keyof FilterOptions]
      return {
        key, label, kind, quick: quick.indexOf(key),
        param: kind === 'time' ? 'begin' + suffix : extra ? 'filter' + suffix : key,
        end: kind === 'time' ? 'end' + suffix : '',
        options: options ? Object.entries(options).map(([value, text]: [string, string]): FilterOption => ({value, text})) : []
      }
    })
}

// 详情仅展示已声明的业务字段。关联名称取详情数据，筛选用的数值和布尔选项还原为可读文本。
/**
 * 按配置提取详情字段，解析父级名称、字典值和内置选项。
 *
 * @param resource - 业务列表标识
 * @param record - 接口返回的记录
 * @param dictionaries - 以筛选类型为键的字典选项，优先于内置标签
 * @returns 保留配置顺序的可见字段及当前展示值
 */
export function recordFields(resource: FilterResource, record: FilterModel, dictionaries: Record<string, Choice[]> = {}): RecordField[] {
  return filterFields(resource).filter(({key}: FilterField): boolean => key in record && !['ancestors', 'passwordSet'].includes(key))
      .map(({key, label, kind, options}: FilterField): RecordField => {
        const raw: unknown = record[key]
        if (key === 'parentId' && (record.parentName || raw === rootId)) {
          return {key, label: label.replace(/ID$/, ''), value: record.parentName || (resource === 'menu' ? '主类目' : '—')}
        }
        const code: string = typeof raw === 'boolean' ? String(Number(raw)) : String(raw)
        const choices: Choice[] = dictionaries[kind] || options
        const option: Choice | undefined = choices.find((item: Choice): boolean => String(item.value) === code)
        const value: RecordField['value'] = raw == null || raw === '' ? '—' : option?.text ?? option?.label ?? raw
        return {key, label, value}
      })
}

/**
 * 从表单读取适合控件使用的文本，布尔值转为数字字符串。
 *
 * @param model - 当前筛选模型
 * @param field - 字段配置
 * @param end - 是否读取时间区间的结束参数
 * @returns 当前筛选值，未设置时为空字符串
 */
export function filterValue(model: FilterModel, field: FilterField, end: boolean = false): string {
  const value: unknown = model[end ? field.end : field.param]
  return typeof value === 'boolean' ? String(Number(value)) : String(value ?? '')
}

/**
 * 写入或移除查询参数，整型编号保留为十进制文本，可清理标志转为布尔值。
 *
 * @param model - 待更新的筛选模型
 * @param field - 字段配置
 * @param value - 控件提交的值，空值表示移除
 * @param end - 是否更新结束参数
 */
export function updateFilter(model: FilterModel, field: FilterField, value: unknown, end: boolean = false): void {
  const param: string = end ? field.end : field.param
  // 编号可能超过 JS 的安全整数范围，始终以十进制字符串提交。
  if (field.kind === 'integer') value = String(value ?? '').trim()
  if (value == null || value === '') delete model[param]
  else if (field.kind === 'clearable') model[param] = value === '1'
  else model[param] = value
}

/**
 * 校验非空的整数筛选条件是否符合可带负号的一至二十位十进制格式。
 *
 * @param model - 筛选模型
 * @param field - 待检查的字段配置
 * @returns 整数条件非空且格式错误时为 true
 */
export function invalidInteger(model: FilterModel, field: FilterField): boolean {
  if (field.kind !== 'integer') return false
  const value: string = filterValue(model, field)
  return value !== '' && !/^-?[0-9]{1,20}$/.test(value)
}

/**
 * 清除可重置的筛选条件和时间范围，保留上下文及字典类型。
 *
 * @param model - 待修改的筛选模型
 * @param fields - 需要清除的字段配置
 */
export function clearFilters(model: FilterModel, fields: FilterField[]): void {
  for (const field of fields) {
    if (field.kind === 'context' || field.kind === 'dictTypes') continue
    updateFilter(model, field, '')
    if (field.end) updateFilter(model, field, '', true)
  }
}
