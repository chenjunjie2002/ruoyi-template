---
name: ruoyi-frontend
description: 开发、修复或审查若依基座的 PC Web、H5、微信小程序和 shared 共享逻辑。用于 Vue 页面、前端 API、类型与状态、查询筛选、树形数据、表单字段、节假日联动、跨端主题导航、鉴权、文件上传和多端联调。页面布局、组件或交互改动同时使用 ruoyi-ui，涉及服务端改动再加载 ruoyi-backend。
---

# 若依前端开发

先读仓库根目录的 [公共约束](../../../AGENTS.md)。明确哪些端在使用目标功能，沿着页面、API、统一请求封装、后端 DTO 和 VO 核对一次完整的数据流。审查时指出实际偏差与影响，不直接改写代码。

## 定位实现与复用

| 改动 | 优先检查 |
| --- | --- |
| PC Web | `pc-web/src` 下的 `views`、`components`、`api`、`types`、`utils/request.ts` 和 `store/modules`。沿用 Vue 3、TypeScript、Element Plus 和现有状态管理。 |
| H5、微信小程序 | `mini/src` 下的 `pages`、`components`、`api`、`utils/request.ts`、`store` 和 `pages.json`。沿用 uni-app、TypeScript 及平台条件编译。 |
| 三端共用 | [字段与显示工具](../../../shared/ui-fields.ts)、[筛选定义](../../../shared/table-filters.ts)、[错误处理](../../../shared/error-code.ts)。通过 `@shared` 引用，在维护处一次修改并核对各端消费者。 |

- 遵循现有目录、技术栈和组件库。严禁未经授权新增目录和架构层级、拆分组件、抽取 Hooks、Composables、Store 或 Utils。
- 优先复用现有组件和方法。页面专属业务逻辑留在当前页面。只有存在实际复用需求时才考虑提取，不能为了减少行数拆分。不得顺带修改无关页面或公共组件。
- 涉及页面、组件或交互时同时遵循 [ruoyi-ui](../ruoyi-ui/SKILL.md)。变更 API 契约时与 [ruoyi-backend](../ruoyi-backend/SKILL.md) 对照，核对列表、详情、编辑、导出及移动端使用处。

## 接口和状态

1. 在对应端的 `api` 中定义请求。PC [请求封装](../../../pc-web/src/utils/request.ts)的 `query` 与 `post` 都发 POST，查询用前者，写入用后者以保留防重与版本更新等待。移动端[请求封装](../../../mini/src/utils/request.ts)用 `request`、`requestPage`。普通业务按 DTO 传 JSON 对象，禁止在页面硬编码地址、绕开拦截器或用假数据代替业务接口。
2. 对照[响应类型](../../../pc-web/src/types/api/common.ts)声明具体泛型。普通 `R<T>` 取 `data` 和 `msg`，无业务数据用 `R<void>`。分页 `PageRes<T>` 的列表在 `data`，`total`、`pages`、`pageNum`、`pageSize` 和 `message` 在顶层。二进制下载沿用下载封装，区分文件与 JSON 失败回执。
3. 普通业务只认数字 `200` 成功，缺少 `code` 也不能判成功。细分业务码、服务端提示、认证失效、无权限、警告及网络异常交由统一机制处理。不要在页面重复弹错、重复跳转或为旧字段加兜底。
4. 字符串雪花 ID 从路由、表单、树和勾选值到请求与回显始终为字符串，禁止用 `Number`、`parseInt`、一元加号或数值型绑定转换。地区代码保留原值且不得编辑。其他主键按接口实际类型处理。
5. 新增、编辑分别按对应 DTO 显式挑选可提交字段，保留合法的 `0` 和 `false`。不得直接展开列表行或详情对象作为写入参数，不传内部权限范围、审计字段或通用 Map。区分缺省、清空和未修改，按契约传递版本号。
6. 前端校验和按钮可见性用于交互，后端仍须校验和鉴权。沿用现有字典、权限指令、路由守卫及登录态处理。提交期间防重复，失败时保留可修正的输入，成功后按现有流程更新结果。

## 表单、外观与导航

- PC 按钮的异步确认流程通过 [AsyncButton](../../../pc-web/src/components/AsyncButton.vue) 的 `action` 返回完整 Promise，防止重复点击。取消和 Esc 退出后保留原数据，检查浏览器无未处理的异常。
- 操作图标与文字颜色取自[动作表](../../../shared/button-actions.ts)。状态 Tag 和正反选项用 `statusTone` 匹配完整显示含义，不根据 `0/1` 或 `Y/N` 推断。保留无匹配项的原有字典样式。移动端单选通过选项的 `tagClass` 传递颜色。
- PC 开关沿用[地区管理](../../../pc-web/src/views/system/region.vue)的受控值与异步确认，取消或失败保留原值。滑块回弹由 [enableGlassMotion](../../../pc-web/src/utils/theme.ts) 监听实际位移触发，避免在按下、挂载、加载变化时提前播放。检查键盘、双向切换、取消和窄列裁剪，参考[地区回归](../../../pc-web/tests/system/content.ts)。
- 移动端由选择器打开状态控制输入框聚焦，取消和关闭时撤销高光。检查 `uni-data-checkbox` 的分段与多选两种渲染，尤其是岗位或角色超过两项时的选中、禁用和深色底色。保持原有表单类型和载荷。
- 导航和功能入口复用 [colorIcon](../../../shared/color-icons.ts)，字段名旁用 [fieldIcon](../../../shared/field-icons.ts) 的 `artwork`，未命中时沿用 Element Plus、uni-icons 或原 SVG。动作按钮保留 `currentColor`。保留文字标签，不靠图标推导业务字段。按业务含义区分重名图标，核对编辑、详情和变更记录。
- 彩色图标从 `@fluentui/svg-icons` 显式导入。PC 和 H5 由 Vite 内联，微信由 [weixin-ui-assets](../../../mini/vite.config.ts) 在构建时生成本地 PNG。两端保持同一图标包版本和授权文件。变更资源时在浏览器验证解码，在微信产物核对引用、文件存在及包体积，防止路径残留 `?inline`。
- PC 的 [FieldItem](../../../pc-web/src/components/FieldItem.vue) 封装 `el-form-item` 并透传属性，保留 `label`、`prop`、规则和输入绑定。帮助用 `hint`，只读字段或自定义标签用已注册的 `FieldLabel`。移动端用 [FieldLabel](../../../mini/src/components/FieldLabel.vue) 和 `uni-forms-item` 的 `#label`，传入 `form` 和真实的 `required`，只读场景直接渲染标签。
- PC 外观沿用 `pc-web/index.html` 首屏判定与 `store/modules/settings.ts` 的 `useColorMode`。H5 和微信小程序使用 `mini/src/store/modules/config.ts` 与 `$appearance`。保留 `auto`、`light`、`dark`，仅在自动模式响应系统变化，避免重复订阅或另存一份偏好。
- 移动端复用 `page-meta` 和 [MobileNavigation](../../../mini/src/components/MobileNavigation.vue)，保留平台条件编译、胶囊避让、底栏安全区和跳转防重。微信网页容器用原生导航，H5 网页在自定义导航下显示。编辑页通过 [protectEditor](../../../mini/src/utils/common.ts) 在回显完成后记录初值，`before-back` 和 `modified` 共用离开判断与 `dirty`。保存成功后再解除保护。H5 键盘和焦点处理限定在当前可见页面。
- 登录与注册复用各端 `LiquidMetal`。PC 与 H5 按需加载 `@paper-design/shaders` 和[共享参数](../../../shared/liquid-metal.ts)，不可见时暂停，离开时释放，无法渲染时回退静帧。微信使用预渲染 WebP 图集，避免把浏览器着色器打进小程序包。后台动效沿用 `pc-web/src/utils/theme.ts` 和移动端全局样式。

## 列表、筛选与文件

- PC 复用 `VirtualTable`、[TableFilters](../../../pc-web/src/components/TableFilters.vue)、`RightToolbar`、`Pagination` 和 `useTableQuery`。表格使用稳定的 `tableId` 与业务行键，外置工具栏绑定当前表格的列设置。空结果重置使用对应筛选实例的 `resetApplied`。区分加载、无数据、无权限和失败，支持重试，防止慢请求覆盖新结果。
- 列图标用 `column.icon` 或 `fieldIcon(title)`，由 `VirtualTable` 在表头统一绘制。行插槽只保留由记录决定的图标。排序由表头按钮的原生点击和键盘激活冒泡给 V2，每次仅发一次查询。活动列 `aria-sort` 与请求方向一致，其余为 `none`。
- 区分静态悬停、容器上浮与选中扫光。PC 在 `enableGlassMotion` 里委托，绑定实际承载玻璃的容器。虚拟滚动期间取消上浮。移动端展开卡片由公共样式绘制，页面默认背景和阴影只作用于未展开状态。
- 多选表格在 `columnMenu.selection` 中保留总数量和本页可清空数量，零选中时只保留布局空间。勾选后移出鼠标，验证选中态保留、工具栏不换行和清空本页的行为。
- 编辑筛选只改草稿。移除一个已应用条件时保留其他未搜索输入，摘要用 `filterLabelOnly` 隐去长正文与敏感值。输入法组字、下拉和日期选值不触发外层提交。移动端快速回车要用最终输入值，不能依赖节流前的模型值。
- 字段顺序、条件类型与参数名使用 `filterFields` 返回的配置。直接字段保留原名，扩展条件使用顶层 `filterXxx`，时间使用 `beginXxx` 和 `endXxx`。列表与导出共享筛选语义，分页参数只用于分页。禁止构造 `params[xxx]`、数据库列名或 SQL 操作符。
- 字符串按业务定义模糊搜索，编号和其余普通值按等值查询，时间按区间、枚举按选值。排除 `delFlag`、`version`、`lockVersion`，不提供密码明文或散列匹配。重置保留角色、字典等上下文。查询可重置页码，禁止强制滚动回顶。
- 复用字典、地区选择、金额输入、文件及图片组件。PC 上传队列在浏览器异步执行。三端使用 `/common/uploadToken` 返回的地址和表单字段，文件放最后，上传成功后再关联业务数据。Excel 导入走原业务接口，模板和导出按各自的下载接口处理。

## 树形数据

- 先查数据结构与真实行键。嵌套数据用 [treeRows](../../../shared/tree-branches.ts)，通过 `childrenOf` 只返回当前可见的子节点。PC 树表在 `VirtualTable` 设置 `treeColumn`，复用展开键和可见行索引，保持行数、占位、折叠及虚拟滚动一致。不要在回收的 DOM 上缓存前后行关系。
- 移动菜单、部门的平铺列表用 `listedTreeRows`，先按可见父级分组再分页，同级保留接口顺序。缺失父级或无根的记录独立显示。移动列表、权限树和树选择器复用 [TreeGuides](../../../mini/src/components/TreeGuides.vue) 的 `branch.lines` 与 `branch.open`。`parents` 供父子勾选联动，`branch` 只用于显示。已停用的选项保留原值回显，禁用选择。
- PC 树形下拉的样式作用于选项所在行，避免同时给内层 `.el-select-dropdown__item` 绘制选中态。参考[上级菜单回归](../../../pc-web/tests/system/trees.ts)。
- PC 角色授权用 [TreeFinder](../../../pc-web/src/views/system/role/TreeFinder.vue) 在完整树中定位，当前节点与勾选分离。移动端搜索保留祖先路径，仅作为路径的节点禁选，搜索中隐藏批量操作。勾选及提交仍依据完整权限数据。
- 移动端[权限树](../../../mini/src/pages/work/edit.vue)与[列设置](../../../mini/src/pages/work/list.vue)由原生 `checkbox-group` 的 `change` 统一更新，避免复选框拦截行点击或重复切换。分别点击文字和勾选框，核对每次只切换一次，并验证禁用项与父子联动。
- 连线只表达当前树的父子与同级关系。操作日志的调用拓扑另按 `previousOperId` 和 `parentOperId` 计算执行先后，不从共同父节点推断并行。

## 日期与节假日

- [共享日历](../../../shared/holiday.ts)的 `createHolidaySource` 通过 [PC](../../../pc-web/src/api/system/holiday.ts) 和[移动端](../../../mini/src/api/system/work.ts)的 `getHolidayCalendar(year)` 读取 `POST /system/holiday/detail`，请求体为 `{year}`。复用同年度在途请求、日缓存、相邻年度补读和重试。`POST /system/holiday/sync` 仅用于明确的同步操作，筛选与重试都不得触发同步。
- PC 复用 [HolidayDatePicker](../../../pc-web/src/components/HolidayDatePicker.vue)，区间输入框与挂载到页面外层的日历面板都要响应 Esc。移动端参照[工作台列表](../../../mini/src/pages/work/list.vue)，通过 `calendar-extras` 传递标记与区间信息。[日历组件](../../../mini/src/uni_modules/uni-datetime-picker/components/uni-datetime-picker/calendar.vue)旋屏时定位选中周，手选时不跳动，关闭和卸载清理监听及延迟任务。取消恢复打开时的值，清空移除首尾，选假期不发起列表搜索。
- 整日区间含首尾，默认从 `00:00:00` 到 `23:59:59`，PC 可调整时间。使用 `dateKey` 保留本地公历日期，以 `rangeStats` 统计自然日。工作与休息只看 `dayType`，补班计入工作，普通周末和公告放假计入休息。`events` 可同日多项，不能据节名猜测放假。
- 快捷假期按同名、同类型且日期连续的公告合并。跨年和闰日、同日多节、反向选择、取消与清空要验证。数据不足时只展示自然日与提示，读取失败支持重试，保留普通选日和统一鉴权处理。详见[日历业务文档](../../../doc/design/节假日日历业务计划和实施.md#三端日期选择器与节假日联动)。

## 交付自检

- 按改动验证成功、空结果、无权限、失败重试、重复提交、竞态及长编号精度。变更共用字段时比对各端请求与回显，确认原有业务流程仍可完成。
- PC 在 `pc-web` 运行本地 `vue-tsc --noEmit` 和 `npm run build:prod`。移动端在 `mini` 运行 `npm run type-check`，按受影响平台运行 `npm run build:h5`、`npm run build:mp-weixin`。修改三端通用逻辑时覆盖三端。
- 按涉及功能核对字段文字、图标、必填校验和帮助焦点。树表覆盖折叠、筛选、虚拟滚动和移动端分页。修改主题或导航时检查首次跟随、手动选择后重进、恢复自动、窄屏和返回保护。小程序检查页面与组件注册、WXML、WXSS 和资源体积，核对条件编译结果。
- 说明实际完成的类型检查、构建、浏览器联调和真机验证。构建成功不能代替真机验证，构建命令不包含上传发布。
