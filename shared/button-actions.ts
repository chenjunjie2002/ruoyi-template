// 同一动作在表格、工具栏和移动端共用名称与色调。图标分别取自 Element Plus 和 uni-icons。
/** 同一业务操作在 PC 和移动端共用的文字、色调及图标。 */
export interface ActionStyle {
  /** 操作的显示名称 */
  label: string
  /** 按钮色调的样式类名 */
  tone: string
  /** PC 端 Element Plus 图标 */
  icon: string
  /** 移动端 uni-icons 图标 */
  mobileIcon: string
}

/**
 * 组合一项跨端操作的展示信息。
 *
 * @param label - 操作名称
 * @param tone - 色调标识
 * @param icon - PC 图标名
 * @param mobileIcon - 移动端图标名
 * @returns 按钮文字、色调类和两端图标
 */
function action(label: string, tone: string, icon: string = '', mobileIcon: string = ''): ActionStyle {
  return {label, tone: 'tone-' + tone, icon, mobileIcon}
}

// 只按完整的显示含义着色。各业务的字典值没有统一的正反顺序，不能据此推断颜色。
/** 按完整标签匹配的肯定、成功或正常状态。 */
const positive: Set<string> = new Set<string>(['正常', '是', '成功', '启用', '已启用', '开启', '已开启', '显示', '缓存', '有效', '可用', '允许', '通过', '已完成', '在线'])
/** 按完整标签匹配的否定、失败或停用状态。 */
const negative: Set<string> = new Set<string>(['异常', '否', '失败', '停用', '已停用', '禁用', '已禁用', '关闭', '已关闭', '隐藏', '不缓存', '无效', '不可用', '不允许', '未通过', '离线'])
/** 按完整标签匹配的中性状态。 */
const neutral: Set<string> = new Set<string>(['其他', '其它', '全部', '未知'])

/**
 * 按完整显示名称识别业务状态的色调。
 *
 * @param label - 字典翻译后的状态名称
 * @returns 肯定、否定或中性样式，无法匹配时为空字符串
 */
export function statusTone(label: unknown): '' | 'tone-green' | 'tone-red' | 'tone-gray' {
  const text: string = String(label ?? '').trim()
  if (positive.has(text)) return 'tone-green'
  if (negative.has(text)) return 'tone-red'
  if (neutral.has(text)) return 'tone-gray'
  return ''
}

/**
 * 业务操作标识，用于查找按钮样式和安排表格行操作。
 *
 * @see {@link buttonActions}
 */
export type ButtonAction =
  | 'add' | 'edit' | 'detail' | 'remove' | 'batchRemove' | 'clear' | 'logout' | 'import' | 'export'
  | 'upload' | 'cancelUpload' | 'retry' | 'preview' | 'rename' | 'download' | 'archive' | 'trash' | 'purge'
  | 'restore' | 'history' | 'changes' | 'assignRole' | 'assignUser' | 'revoke' | 'scope' | 'password'
  | 'readers' | 'dictData' | 'run' | 'topology' | 'expand' | 'sort' | 'zoomIn' | 'zoomOut' | 'rotateLeft'
  | 'rotateRight' | 'saveOrder' | 'filter' | 'collapse' | 'search' | 'reset' | 'refresh' | 'sync' | 'columns'
  | 'all' | 'invert' | 'deselect' | 'more' | 'back' | 'copy' | 'unlock' | 'confirm' | 'save' | 'cancel'
  | 'close' | 'destructive'

/** 各业务动作共用的显示名称、色调及 PC 与移动端图标。 */
export const buttonActions: Record<ButtonAction, ActionStyle> = {
  add: action('新增', 'green', 'Plus', 'plusempty'),
  edit: action('修改', 'yellow', 'Edit', 'compose'),
  detail: action('详情', 'blue', 'View', 'eye'),
  remove: action('删除', 'red', 'Delete', 'trash'),
  batchRemove: action('批量删除', 'red', 'Delete', 'trash'),
  clear: action('清空', 'red', 'Delete', 'trash'),
  logout: action('强退', 'red', 'SwitchButton', 'redo'),
  import: action('导入', 'violet', 'Upload', 'upload'),
  export: action('导出', 'cyan', 'Download', 'download'),
  upload: action('上传文件', 'violet', 'Upload', 'upload'),
  cancelUpload: action('取消上传', 'red', 'Close', 'closeempty'),
  retry: action('重试', 'blue', 'RefreshRight', 'reload'),
  preview: action('预览', 'blue', 'View', 'eye'),
  rename: action('重命名', 'yellow', 'Edit', 'compose'),
  download: action('下载', 'cyan', 'Download', 'download'),
  archive: action('打包下载', 'cyan', 'FolderOpened', 'download'),
  trash: action('移入回收站', 'red', 'Delete', 'trash'),
  purge: action('彻底删除', 'red', 'DeleteFilled', 'trash'),
  restore: action('恢复', 'green', 'RefreshLeft', 'undo'),
  history: action('变更历史', 'slate', 'Clock', 'calendar'),
  changes: action('变更日志', 'slate', 'Clock', 'calendar'),
  assignRole: action('分配角色', 'violet', 'User', 'person'),
  assignUser: action('分配用户', 'violet', 'User', 'person'),
  revoke: action('取消授权', 'red', 'Remove', 'minus'),
  scope: action('数据权限', 'violet', 'Lock', 'locked'),
  password: action('重置密码', 'yellow', 'Key', 'locked'),
  readers: action('阅读用户', 'violet', 'User', 'person'),
  dictData: action('字典数据', 'violet', 'Operation', 'list'),
  run: action('执行一次', 'green', 'VideoPlay', 'forward'),
  topology: action('调用拓扑', 'violet', 'Share', 'redo'),
  expand: action('展开/折叠', 'violet', 'Sort', 'list'),
  sort: action('排序', 'violet', 'Sort', 'list'),
  zoomIn: action('放大', 'gray', 'Plus', 'plusempty'),
  zoomOut: action('缩小', 'gray', 'Minus', 'minus'),
  rotateLeft: action('向左旋转', 'gray', 'RefreshLeft', 'undo'),
  rotateRight: action('向右旋转', 'gray', 'RefreshRight', 'redo'),
  saveOrder: action('保存排序', 'blue', 'Check', 'checkmarkempty'),
  filter: action('更多筛选', 'violet', 'Filter', 'tune'),
  collapse: action('收起', 'violet', 'ArrowUp', 'up'),
  search: action('搜索', 'blue', 'Search', 'search'),
  reset: action('重置', 'gray', 'RefreshLeft', 'undo'),
  refresh: action('刷新', 'teal', 'Refresh', 'refresh'),
  sync: action('立即同步', 'teal', 'Refresh', 'refresh'),
  columns: action('显隐列', 'violet', 'SetUp', 'list'),
  all: action('全选', 'blue', 'Select', 'checkbox'),
  invert: action('反选', 'violet', 'Switch', 'loop'),
  deselect: action('清空', 'gray', 'Close', 'closeempty'),
  more: action('更多', 'gray', 'MoreFilled', 'more'),
  back: action('返回', 'gray', 'ArrowLeft', 'back'),
  copy: action('复制', 'blue', 'DocumentCopy', 'paperclip'),
  unlock: action('解锁', 'green', 'Unlock', 'locked'),
  confirm: action('确定', 'primary'),
  save: action('保存', 'primary'),
  cancel: action('取消', 'gray'),
  close: action('关闭', 'gray'),
  destructive: action('删除', 'destructive')
}

// 调用方先按记录状态和权限过滤。单项业务操作直接展示，删除始终独立且排在末尾。
/**
 * 按记录状态和权限过滤后的可用操作安排展示位置。
 *
 * @param available - 当前记录可用的操作标识
 * @returns 直接显示的按钮和收起到更多菜单的操作列表
 */
export function rowActionOrder(available: ButtonAction[]): {visible: ButtonAction[], menu: ButtonAction[]} {
  const leading: ButtonAction[] = ['detail', 'edit', 'rename']
  const trailing: ButtonAction[] = ['remove', 'trash', 'purge', 'logout', 'revoke']
  const business: ButtonAction[] = available.filter((key: ButtonAction): boolean =>
    ![...leading, ...trailing].some((item: ButtonAction): boolean => key === item))
  const menu: ButtonAction[] = business.length > 1 ? business : []
  const visible: ButtonAction[] = leading.filter((key: ButtonAction): boolean => available.includes(key))
  if (menu.length) visible.push('more')
  else visible.push(...business)
  visible.push(...trailing.filter((key: ButtonAction): boolean => available.includes(key)))
  return {visible, menu}
}
