---
name: ruoyi-frontend
description: 开发、修复或审查若依基座 PC Web、H5、微信小程序和 shared 的源码与测试。用于 TSDoc、接口文档、TypeScript 显式类型、公共 API、Hooks、Pinia、常量与工具函数、静态资源复用与打包、Vue 页面、表单校验、错误提示、字典选项、共享测试数据与断言、列表、鉴权、上传和三端联调。页面布局、组件或交互改动同时使用 ruoyi-ui，涉及服务端改动再加载 ruoyi-backend。
---

# 若依前端开发

先读仓库根目录的 [公共约束](../../../AGENTS.md)。明确哪些端在使用目标功能，沿着页面、端内绑定、共享 API、请求封装、后端 DTO 和 VO 核对数据流。仅要求审查时列出实际偏差与影响。用户已要求整改时直接修改并验证。

## 显式类型

- 覆盖 `pc-web`、`mini`、`shared` 的自研源码、测试、构建脚本和手写声明。TypeScript 与 Vue 脚本中，`const`、`let`、解构、类字段、参数（含默认值）、函数和回调返回值均显式标注。模板内联回调也写参数和返回类型。无返回值用 `void`，异步用 `Promise<T>`。自研 JS、CJS 和 HTML 内联脚本用 JSDoc 标注。
- 显式声明组件事件、响应式状态、Pinia 和请求泛型，如 `const loading: Ref<boolean> = ref<boolean>(false)`。类型可复用 `typeof`、`ReturnType` 和已有接口。禁止隐式或显式 `any`、关闭检查或用强制断言掩盖类型错误。外部未知值和异常用 `unknown`，先收窄再读取。
- TypeScript 的 `for…of`、`for…in` 循环变量不能直接标注，给来源集合或对象明确类型，检查循环项和模板作用域的实际类型。不要手改第三方依赖、`mini/src/uni_modules` 或自动生成的声明来消除类型错误。

## TSDoc 与接口文档（必遵）

- 新增或修改 `shared`、`pc-web`、`mini` 的自研 TypeScript、Vue 脚本、手写声明和测试时，同步编写或更新中文 TSDoc。所有函数、方法、构造器和接口方法签名在声明前写 `/** ... */`，覆盖具名箭头函数、私有方法、API 工厂、Hooks、Pinia 动作、工具函数、页面和组件事件处理方法。方法体内的步骤、分支说明及局部函数注释只用 `//`。
- 首行说明业务用途。按实际签名写 `@typeParam T - 说明`、`@param 参数名 - 说明` 和 `@returns`，异步方法说明 Promise 完成后的结果，构造器及同步 `void` 方法省略返回说明。调用方需要处理的异常或拒绝条件用 `@throws` 说明。
- 请求方法标明 HTTP 方法、实际路径、参数约束和响应内容，按需说明权限、分页、二进制下载与副作用。对照后端 Javadoc 和真实 DTO、VO，区分 `R<T>`、`PageRes<T>` 和空响应。共用方法在[共享 API 签名](../../../shared/api/system/notice.ts)维护完整文档，工厂内同名实现和端内直接绑定复用该文档，端内新增行为单独说明。
- 接口、类型别名、实体模型及其嵌套字段、组件属性和事件签名逐项写清含义，按需说明可选、可空、默认值、单位和格式。业务常量、枚举及各枚举项、固定选项表及其成员都要说明用途与取值含义。
- 状态、类型、标记等固定选项必须用 `@see` 关联真实定义。同文件可写 `@see {@link 枚举名}`，跨文件用相对链接指向已有常量或枚举。只有后端定义时直接链接 Java 枚举，说明传输编码与含义。列表、筛选、详情和表单中同一语义保持一致，不为注释新增运行时依赖或重复定义。

[公告状态示例](../../../shared/types/system/notice.ts)中的链接相对 `shared/types/system/notice.ts` 解析，其他目录按实际位置调整。

```ts
/**
 * 公告状态，0 正常，1 关闭
 *
 * @see [NoticeStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeStatus.java)
 */
status?: '0' | '1'
```

## 定位实现与复用

| 改动 | 优先检查 |
| --- | --- |
| PC Web | `pc-web/src` 下的 `views`、`components`、`api`、`types`、`utils/request.ts` 和 `store/modules`。沿用 Vue 3、TypeScript、Element Plus 和现有状态管理。 |
| H5、微信小程序 | `mini/src` 下的 `pages`、`components`、`api`、`utils/request.ts`、`store` 和 `pages.json`。沿用 uni-app、TypeScript 及平台条件编译。 |
| 三端共用 | 先查 [shared](../../../shared/) 中的同类模块。已有[字段与显示工具](../../../shared/ui-fields.ts)、[筛选定义](../../../shared/table-filters.ts)、[错误处理](../../../shared/error-code.ts) 等继续在原处维护。 |

- Web 与 Mini 共用的契约和行为在现有 `shared` 目录维护一份，两端用 `@shared/*` 引用。共享模块内部用相对路径，纯类型使用 `import type` 或 `export type`。单端功能和页面专属逻辑留在使用处。未经授权不新增目录或架构层级、不拆分组件，不为减少行数抽象或改动无关模块。
- 保留 [PC](../../../pc-web/package.json) 与 [Mini](../../../mini/package.json) 各自的 Vue、Pinia 版本和运行时。共享业务模块用纯 TypeScript，通过参数接收状态、请求与回调。禁止反向引用端内模块、直接引入 Vue、Pinia、Axios 或调用 DOM、`uni`、`wx`。
- 涉及页面、组件或交互时同时遵循 [ruoyi-ui](../ruoyi-ui/SKILL.md)。变更 API 契约时与 [ruoyi-backend](../ruoyi-backend/SKILL.md) 对照，核对列表、详情、编辑、导出及移动端使用处。

## 共享模块与端内职责

| 共享位置 | 职责与边界 |
| --- | --- |
| [types](../../../shared/types/index.ts) | 按业务定义共用查询、表单、响应和嵌套字段类型，从现有入口导出。端内可重新导出共享类型，禁止重复声明。工作台的 `WorkRow`、`WorkForm` 只描述动态界面。 |
| [api](../../../shared/api/) | 参照 [createUserApi](../../../shared/api/system/user.ts)，由工厂接收 [HttpClient](../../../shared/api/client.ts)，统一路径、参数白名单、请求选项和返回类型。[PC API](../../../pc-web/src/api/system/user.ts) 与 [Mini 工作台](../../../mini/src/api/system/work.ts) 用 `apiClient()` 绑定，`workApi` 映射共用方法。单端接口、文件读写及传输留在各端。 |
| [hooks](../../../shared/hooks/) | `useDict` 允许 PC 注入计算属性，Mini 等待字典加载。`usePermission` 延迟读取当前用户。`useTableQuery` 只回写最新结果，关闭时取消旧请求的回写。`useVersion` 负责更新锁与在途写入，监听、弹窗和微信更新管理由端内处理。 |
| [stores](../../../shared/stores/) | 复用[用户状态与动作](../../../shared/stores/user.ts)和[字典缓存](../../../shared/stores/dict.ts)的工厂。[PC](../../../pc-web/src/store/modules/user.ts) 和 [Mini](../../../mini/src/store/modules/user.ts) 各自 `defineStore`、创建响应式状态并注入请求、存储和平台回调。每个 Pinia 实例独立持有状态、缓存和在途请求，禁止模块级共享用户数据。 |
| [constants](../../../shared/constants/) 与 [utils](../../../shared/utils/) | 复用外观、鉴权、分页、超时、上传限制和版本常量，以及校验、权限判断、筛选、分页和消息去重函数。平台提示、跳转和生命周期留在端内。 |
| [表单](../../../shared/utils/form.ts) 和[字段](../../../shared/ui-fields.ts) | 共用必填、长度、格式、密码策略及一致性检查。排序整数范围、菜单参数的判断和文案放在对应字段定义旁。 |
| [错误提示](../../../shared/error-code.ts) | 共用错误码说明、网络异常和上传等兜底提示，使用 `isNotified` 判断是否已提示。会话变更文案复用[用户状态](../../../shared/stores/user.ts)中的定义。 |
| [测试数据](../../../shared/tests/fixtures.ts) 和[公共断言](../../../shared/tests/assertions.ts) | 共用隔离账号、临时密码、联系方式、非法菜单参数和排序边界。请求格式、业务码、分页、登录锁定等断言独立于页面选择器。仅供 Node 测试引用，不得从应用入口导入。 |
| [assets](../../../shared/assets/) | 共用图片、字体和授权文件各保留一份源文件。平台专用资源按下方规则处理。 |

字典记录统一通过 [labelOption 和 textOption](../../../shared/stores/dict.ts) 转换，PC 使用 `label`，Mini 使用 `text`。保留原始字符串值、标签类型和自定义样式，特别检查空值、`"0"`、前导零和超长编号。禁止在页面按真值过滤、转成数字或重复映射接口字段。已有 `label` 的选项通过 `asTextOption` 转换。[回显样式](../../../shared/table-filters.ts)由筛选和两端编辑页共用，新增值时核对后端枚举。

换号、退出或刷新后，旧请求不得覆盖新资料、恢复已清空的字典或删除其他窗口的新令牌。同一字典的并发读取合并，强制刷新以新请求为准。保留 PC 路由守卫拉取资料、Mini 登录后先取资料再跳转的时序。

## 静态资源与构建

- 合并前比对文件内容、尺寸、使用场景和实际引用。共用图片放在 [images](../../../shared/assets/images/)，通过 `@shared/assets/images/...` 显式导入或在样式中引用。不要把已导入的文件再放到 `pc-web/public` 或 `mini/src/static`，避免 H5 同时生成带哈希的文件和原路径副本。禁止把整个共享目录复制进产物。
- 共用字体和声明放在 [fonts](../../../shared/assets/fonts/)。两端入口引入同一份 [JetBrains Mono 样式](../../../shared/assets/fonts/jetbrains-mono.css)。PC 和 H5 按引用加载字体，微信由 [weixin-ui-assets](../../../mini/vite.config.ts) 内联到 WXSS。改动路径时同时核对转换逻辑和 [PC 开发服务器](../../../pc-web/vite.config.ts)的 `server.fs.allow`，在开发模式实际请求样式引用的文件。
- 授权原文放在 [licenses](../../../shared/assets/licenses/)，同步维护[构建插件](../../../shared/vite-assets.ts)的文件清单。开发和构建保留 PC 根目录、移动端 `static/` 与 `static/font/` 的公开路径。插件只在 Vite 配置中引入，类型由各工程的 Vite 提供。PC 和 H5 独立生成版本号，共用 `version.json` 输出逻辑，微信使用平台更新。
- 彩色图标从 `@fluentui/svg-icons` 显式导入。PC 和 H5 由 Vite 内联或输出独立 SVG，浏览器须能解码实际地址。微信构建时生成本地 PNG。两端保持同一图标包版本和授权文件。Logo、favicon、不同裁切或尺寸的纹理、TabBar 和微信动画图集按平台保留。

## 接口契约与请求

1. 普通业务按 DTO 传 JSON 对象，查询用 `http.query<PageRes<SysUser>>` 或 `http.query<R<T>>`，写入用 `http.post<R<T>>`，两者都发 POST。[PC 请求层](../../../pc-web/src/utils/request.ts)保留 Axios 拦截、写入防重与版本切换等待。[Mini 请求层](../../../mini/src/utils/request.ts)通过 `uni.request` 处理会话校验和失效跳转。按接口保留 `anonymous`、`silentError`、`repeatable` 和 `timeout` 语义。禁止在页面硬编码地址、绕开请求层或用假数据代替业务接口。
2. 对照[共用响应](../../../shared/types/common.ts)写全泛型。普通 `R<T>` 取 `data` 和 `msg`，无业务数据用 `R<void>`。分页参数用 `BasePageDto`，`PageRes<T>` 的列表在 `data`，`total`、`pages`、`pageNum`、`pageSize` 和 `message` 在顶层。按真实条件声明可空字段，如[验证码开关](../../../shared/types/login.ts)和[上传签名](../../../shared/types/upload.ts)。二进制下载沿用下载封装，区分文件与 JSON 失败回执。
3. 普通业务只认数字 `200` 成功，缺少 `code` 也不能判成功。细分业务码、服务端提示、认证失效、无权限、警告及网络异常交由统一机制处理。不要在页面重复弹错、重复跳转或为旧字段加兜底。
4. 字符串雪花 ID 从路由、表单、树和勾选值到请求与回显始终为字符串，禁止用 `Number`、`parseInt`、一元加号或数值型绑定转换。地区代码保留原值且不得编辑。其他主键按接口实际类型处理。
5. 新增、编辑分别按对应 DTO 显式挑选可提交字段，保留合法的 `0` 和 `false`。不得直接展开列表行或详情对象作为写入参数，不传内部权限范围、审计字段或通用 Map。区分缺省、清空和未修改，按契约传递版本号。
6. 前端校验和按钮可见性用于交互，后端仍须校验和鉴权。沿用现有字典、权限指令、路由守卫及登录态处理。提交期间防重复，失败时保留可修正的输入，成功后按现有流程更新结果。

## 表单、外观与导航

- 先区分必填和可选，再复用同一条格式规则。个人资料中的手机和邮箱必填，管理表单选填时允许空值。纯空白文本、密码原文、注册账号的裁剪时机和隐藏字段分别按业务处理。注册使用默认字符策略，依赖会话配置的页面显式传入策略编号。
- [PC 校验适配](../../../pc-web/src/utils/validate.ts)负责 Element Plus 触发时机和确认密码回调，[Mini 校验适配](../../../mini/src/utils/validate.ts)负责 uni-forms 的长度键、错误文案和空白检查。逐项校验用 `fieldError`。保留各端失焦、提交、定位与草稿保护，不给共享规则附加组件状态。
- 请求层统一选择错误提示，端内负责取消、静默、通知和跳转。保留原错误及业务码，页面只在请求层尚未提示时补充提示。校验失败应定位具体输入，不发送无效写请求。

- PC 按钮的异步确认流程通过 [AsyncButton](../../../pc-web/src/components/AsyncButton.vue) 的 `action` 返回完整 Promise，防止重复点击。取消和 Esc 退出后保留原数据，检查浏览器无未处理的异常。
- 操作图标与文字颜色取自[动作表](../../../shared/button-actions.ts)。状态 Tag 和正反选项用 `statusTone` 匹配完整显示含义，不根据 `0/1` 或 `Y/N` 推断。保留无匹配项的原有字典样式。移动端单选通过选项的 `tagClass` 传递颜色。
- PC 开关沿用[地区管理](../../../pc-web/src/views/system/region.vue)的受控值与异步确认，取消或失败保留原值。滑块回弹由 [enableGlassMotion](../../../pc-web/src/utils/theme.ts) 监听实际位移触发，避免在按下、挂载、加载变化时提前播放。检查键盘、双向切换、取消和窄列裁剪，参考[地区回归](../../../pc-web/tests/system/content.ts)。
- 移动端由选择器打开状态控制输入框聚焦，取消和关闭时撤销高光。检查 `uni-data-checkbox` 的分段与多选两种渲染，尤其是岗位或角色超过两项时的选中、禁用和深色底色。保持原有表单类型和载荷。
- 导航和功能入口复用 [colorIcon](../../../shared/color-icons.ts)，字段名旁用 [fieldIcon](../../../shared/field-icons.ts) 的 `artwork`，未命中时沿用 Element Plus、uni-icons 或原 SVG。动作按钮保留 `currentColor`。保留文字标签，不靠图标推导业务字段。按业务含义区分重名图标，核对编辑、详情和变更记录。
- PC 的 [FieldItem](../../../pc-web/src/components/FieldItem.vue) 封装 `el-form-item` 并透传属性，保留 `label`、`prop`、规则和输入绑定。帮助用 `hint`，只读字段或自定义标签用已注册的 `FieldLabel`。移动端用 [FieldLabel](../../../mini/src/components/FieldLabel.vue) 和 `uni-forms-item` 的 `#label`，传入 `form` 和真实的 `required`，只读场景直接渲染标签。
- 外观模式、选项和校验复用[共享外观定义](../../../shared/constants/appearance.ts)。PC 沿用 `pc-web/index.html` 首屏判定与 `store/modules/settings.ts` 的 `useColorMode`。H5 和微信小程序使用 `mini/src/store/modules/config.ts` 与 `$appearance`。仅在自动模式响应系统变化，避免重复订阅或另存一份偏好。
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
- 复用字典、地区选择、金额输入、文件及图片组件。三端通过 [getUploadToken](../../../shared/api/upload.ts) 请求 `/common/uploadToken`。公开图片的 `url` 为字符串，任务上传的 `url` 可为空，带 `uploadId` 的任务才使用 `probeUrl`。PC 上传队列在浏览器异步执行。按签名返回的地址和字段上传，文件放最后，成功后再关联业务数据。Excel 导入走原业务接口，模板和导出按各自的下载接口处理。

## 树形数据

- 先查数据结构与真实行键。嵌套数据用 [treeRows](../../../shared/tree-branches.ts)，通过 `childrenOf` 只返回当前可见的子节点。PC 树表在 `VirtualTable` 设置 `treeColumn`，复用展开键和可见行索引，保持行数、占位、折叠及虚拟滚动一致。不要在回收的 DOM 上缓存前后行关系。
- 移动菜单、部门的平铺列表用 `listedTreeRows`，先按可见父级分组再分页，同级保留接口顺序。缺失父级或无根的记录独立显示。移动列表、权限树和树选择器复用 [TreeGuides](../../../mini/src/components/TreeGuides.vue) 的 `branch.lines` 与 `branch.open`。`parents` 供父子勾选联动，`branch` 只用于显示。已停用的选项保留原值回显，禁用选择。
- PC 树形下拉的样式作用于选项所在行，避免同时给内层 `.el-select-dropdown__item` 绘制选中态。参考[上级菜单回归](../../../pc-web/tests/system/trees.ts)。
- PC 角色授权用 [TreeFinder](../../../pc-web/src/views/system/role/TreeFinder.vue) 在完整树中定位，当前节点与勾选分离。移动端搜索保留祖先路径，仅作为路径的节点禁选，搜索中隐藏批量操作。勾选及提交仍依据完整权限数据。
- 移动端[权限树](../../../mini/src/pages/work/edit.vue)与[列设置](../../../mini/src/pages/work/list.vue)由原生 `checkbox-group` 的 `change` 统一更新，避免复选框拦截行点击或重复切换。分别点击文字和勾选框，核对每次只切换一次，并验证禁用项与父子联动。
- 连线只表达当前树的父子与同级关系。操作日志的调用拓扑另按 `previousOperId` 和 `parentOperId` 计算执行先后，不从共同父节点推断并行。

## 日期与节假日

- [共享日历接口](../../../shared/api/system/holiday.ts)的 `getHolidayCalendar(year)` 以 `{year}` 读取 `POST /system/holiday/detail`。[PC](../../../pc-web/src/utils/holiday.ts) 和[移动端](../../../mini/src/pages/work/list.vue)向 [createHolidaySource](../../../shared/holiday.ts) 传入读取方法与 `shallowReactive`，复用同年度在途请求、日缓存、相邻年度补读和重试。[PC 同步接口](../../../pc-web/src/api/system/holiday.ts)仅用于明确的同步操作，筛选与重试都不得触发同步。
- PC 复用 [HolidayDatePicker](../../../pc-web/src/components/HolidayDatePicker.vue)，区间输入框与挂载到页面外层的日历面板都要响应 Esc。移动端参照[工作台列表](../../../mini/src/pages/work/list.vue)，通过 `calendar-extras` 传递标记与区间信息。[日历组件](../../../mini/src/uni_modules/uni-datetime-picker/components/uni-datetime-picker/calendar.vue)旋屏时定位选中周，手选时不跳动，关闭和卸载清理监听及延迟任务。取消恢复打开时的值，清空移除首尾，选假期不发起列表搜索。
- 整日区间含首尾，默认从 `00:00:00` 到 `23:59:59`，PC 可调整时间。使用 `dateKey` 保留本地公历日期，以 `rangeStats` 统计自然日。工作与休息只看 `dayType`，补班计入工作，普通周末和公告放假计入休息。`events` 可同日多项，不能据节名猜测放假。
- 快捷假期按同名、同类型且日期连续的公告合并。跨年和闰日、同日多节、反向选择、取消与清空要验证。数据不足时只展示自然日与提示，读取失败支持重试，保留普通选日和统一鉴权处理。详见[日历业务文档](../../../doc/design/节假日日历业务计划和实施.md#三端日期选择器与节假日联动)。

## 交付自检

- 检查本次新增和修改的声明是否有 TSDoc，核对参数名、返回值、请求路径、字段含义和编码类型，确认 `@see` 及相对链接可解析。批量调整注释时用 TypeScript 语法树和 Vue 单文件组件解析结果检查遗漏及意外的逻辑、模板或样式变化。
- 按改动验证成功、空结果、无权限、失败重试、重复提交、竞态及长编号精度。变更共用字段时比对各端请求与回显，确认原有业务流程仍可完成。
- 显式标注需单独检查，`strict` 仍允许推断。批量整改按语法树检查 TS、MTS、Vue 脚本及模板回调。单独对 `pc-web/tests`、`mini/tests` 和 `shared/tests` 联合做类型检查，覆盖 `.ts` 和 `.mts`。Node 直接运行的跨目录测试使用带扩展名的相对路径，浏览器操作和平台模拟留在各端。
- PC 在 `pc-web` 运行本地 `vue-tsc --noEmit` 和 `npm run build:prod`。移动端在 `mini` 运行 `npm run type-check`，按受影响平台运行 `npm run build:h5`、`npm run build:mp-weixin`。修改共享业务逻辑时完成两端类型检查和三端构建，并在 `pc-web` 用 Node 24 运行 `node --experimental-strip-types tests/shared.ts`，覆盖[表单边界、错误提示、字典映射与并发、请求和分页断言、写入字段及会话切换](../../../pc-web/tests/shared.ts)。
- 修改共用资源或构建插件后，完成两端类型检查和三端生产构建，再在 `pc-web` 运行 `node --experimental-strip-types tests/assets.ts`。[产物回归](../../../pc-web/tests/assets.ts)按内容检查头像、登录静帧、字体、授权文件及版本清单。浏览器验证解码和字体加载，微信核对本地引用、包体积及条件编译，防止残留 `?inline` 或源码路径。
- 涉及跨端读写时，按 [PC](../../../pc-web/tests/system/support.ts)、[H5](../../../mini/tests/h5.mts) 和[联合回归](../../../pc-web/tests/joint.ts)脚本的环境说明在隔离服务上验证。检查正式产物中没有测试代理路径或隔离地址。
- 按涉及功能核对字段文字、图标、必填校验和帮助焦点。树表覆盖折叠、筛选、虚拟滚动和移动端分页。修改主题或导航时检查首次跟随、手动选择后重进、恢复自动、窄屏和返回保护。小程序检查页面与组件注册、WXML、WXSS 和资源体积，核对条件编译结果。
- 分别报告类型检查、共享测试、三端构建、浏览器联调、宿主 API 模拟、微信开发者工具和真机验证的实际结果与未覆盖项。构建命令不包含上传发布。
