---
name: ruoyi-backend
description: 开发、重构、排查或审查若依基座的 Java 后端与测试，检查 Javadoc、Apifox 接口文档、Lombok、显式类型、Spring Boot 接口、DTO 与 VO、Service、Facility、OpenFeign、事务和数据访问。设计或调整表结构时结合 ruoyi-db-design，生成 MyBatis 代码或修改 Mapper 与 XML 时结合 mybatis-code-helper。仅消费既有接口的前端任务无需加载。
---

# 若依后端开发

遵循 [公共约束](../../../AGENTS.md)。先定位入口、所属表、业务方法、实际读写路径和调用方，分清新增代码、已有手写逻辑和 MCP 生成内容。仅要求审查时按影响列出问题与依据。用户已要求整改时直接修改并验证。

## Java 显式类型

- 所有模块的自研主代码和测试都要显式声明类型。禁止 Java `var`、Lombok `var` 和 `val`，包括局部变量、增强 for、try 资源和 Lambda 参数。Lambda 写成 `(SysUser user) -> user.getUserId()`，多参数逐个标注。
- 集合、响应和其他泛型写全类型实参，构造器和泛型构造器引用同样适用，如 `List<String> ids = new ArrayList<String>()`、`ArrayList<String>::new`。禁止空菱形 `<>`、省略泛型参数的裸类型或用 `Object` 代替已知业务类型。保留类型明确的方法引用和既有生成边界。

## Javadoc 与 Apifox（必遵）

- 新增或修改自研 Java 声明时，同步编写或更新中文 Javadoc，使用 `/** ... */` 放在声明及其注解之前。覆盖主代码和测试中的所有类型、显式构造器及方法，包括接口声明、实现、重写、私有和静态方法。Controller、Feign、Service、Facility、Mapper、Converter、工具类等各层均适用。方法体内的说明只用 `//` 行注释，解释约束、分支原因和边界情况。
- 按 [Apifox 注释规范](https://docs.apifox.com/5801730m0) 在控制器类首行写业务分组名，接口方法首行写简明的接口名称，随后按实际行为说明权限、限制、关键副作用和响应方式。所有方法写清用途，按签名逐项写 `@param`（含 `@param <T>`）、非 `void` 方法的 `@return` 和声明抛出或调用方需处理的 `@throws`。构造器和 `void` 方法不写 `@return`，流式输出在方法说明及对应参数中交代。
- 实体、DTO、VO、POJO、嵌套对象及其每个字段都要写清业务含义，按需注明必填条件、缺省与空值、单位、格式、范围及版本约束。记录类组件用类级 `@param` 逐项说明。常量、枚举类、枚举项和枚举字段逐个写 Javadoc，枚举项注明中文含义与实际编码。
- 状态、类型、标记等固定选项在实体、入参、筛选条件和返回字段上均用 `@see` 引用对应枚举类。优先复用语义一致的枚举，缺失时按下文约定定义 `IEnums` 枚举。核实字典、常量与传输类型，不能只在括号里列值或仅凭编码相同复用枚举。项目的 [Apifox 配置](../../../.apifox-helper.properties) 取 `value`，禁止引用私有字段 `#value` 或 `#label`。保留原有字段类型，导入导出使用显示文本时明确说明。

[公告状态示例](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/vo/SysNoticeTopVo.java)中，`"1"` 表示关闭，定义见 [NoticeStatus](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/NoticeStatus.java)。

```java
/**
 * 公告状态
 *
 * @required
 * @NotNull
 * @see com.ruoyi.common.enums.NoticeStatus
 */
private String status;
```

### 响应字段的必有性与空值

按控制器的业务成功分支检查 JSON 中的键和值。每个标签在 Javadoc 中单独写一行，保留枚举的 `@see`。项目通过 [Apifox 配置](../../../.apifox-helper.properties) 读取这些标签。不要为生成文档给 VO 增加校验注解，也不要据此推断请求 DTO 的必填性。

#### 顶层 data

- 普通响应 [R.data](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/R.java) 只标 `@required`。空值规则按接口解析，禁止在通用字段上统一加 `@Nullable` 或 `@NotNull`。
- `R<Void>` 的成功响应包含 `"data": null`，由插件按泛型识别，无需重复标注。其他 `R<T>` 默认返回非 null 的数据。逐个检查所有成功分支，包括服务和转换器的返回值。若确实可能返回 `"data": null`，在 **Controller 方法** 的 Javadoc 单独写 `@Nullable data`，并在 `@return` 写清触发条件。参见 [按键名读取参数值](../../../server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business/SysConfigController.java)。
- `R.detail` 查不到记录时抛业务异常。空字符串、空数组、数字 0、对象中的可空子字段以及失败响应中的 null 均不触发方法级标记。分页 [PageRes.data](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/core/page/PageRes.java) 保持 `@required` 和 `@NotNull`，空页返回 `[]`。直接写响应流或 HTTP 状态的接口不套用此规则。

#### VO、嵌套对象及仅由 getter 输出的属性

| 成功响应中的实际行为 | Javadoc 标签 | 示例 |
| --- | --- | --- |
| 键必有，值不能为 `null` | `@required` 和 `@NotNull` | `SysLoginVo.token`、空页也返回数组的 `PageRes.data` |
| 键必有，值允许为 `null` | `@required` 和 `@Nullable` | 新增表单的 `SysUserDetailVo.user` |
| 键可能省略，出现时值不能为 `null` | 仅 `@NotNull` | 空列表会被省略的 `SysMenuTreeVo.children` |
| 键可能省略，出现时也允许为 `null` | 仅 `@Nullable` | 按实际分支标注，说明省略或返回 `null` 的条件 |

- `@required` 只描述键是否必有。`@NotNull` 与 `@Nullable` 二选一，空字符串、空数组、`0` 和 `false` 均不等于 `null`。共享模型按所有合法返回分支判断，单个接口更严格的保证写在该方法的 `@return` 中。
- 同时核对 Jackson 配置、类和字段上的 `@JsonInclude`、实际查询投影、关联查询、转换器与默认值。按 `@JsonProperty` 的输出名称核对，跳过 `@JsonIgnore`、静态字段和非 JSON 响应。字段已有同名 getter 时只标一处。
- 若 IDEA 报「错误标签」，在项目检查配置的 `JavadocDeclaration` 中将 `required`、`NotNull`、`Nullable` 加入自定义标签列表，无需加 `@`，保留其他 Javadoc 检查。项目的 `.idea` 目录不随 Git 分发。

## 结构与生成

- 保持现有扁平结构。禁止擅自增加包、子包、模块、层级或引入 DDD、CQRS、六边形架构、事件驱动等模式。不得以解耦、职责分离、行数或假设的扩展需求为由拆分代码。
- 以实际业务职责和维护成本判断是否需要调整，优先保证可读性、可追踪性、可调试性及实现的直接性。不得为了套用设计模式增加调用层级。
- 优先复用已有类、方法和 Hutool。普通私有方法能解决的问题不额外建类，严禁自造通用工具类或擅增 Manager、Handler、Processor、Helper、Strategy、Factory、Facade、Adapter 等业务类。多分支优先卫语句。结构确实无法满足需求时说明原因并取得授权。
- 系统表和业务表适用同一目录与命名规则。下表中的 `X` 是表对应的实体类名。每张表只保留一套相应的类和映射，直接放在指定目录，禁止按业务再分包。

| 产物 | 仓库相对位置 |
| --- | --- |
| `X`、`XxxDto`、`XxxVo`、`XxxPojo`、`XConverter` | `server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain` 下的 `entity`、`dto`、`vo`、`pojo`、`converter` |
| `XController` | `server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business` |
| `IXService`、`XServiceImpl`、`XServiceImplFacility` | `server/ruoyi-system/src/main/java/com/ruoyi/system/service` 本层、`impl`、`impl/facility` |
| `XMapper`、`XMapper.xml` | `server/ruoyi-system/src/main/java/com/ruoyi/system/mapper` 和 `server/ruoyi-system/src/main/resources/mapper` |
| Feign 接口 | `server/ruoyi-system/src/main/java/com/ruoyi/system/feign` |

- 生成表实体、Mapper、Mapper XML、Service、ServiceImpl、Controller 必须使用 MyBatis MCP，配合 [mybatis-code-helper](../mybatis-code-helper/SKILL.md)。先确认数据源、表结构及生成配置。项目默认和模块配置的实体源码根为 `server/ruoyi-common/src/main/java`，包名为 `com.ruoyi.common.core.domain.entity`。公共域对象禁止反向依赖业务模块。
- 严禁手写替代生成物或修改 MCP 已生成的方法及 XML 语句。通过对比生成结果辨认边界，保留手写业务代码。已有手写方法和自定义映射可按需求维护。插件缺失、表歧义或未输出指定产物时明确指出阻塞，继续可独立完成的工作。

## 接口与转换

- 表实体继承 `BaseEntity`。实体、DTO、VO、POJO 都加 Lombok 的 `@Data`、`@AllArgsConstructor`、`@NoArgsConstructor`、`@Accessors(chain = true)`、`@FieldNameConstants`。属性名用声明类的 `Fields` 常量，包括继承字段。
- 能由 Lombok 等价生成的 getter、setter、全参和无参构造器不重复手写。清理时保留校验、计算、初始化、特殊命名或序列化语义，核对方法可见性、返回类型、链式调用和敏感字段的日志输出。不得为省略样板代码改变调用契约。
- Controller 只保留映射、鉴权、日志、绑定、声明式校验、服务调用和响应输出。普通 JSON 返回 `R<T>`，无数据用 `R<Void>`，分页用 [`PageRes<XxxVo>`](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/core/page/PageRes.java) 并保留原分页总数。文件流、导出和模板直接输出二进制。
- 路径变量和简单标量沿用接口约定。复杂入参用 `XxxDto`，回显用 `XxxVo`，内部方法需要专用数据对象时用 `XxxPojo`。三者不继承其他实体。每个 DTO、VO 只归属一个 Controller 接口，不跨接口共享。禁止以 Map、裸 Object、数据库实体或其嵌套形式传参和回显。内部缓存、快照与数据范围参数不得暴露给调用方。
- 一张表只有一个 `XConverter`。用显式 getter 和 setter 按字段转换，方法按 `xxxDtoToX`、`xxxVoToX`、`xxxPojoToX` 及 `xToXxxDto`、`xToXxxVo`、`xToXxxPojo` 命名。DTO 转 VO 必须经过实体，禁止 Bean 拷贝或使用入参覆盖整条记录。
- 由服务端校验权限、数据范围和可写字段。查询 DTO 接收声明的顶层字段，扩展筛选用 `filterXxx`，时间区间用 `beginXxx`、`endXxx`。禁收客户端提供的内部数据权限、SQL 片段和列名。逻辑删除和版本字段不开放筛选。分页前应用过滤和权限条件，导出与列表保持一致。
- 业务失败抛 `ServiceException`，沿用 `ErrorCodeEnums` 和全局异常处理，保留细分业务码。系统异常由全局异常处理器处理，禁止吞异常。
- 调整契约时按 [ruoyi-frontend](../ruoyi-frontend/SKILL.md) 追踪实际调用方。多端共用接口从 [共享类型](../../../shared/types/) 和 [共享 API](../../../shared/api/) 核对请求字段、可空性、字符串 ID、版本号与响应结构，再检查各端绑定和测试。`R<Void>` 对应 `R<void>`，`PageRes<XxxVo>` 对应 `PageRes<T>`。前端复用同一接口不改变服务端 DTO、VO 的接口归属。

## ServiceImpl 与 Facility

1. 简单参数约束使用 Java 校验注解。Controller 中的手写校验、查询与业务分支全部下沉，禁止再保留 `checkParameters` 一类控制层私有方法。
2. ServiceImpl 负责获取所需数据、鉴权、流程决策、服务协作、事务和持久化。每个实现至多一个对应的 `XServiceImplFacility`，将实现中不依赖容器的私有辅助方法和非注解校验放在其中。
3. Facility 沿用 `@UtilityClass` 静态方法。允许使用方法参数传入的 `Validator` 执行校验。禁止注册 Bean、注入依赖、从容器取 Bean、传入 Mapper 或 Service、访问数据库、发起远程调用或编排业务。跨实体转换归 Converter。
4. 参照 [地区实现](../../../server/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/SysRegionServiceImpl.java) 和 [地区校验](../../../server/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/facility/SysRegionServiceImplFacility.java)。服务查询相关节点，Facility 在已传入的数据上检查层级，服务根据结果决定后续写入。

## 持久化与数据安全

- 单表查询和更新优先用 `LambdaQueryChainWrapper`、`LambdaUpdateChainWrapper`，用 `SFunction` 方法引用指定字段。可复用的单表查询可放在 Mapper 的 `default` 方法中。严禁字符串硬编码列名和 `.apply()`、`.sql()` 等 SQL 拼接。
- 多表关联必须写在 Mapper XML，禁止三表及以上关联。复杂 SQL 也放在 XML，业务常量通过参数传入。禁止无条件 UPDATE、DELETE 和 N+1。能批量查询或更新的不得循环访问数据库，空集合不能使限制条件失效。
- 生成前按 [ruoyi-db-design](../ruoyi-db-design/SKILL.md) 核对表设计。新表单列主键和实体主键属性均为 `id`。例如 `user.id` 映射为 `User.id`，虚拟外键 `user.clazz_id` 映射为 `User.clazzId` 并指向 `clazz.id`。雪花 ID 和对应关联属性均用 `String`。已有表按真实列名映射，保留既有复合主键及特殊主键语义。
- 核对 MP 自动填充、`@TableLogic` 和 `@Version` 映射，自定义写入也要处理版本冲突和受影响行数。
- 数量、库存、次数、积分、版本号按实际范围用整数。金额等精确运算用 `BigDecimal`，禁用 float、double。中间精度、舍入和最终结算按业务及表设计要求处理。
- 需要原子性的多次写入使用 Spring 声明式事务，显式指定回滚条件，核查自调用、捕获异常和跨线程导致的事务失效。余额、库存、积分、金额禁止无并发保护的先查后改。只有确需分布式互斥时才考虑 Lock4j，不为乐观锁引入依赖。
- 唯一性结合数据库唯一索引，禁止只依赖代码查询。订单、支付回调、退款、消息消费等可重复操作必须幂等。按根目录规范维护增量 SQL，不因修改无关接口而改表。

## 公共设施

- 常量、枚举按用途放入 `server/ruoyi-common/src/main/java/com/ruoyi/common` 的 `constant`、`enums` 根目录，禁止过度拆分，枚举实现 `IEnums`。配置类放 `server/ruoyi-framework/src/main/java/com/ruoyi/framework/config`，仅在依赖冲突或循环依赖时用 `server/ruoyi-common/src/main/java/com/ruoyi/common/config`。
- 远程 HTTP 统一用 OpenFeign，同一个远程客户端只保留一个 Feign 接口，不按业务拆分。结构化请求和回显显式定义 DTO、VO，按上游协议决定是否封装 `R<T>`，需要时每个客户端统一使用 `XxxBaseDto<T>`、`XxxBaseVo<T>`。
- 应用日志使用 Lombok `@Log4j2`。操作日志 `@Log` 只放在 Controller 或 Feign 方法上，不放客户端类型或 Service。默认可清除。优先使用有效 SkyWalking Trace ID，缺失时用 MP `IdWorker`。每个节点独立生成操作编号并用作投递幂等键，保留父子拓扑。
- 业务异步执行沿用 `virtualThreadExecutor`，保留登录、权限、数据源、语言、MDC 和调用链上下文，任务结束后恢复现场。禁止共享可变登录对象、Servlet 请求或跨线程传递事务。并行 Feign 调用应形成同一父节点下的不同分支。
- 字段变更审计用事务内业务方法的 `@ChangeAudit`，按实际前后快照比对。关联和批量操作显式声明。字段中文名用 `ChangeLogConstants` 与 Lombok `Fields` 维护，密码永不入审计。内置 admin 可查看其余完整审计值，其他账号按数据范围和脱敏规则展示。沿用[已确认的采集范围、失败策略及查看权限](../../../doc/design/变更日志审计业务计划和实施.md)，不要自动扩大范围。

## 交付自检

- 修改顶层 `data` 规则时，同批解析两种 `R<String>` 接口并交换顺序，确认 `/system/config/configKey` 允许 null、`/` 不允许 null。再核对 `R<Void>`、对象详情、普通列表、空页与嵌套可空字段，防止方法之间复用错误的空值设置。
- 用实际序列化结果核对键是否存在和是否为 `null`，覆盖空页、缺失关联、按条件省略等分支。在 Apifox 中分别核对「必需」和「允许为 null」。使用 JDK 标准 doclet 时以 `-tag required:fm:Required -tag NotNull:fm:NotNull -tag Nullable:fm:Nullable` 注册自定义标签。
- 逐项核对本次新增和修改的声明，确认 Javadoc 与签名、校验规则、实际返回及前端 TSDoc 一致，`@see` 能解析到正确枚举。批量改动用语法树检查遗漏，按需用 IDEA 或 JDK 文档检查验证引用。替换手写方法时验证既有调用和序列化结果。
- 同时检查 `src/main/java` 和 `src/test/java` 的显式类型。批量整改用 Java 语法树复查变量、Lambda 和泛型构造，编译通过仍可能存在类型推断。
- 对照差异检查包路径、生成方法和 XML、DTO/VO 归属、可写字段、鉴权和事务边界。Mapper 变更做静态契约校验，动态 SQL 按分支只渲染验证。
- 按影响范围在 `server` 执行 Maven 编译和测试。接口变更关注 [ApiContractTest](../../../server/ruoyi-admin/src/test/java/com/ruoyi/ApiContractTest.java)，异步与日志关注 `OperLogContextTest`。需要数据库时使用已授权的隔离环境验证，覆盖成功、拒绝、边界和回滚。明确区分编译、SQL 渲染、实际执行和跳过的测试。
