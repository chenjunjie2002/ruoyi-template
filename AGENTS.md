# 一. UI规范

## 管理端web/小程序管理端

- 必须使用响应式布局,严禁使用抽屉, 固定大小的弹窗,
- 表格除非列特别多否则禁止出现横向滚动条(必要时可合并单元格,也就是说可以把某几列的文字合并在一列中),禁止使用固定宽度的列
- 不要使用绝对定位
- 非表格页面,如果出现多个元素块,则必须拆分成tab,尽可能的不因多个元素块导致出现竖向滚动条
- 选项小于等于两个,必须使用单选框
- 页面输入框的顺序必须和表格数据列表头顺序一致

## 公共配置

- 禁止出现AI自行设计的文案
- 表单必填项,必须有红色的星标注
- 必须遵守 [ui-ux-pro-max skills]

# 二. 开发规范

## 后端

### 代码架构

- 必须遵循现有扁平化目录结构，严禁擅自创建新的包、子包、模块及架构层级。
- 严禁以职责分离、单一职责、可扩展性、降低耦合等理由进行未经授权的代码拆分。
- 严禁为假设性的未来需求提前设计扩展机制。
- 严禁擅自引入 DDD、CQRS、六边形架构、事件驱动架构等架构模式。
- 严禁擅自创建 Manager、Handler、Processor、Helper、Strategy、Factory、Facade、Adapter 等额外业务类。
- 优先复用现有类和方法，能够通过普通私有方法解决的问题，不得额外创建类。
- 不得仅因类文件行数过多而拆分类，必须以实际业务职责和维护成本作为判断依据。
- 优先保证代码可读性、可追踪性、可调试性及实现的直接性，不得为了追求设计模式而增加调用层级。
- 如现有结构确实无法满足业务需求，必须说明原因并取得用户授权后方可调整。
- 必须优先使用hutool的工具方法,严禁自己造工具类

### mcp

- 生成控制层,Service,ServiceImpl必须使用mybatis-mcp,禁止自行生成且mcp生成的所有方法和xml的方法不准做任何修改

### 实体类

- 所有的实体类必须使用lombok 必须加上

```
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  @Accessors(chain = true)
  @FieldNameConstants
```

MyBatis MCP 项目默认配置及模块配置的实体源码根目录为 `server/ruoyi-common/src/main/java`，实体包名为 `com.ruoyi.common.core.domain.entity`。Mapper、Service、ServiceImpl 和控制层保留各自模块。公共域对象不得反向依赖业务模块。

表实体必须继承若依的 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/BaseEntity.java ,
放入 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/entity 的根目录下,严禁多余分包(必须使用mybatis-mcp生成)

- 所有的接口返回值必须使用 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/R.java
  ,分页返回值采用 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/page/TableDataInfo.java,且携带泛型
- 所有异常必须交给 @server/ruoyi-common/src/main/java/com/ruoyi/common/exception/ServiceException.java , 由全局异常处理处理
- 所有的接口入参统一叫 `xxxDto` ,放入 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/dto的根目录下 , 回显叫
  `xxxVo` ,放入 server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/vo,其余方法的实体叫`xxxPojo`,放入
  server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/pojo,严禁多余分包 ,
  一个控制层的一个vo或者dto只准被一个controller的接口使用不能被其他接口使用
  ,vo,dto,pojo不准继承其他实体 ,
  实体之间转换逻辑必须放入 @server/ruoyi-common/src/main/java/com/ruoyi/common/core/domain/converter 中,一张表只能有一个转换器,命名为
  `表名Converter` ,转换方法为 `xxxDtoTo表名` , `xxxVoTo表名` , `xxxPojoTo表名` ,`表名ToxxxDto`,`表名ToxxxPojo`,
  `表名ToxxxVo` 如果一个dto需要转换成vo,必须通过方法转为实体,再通过方法转为vo , 不准使用bean拷贝,必须显式的使用getter和setter转换
- feign的入参回显也同理,但是不一定需要R<T> ,
  但必须有Vo和Dto显式的指定封装的类型,必要时可为每一个feign客户端统一封装xxxBaseDto<T>或xxxBaseVo<T>

### 接口

- 系统级别接口,必须放入 @server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business的根目录下,一张表对应一个控制层,禁止多余分包,命名为
  `表名Controller`(使用mybatis-mcp生成)
- 业务接口,必须放入 @server/ruoyi-admin/src/main/java/com/ruoyi/web/controller/business的根目录下,一张表对应一个控制层,禁止多余分包,命名为
  `表名Controller`(使用mybatis-mcp生成)
- 业务层接口统一,命名为 `I表名Service` , 实现为 `表名ServiceImpl` ,统一放入
  `server/ruoyi-system/src/main/java/com/ruoyi/system/service` 和
  `server/ruoyi-system/src/main/java/com/ruoyi/system/service/impl`下,禁止多余分包(使用mybatis-mcp生成)
  ,一张表只准有一个,参数校验由java注解校验,剩余校验放入 @server/ruoyi-system/src/main/java/com/ruoyi/system/service/impl/facility
  中 ,命名为一个impl只能有一个Facility,xxxImplFacility, 可以抽取的公共逻辑也可放入该Facility
- Mapper必须放入 @server/ruoyi-system/src/main/java/com/ruoyi/system/mapper的根目录下,严禁多余分包(使用mybatis-mcp生成)
  ,一张表只准有一个
- Mapper.xml必须放入 @server/ruoyi-system/src/main/resources/mapper的根目录下,严禁多余分包(使用mybatis-mcp生成)
  ,一张表只准有一个
- 单表查询、更新必须优先使用 MyBatis-Plus 的 LambdaQueryChainWrapper、LambdaUpdateChainWrapper，字段引用必须使用 SFunction
  方法引用，禁止使用字符串硬编码数据库列名。可复用的单表查询逻辑可下沉至 Mapper 层，通过 default 方法实现。多表关联查询必须在
  Mapper XML 中实现,严禁三表以上的关联查询;
- 禁止使用mp的.apply(),.sql()等方法,这种需要硬编码的,应使用Mapper.xml而不是在service层实现,同时xml的硬编码,应通过常量传参

### http调用

- 必须使用openfeign,严禁使用其他http客户端 , 一个远程客户端只能有一个feign,严禁按业务拆分feign ,feign放入
  `server/ruoyi-system/src/main/java/com/ruoyi/system/feign`

### 常量

- 普通常量必须放入 `server/ruoyi-common/src/main/java/com/ruoyi/common/constant`下,按用途建即可,严禁多余分包且过度拆分
- 枚举必须放入 `server/ruoyi-common/src/main/java/com/ruoyi/common/enums`
  下,按用途建即可,严禁多余分包且过度拆分,且必须实现 @server/ruoyi-common/src/main/java/com/ruoyi/common/interf/IEnums.java
- 禁止出现具有业务含义的魔法值，业务状态、业务类型、业务阈值等必须使用常量或枚举。普通计数、索引、数学运算及语义明确的字面量无需提取常量，严禁无意义的常量封装

### 数据库设计

- 若依系统表和新增业务表使用 VARCHAR(32) 字符型雪花 ID，由 MyBatis-Plus 填充，逻辑外键同步使用字符串。关联表保留复合主键。代码生成表、定时任务表、Quartz 表、地区国家标准代码、在线会话编号及迁入的现有业务表沿用各自的主键类型和生成方式。
- 每张表必须有创建时间,修改时间,创建人,修改人(由mybatis-plus自己填充),删除标记用Mp的@TableLogic
  ,乐观锁字段用Mp的@Version ,
- 严禁过度拆分表
- 严禁使用物理外键 ,而是逻辑外键,例如有两张表 : clazz(id,name) , user(id,clazz_id) , 这样user.clazz_id->
  clazz.id可以被识别为虚拟外键
  (如果一张表的多个字段引用了另一张表的同一字段可不遵守此逻辑外键命名规则,但是依旧不准使用物理外键)
- 严禁使用存储过程/触发器等,必须把业务写在代码中而不是写在数据库中
- 整数类型的数量、库存、次数、积分、版本号等字段必须使用合适的整数类型。 涉及金额、单价、费率、折扣、重量等需要精确小数运算的字段，必须使用
  DECIMAL 类型，Java 中必须使用 BigDecimal。 人民币最终结算金额默认保留两位小数，中间计算精度、单价精度、费率精度及舍入方式必须根据实际业务确定。

严禁使用 FLOAT、DOUBLE 存储和计算需要精确小数运算的业务数据

### 安全

- 涉及多个数据库写入操作且需要保证原子性的业务，必须使用 Spring 声明式事务，并明确事务回滚条件。
- 必须注意事务自调用失效、异常捕获导致事务无法回滚等问题。
- 涉及库存、余额、积分、金额等业务，必须保证并发安全，严禁未经并发保护直接执行先查询后更新操作。
- 涉及订单创建、支付回调、退款、消息消费等可能重复执行的业务，必须保证幂等性。
- 涉及金额计算必须使用 BigDecimal，严禁使用 float、double 进行金额计算。
- 涉及业务唯一性约束时，必须考虑数据库唯一索引，严禁仅依赖业务代码查询判断。
- 严禁在循环中执行可通过批量查询、批量更新解决的数据库操作。
- 严禁出现 N+1 查询问题。
- 严禁无条件执行 UPDATE、DELETE 操作。
- 严禁直接使用用户传入的 DTO 覆盖数据库实体的全部字段。
- 业务异常统一抛出 ServiceException，系统异常由全局异常处理器处理，严禁吞掉异常。
- 严禁未经授权执行 Git 提交、推送、合并、回滚等操作
- 乐观锁用bomidou的lock4j
- 日志统一使用lombok的log4j2
- 配置类统一放入 `server/ruoyi-framework/src/main/java/com/ruoyi/framework/config` ,如果依赖冲突或循环依赖,则可放入
  `server/ruoyi-common/src/main/java/com/ruoyi/common/config`
- 多if分支优先使用 `卫语句`

## 前端

### 公共

- 必须遵循项目现有目录结构、技术栈及组件库，严禁擅自新增架构层级。
- 严禁未经授权新增目录、拆分组件、抽取 Hooks、Composables、Store、Utils 等。
- 页面专属业务逻辑优先保留在当前页面中，禁止为了减少文件行数而拆分代码。
- 只有具备实际复用需求的逻辑才允许抽取为公共组件或公共方法。
- 必须优先复用项目现有公共组件及工具方法，严禁重复实现。
- 严禁在页面中硬编码接口地址，必须使用项目统一的 API 请求机制。
- 严禁使用模拟数据、虚假数据或硬编码业务数据代替真实接口。
- 前端校验不能代替后端校验，前端权限控制不能代替后端鉴权。
- 严禁为了实现当前需求而修改无关页面或公共组件。
  -禁止出现具有业务含义的魔法值，业务状态、业务类型、业务阈值等必须使用常量或枚举。普通计数、索引、数学运算及语义明确的字面量无需提取常量，严禁无意义的常量封装

# 三.方案设计和实施

- sql变更 , 必须写入 @doc/sql/change 中,一个ai对话框只准有一个sql文件,名字叫 `某某某业务变更.sql` ,
  在sql里标注注释,字段变更的原因和日期,禁止以 `某天xxx变更.sql`命名
- 已存在的数据库表，新增字段、修改字段、删除字段、调整索引及约束时，必须使用 ALTER TABLE 进行增量变更。
- 严禁通过 DROP TABLE 后重新 CREATE TABLE 的方式修改已有表结构。
- 仅在新增数据库表时允许使用 CREATE TABLE
- 代码设计和实施方案写入doc/design中,一个业务只准有一个md文件,名字叫 `某某某业务计划和实施.md` , 在md里标注注释实施日期,禁止以
  `某天xxx计划实施.md`命名,ai在反向像用户拿方案时,需要把当时的问题,ai给的选项,用户最终的选项都要写入计划和实施文档中

# 四. 系统检查

- 本系统是一个全新系统,禁止做任何所谓 `兼容` 旧逻辑,遇到有新需求破坏的地方,直接以新需求为准