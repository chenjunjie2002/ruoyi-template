// 详情、编辑与变更记录共用字段的业务含义，图形分别来自 Element Plus 和 uni-icons。
const fields = new Map<string, { pc: string, mobile: string, color: string }>()

function group(pc: string, mobile: string, tone: string, ...labels: string[]) {
    const icon = {pc, mobile, color: 'var(--btn-' + tone + ')'}
    for (const label of labels) fields.set(label, icon)
}

group('User', 'person', 'blue', '用户名称', '用户昵称', '昵称', '登录账号', '登录名称', '用户名', '负责人',
    '上传人', '操作人员', '创建者', '更新者', '操作人')
group('Postcard', 'contact', 'blue', '用户类型', '用户性别', '性别', '操作类别')
group('Phone', 'phone', 'teal', '手机号码', '联系电话')
group('Message', 'email', 'cyan', '邮箱', '用户邮箱', '默认邮编')
group('OfficeBuilding', 'staff', 'violet', '部门', '所属部门', '归属部门', '部门名称', '上级部门', '部门关联', '祖级列表')
group('Suitcase', 'wallet', 'violet', '岗位', '岗位名称')
group('Avatar', 'auth', 'violet', '角色', '所属角色', '角色名称')
group('Lock', 'locked', 'violet', '密码', '用户密码', '旧密码', '新密码', '确认密码')
group('Key', 'locked', 'violet', '权限字符', '权限标识', '菜单权限', '数据权限', '数据范围', '权限范围')
group('Switch', 'loop', 'teal', '状态', '部门状态', '岗位状态', '用户状态', '菜单状态', '登录状态', '操作状态',
    '上传状态', '是否缓存', '是否默认', '系统内置', '是否启用')
group('View', 'eye', 'cyan', '显示状态')
group('Sort', 'tune', 'cyan', '显示顺序', '显示排序', '数据排序', '字典排序', '岗位顺序', '角色顺序', '排序')
group('Calendar', 'calendar', 'blue', '创建日期', '创建时间', '更新时间', '上传时间', '回收时间', '操作时间', '执行时间',
    '最后登录时间', '登录时间', '密码更新时间', '阅读时间')
group('Timer', 'refreshempty', 'yellow', '消耗时间', '耗时')
group('Grid', 'list', 'violet', '菜单名称', '菜单类型', '上级菜单', '菜单关联', '系统模块', '发起功能', '组件路径', '主类目')
group('Picture', 'image', 'violet', '头像地址', '菜单图标')
group('Link', 'link', 'cyan', '路由地址', '是否外链', '路由名称', '请求地址', '登录地址', '操作地址', '最后登录IP')
group('Location', 'location', 'teal', '地区名称', '地区简称', '简称', '行政级别', '上级地区', '中心经度', '中心纬度',
    '中心经度（GCJ-02）', '中心纬度（GCJ-02）', '操作地点', '登录地点')
group('Bell', 'notification', 'yellow', '公告标题', '公告类型')
group('Collection', 'list', 'blue', '字典名称', '字典类型', '缓存名称')
group('PriceTag', 'flag', 'teal', '字典标签', '数据标签', '标签', '选项名', '记录名称', '对象类型', '变更字段')
group('Brush', 'color', 'violet', '回显样式', '样式属性')
group('Setting', 'gear', 'blue', '参数名称', '参数键名', '参数键值', '数据键值', '字典键值', '键值', '选项值', '缓存键名',
    '路由参数', '请求参数', '触发方式', '生成类型', '清除类型')
group('Monitor', 'settings', 'cyan', '浏览器', '操作系统', '服务名称', '调度平台', '日志来源', '来源')
group('Connection', 'link', 'cyan', 'Trace ID', '操作类型', '变更动作', '操作方法', '执行方法', '请求方式',
    '请求头', '请求体', '响应头', '响应体', 'HTTP 状态码', '业务码', '执行结果码')
group('Warning', 'info', 'red', '错误消息', '异常信息')
group('FolderOpened', 'paperclip', 'blue', '文件名称', '文件名', '文件格式', '大小', '引用次数')
group('EditPen', 'compose', 'cyan', '备注', '公告内容', '内容', '缓存内容', '操作信息')
const identifier = {pc: 'Tickets', mobile: 'scan', color: 'var(--btn-slate)'}
const fallback = {pc: 'Document', mobile: 'info', color: 'var(--btn-slate)'}

export function fieldIcon(label = '') {
    return fields.get(label) || (/(编号|编码|代码|ID)$/.test(label) ? identifier : fallback)
}
