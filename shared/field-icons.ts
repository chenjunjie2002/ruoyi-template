import {colorIcon} from './color-icons'

// 详情、编辑与变更记录共用字段图标。保留各端的原生图标和语义色作为后备。
/** 业务字段在 PC 和移动端的图标、颜色及备用资源。 */
export interface FieldIcon {
  /** PC 端图标名 */
  pc: string
  /** 移动端图标名 */
  mobile: string
  /** 后备图标使用的主题 CSS 变量 */
  color: string
  /** 优先显示的彩色图标资源地址 */
  artwork: string
}

/**
 * 为业务字段创建跨端图标配置。
 *
 * @param pc - PC 端图标名
 * @param mobile - 移动端图标名
 * @param tone - 主题中的色调标识
 * @returns 优先展示彩色资源、缺失时使用原生图标的配置
 */
function field(pc: string, mobile: string, tone: string): FieldIcon {
  // Element Plus 的 Message 表示信封，菜单里的 message 表示通知公告。
  const artwork: string = colorIcon(pc === 'Message' ? 'email' : pc)
  return {pc, mobile, color: 'var(--btn-' + tone + ')', artwork}
}

/** 由业务字段名称索引的图标配置。 */
const fields: Map<string, FieldIcon> = new Map<string, FieldIcon>()

/**
 * 为具有相同业务含义的一组字段注册同一图标。
 *
 * @param pc - PC 端图标名
 * @param mobile - 移动端图标名
 * @param tone - 主题色调标识
 * @param labels - 可识别的完整字段名
 */
function group(pc: string, mobile: string, tone: string, ...labels: string[]): void {
  const icon: FieldIcon = field(pc, mobile, tone)
  for (const label of labels) fields.set(label, icon)
}

group('User', 'person', 'blue', '用户名称', '登录账号', '登录名称', '用户名', '负责人',
  '上传人', '操作人员', '创建者', '更新者', '操作人')
group('Postcard', 'contact', 'blue', '用户昵称', '昵称', '用户类型', '用户性别', '性别', '操作类别')
group('Phone', 'phone', 'teal', '手机号码', '联系电话', '手机')
group('Message', 'email', 'cyan', '邮箱', '用户邮箱', '默认邮编')
group('OfficeBuilding', 'staff', 'violet', '部门', '所属部门', '归属部门', '部门名称', '上级部门', '部门关联', '祖级列表')
group('Suitcase', 'wallet', 'violet', '岗位', '岗位名称')
group('Avatar', 'auth', 'violet', '角色', '所属角色', '角色名称')
group('Lock', 'locked', 'violet', '密码', '用户密码', '旧密码', '新密码', '确认密码')
group('Key', 'locked', 'violet', '权限字符', '权限标识', '菜单权限', '数据权限', '数据范围', '权限范围')
group('Switch', 'loop', 'teal', '状态', '部门状态', '岗位状态', '用户状态', '菜单状态', '登录状态', '操作状态',
  '上传状态', '是否缓存', '是否默认', '系统内置', '是否启用')
group('View', 'eye', 'cyan', '显示状态')
group('Sort', 'tune', 'cyan', '显示顺序', '显示排序', '数据排序', '字典排序', '岗位排序', '岗位顺序', '角色顺序', '排序')
group('Calendar', 'calendar', 'blue', '创建日期', '操作日期', '访问时间', '创建时间', '更新时间', '上传时间', '回收时间', '操作时间', '执行时间',
  '最后登录时间', '登录时间', '密码更新时间', '阅读时间')
group('Timer', 'refreshempty', 'yellow', '消耗时间', '耗时', '剩余时间')
group('Grid', 'list', 'violet', '菜单名称', '菜单类型', '上级菜单', '菜单关联', '系统模块', '发起功能', '主类目')
group('Picture', 'image', 'violet', '头像地址', '菜单图标')
group('Link', 'link', 'cyan', '地址', '引用', '引用次数', '路由地址', '是否外链', '路由名称', '请求地址', '登录地址', '操作地址', '最后登录IP')
group('Location', 'location', 'teal', '地区名称', '地区简称', '简称', '行政级别', '上级地区', '中心经度', '中心纬度',
  '中心经度（GCJ-02）', '中心纬度（GCJ-02）', '中心经纬度（GCJ-02）', '操作地点', '登录地点')
group('Bell', 'notification', 'yellow', '公告标题', '公告类型')
group('Collection', 'list', 'blue', '字典名称', '缓存名称')
group('PriceTag', 'flag', 'teal', '字典标签', '数据标签', '标签', '类型', '字典类型', '格式', '文件格式', '盘符类型', '选项名', '记录名称', '对象类型', '变更字段')
group('Brush', 'color', 'violet', '回显样式', '样式属性')
group('Setting', 'gear', 'blue', '参数名称', '参数键名', '参数键值', '数据键值', '属性', '字典键值', '键值', '选项值', '缓存键名',
  '路由参数', '请求参数', '触发方式', '生成类型', '清除类型')
group('Compass', 'navigate', 'blue', '浏览器')
group('Monitor', 'settings', 'cyan', '操作系统', '服务名称', '主机', '调度平台', '日志来源', '来源')
group('Connection', 'link', 'cyan', 'Trace ID', '操作类型', '变更动作', '操作方法', '执行方法', '请求方式',
  '请求头', '请求体', '响应头', '响应体', 'HTTP 状态码', '业务码', '执行结果码')
group('Warning', 'info', 'red', '错误消息', '异常信息')
group('FolderOpened', 'paperclip', 'blue', '文件名称', '文件名', '盘符路径', '组件路径')
group('EditPen', 'compose', 'cyan', '备注', '描述', '公告内容', '内容', '缓存内容', '操作信息')
group('Document', 'info', 'slate', '值', '文件系统')
group('Coin', 'wallet', 'blue', '大小', '内存', '总大小')
group('Cpu', 'settings', 'cyan', 'JVM')
group('DataLine', 'bars', 'teal', '可用大小')
group('Histogram', 'bars', 'violet', '已用大小')
group('PieChart', 'bars', 'blue', '已用百分比')
group('Odometer', 'refreshempty', 'teal', '上传速度')
group('Operation', 'gear', 'violet', '操作')
/** 编号、代码及主键类字段的通用图标。 */
const identifier: FieldIcon = field('Tickets', 'scan', 'slate')
/** 无匹配配置时显示的默认字段图标。 */
const fallback: FieldIcon = field('Document', 'info', 'slate')

/**
 * 按字段显示名称查找图标。
 *
 * @param label - 表头、详情或变更记录中的字段名称
 * @returns 匹配的图标或适用于编号、普通字段的后备图标
 */
export function fieldIcon(label: string = ''): FieldIcon {
  return fields.get(label) || (/(编号|编码|代码|ID|主键|序号)$/.test(label) ? identifier : fallback)
}
