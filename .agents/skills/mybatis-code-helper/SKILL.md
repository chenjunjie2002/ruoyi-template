---
name: mybatis-code-helper
description: 借助 MyBatisCodeHelperPro MCP 服务编写、重构、审查和调试 MyBatis / MyBatis-Plus / MyBatis-Flex 的 Mapper 接口、XML、SQL 注解、动态 SQL 和 resultMap。按任务需要读取表结构、生成代码、静态校验或渲染 SQL，并区分这些检查与实际数据库及 MyBatis 测试的验证范围。
---

# 让 MyBatis 代码能绑定、能编译、能跑

按当前改动选择相关检查，沿用项目约定。不要为了完成整套流程而引入无关代码、测试或数据库操作。

## 0. 先确认工具可用

本技能依赖 IDE 内的 `mybatis` MCP 服务（默认 `http://127.0.0.1:63341/mcp`），启动方式：
**Tools → MybatisCodeHelper → Start MyBatis MCP Server**（同一个弹窗还能一键生成 `.mcp.json`）。

工具参数以当前服务的 `tools/list` schema 为准；示例与详细说明见 `references/tools.md`。

需要通过插件读取表结构或执行 SQL 时，先调用一次 `list_data_sources`；只做 XML 转义、命名调整等局部工作时无需先连接数据库。

- `dataSources` 非空：按任务需要使用插件的元数据或执行能力。
- `dataSources` 为空：只表示插件没有发现 IDE 数据源。可以使用已接入的外部数据库 MCP、用户提供的 DDL
  或项目迁移脚本，注明来源和时效；没有表结构也可以继续不依赖它的工作，包括 `run_mybatis_sql(execute=false)`。
- 工具不存在或返回 `error`：区分服务不可用、参数错误与数据源缺失，说明受影响的检查并继续独立工作。
  **绝不允许假装某个工具调用成功。**
- `{"error":"license validation failed"}` 只会来自需要授权的工具（`generate_crud`、`run_mybatis_sql`），如实汇报，不要反复重试。

## 1. 工作流（按改动范围选择）

| 步骤 | 做什么                        | 工具                                                                                                   | 作用                                                                     |
|------|-------------------------------|--------------------------------------------------------------------------------------------------------|--------------------------------------------------------------------------|
| 1    | 需要元数据时定位来源          | `list_data_sources`、`list_tables` 或外部数据库工具                                                    | 确认目标库、表及元数据来源                                               |
| 2    | 新增或修改表/列引用时读取结构 | `get_table_columns`、外部 MCP、DDL 或迁移脚本                                                          | 必要时精确指定数据源/schema；核对列、键、索引和外键；说明尚未核实的内容  |
| 3    | 了解项目约定                  | `get_mybatis_generator_profile`、`list_mapper_statements`、`find_mapper_xml` / `find_mapper_interface` | 包结构、前后缀、既有 statement 风格、XML 与接口的对应关系                |
| 4    | 生成或手写                    | `generate_crud`（脚手架）或直接改代码（局部修改）                                                      | 产出代码                                                                 |
| 5    | 静态契约校验                  | `validate_mybatis_mapper`                                                                              | XML 语法、resultMap/属性映射、`#{}` 绑定、OGNL 表达式、接口与 XML 一致性 |
| 6    | 动态 SQL 求证                 | `run_mybatis_sql`（`execute=false`）                                                                   | 渲染各个分支、Druid 语法校验、确认最终 SQL                               |
| 7    | 需要运行期验证时测试          | 优先使用项目现有 MyBatis 测试；缺少时可用 `generate_mapper_testcase` 起草                              | 检查配置、数据源、回滚与断言后运行，结论仅限实际覆盖的场景               |

修改 Mapper 后优先做静态契约校验；修改动态 SQL 时渲染受影响的分支。涉及新表、新列或数据库类型时核对结构。局部转义、注释或格式调整不必重新读取全部表结构，也不必生成新的数据库测试。

## 2. 硬规则：元数据与命名

1. **绝不臆造列名、表名、主键和类型。** 插件元数据、外部数据库 MCP、用户提供的 DDL 和项目迁移脚本都可以作为依据；已有 Mapper
   可说明既有写法，不能单独证明当前数据库结构。缺少影响本次修改的关键信息时再问用户，并继续不依赖该信息的工作。
2. **沿用项目既有版式。** 先用 `get_mybatis_generator_profile` 读包名与源码根，再用 `find_mapper_xml` /
   `list_mapper_statements` 看一个已有 mapper，对齐风格（前后缀、是否用 resultMap、是否写 `jdbcType`、缩进）。
3. **契约一致**：`<mapper namespace="...">` 必须等于 Mapper 接口全限定名，statement 的 `id` 必须等于接口方法名（MyBatis
   不支持重载，禁止出现同 id 的两个 statement）。
4. **多参数必须加 `@Param`**，否则 MyBatis 只暴露 `arg0/arg1/param1/param2`，运行期抛 `BindingException`。单参数方法在 XML
   引用的属性名与 bean 自身属性名不同时同样需要 `@Param`。
5. **`parameterType` 可省**；一旦写了就必须与真实参数形态一致（`map`、`list` 或全限定类名）。多参数方法禁止声明成标量类型。

## 3. 硬规则：XML 写法

1. **比较符必须转义。** SQL 里的 `<` 是非法 XML，必须写成 `&lt;`，或用 `<![CDATA[ ... ]]>` 只包住运算符。**不要**把整段
   statement 包进 CDATA，那样嵌套的 `<if>`/`<foreach>` 会变成纯文本，动态 SQL 静默失效。
2. **`<where>` 自带 WHERE 并会剥掉开头的 `AND`/`OR`。** 不要再写 `WHERE 1=1`，也不要在标签外留孤立的 `AND`。
3. **`<set>` 会剥掉末尾逗号，但没有赋值时不会生成有效的 SET。** 先确定没有待更新字段时应拒绝调用、跳过更新还是更新业务要求的固定字段；不要仅为凑出合法
   SQL 而新增时间字段或无条件赋值。
4. **每条 UPDATE / DELETE 必须有 WHERE。** 批量操作靠 `<foreach>` 提供条件，单行操作靠主键；条件可选时也要保留至少一个必选谓词。
5. **`<foreach>` 要明确 null / 空集合的业务语义。** 按指定 ID 查询时，空集合通常应返回空结果；按 ID 更新/删除时应拒绝调用或保证不命中。可使用
   `<choose>` 在空集合分支生成 `AND 1 = 0`。只有业务明确允许忽略该筛选时，才用 `<if>` 移除整个条件。
6. **`collection` 必须与参数名一致。** 接口写了 `@Param("ids") List<Long> ids`，XML 就写 `collection="ids"`；不加注解时
   MyBatis 只认 `list`、`collection`、`array`。
7. **值用 `#{}`，`${}` 只用于白名单里的标识符。** `#{}` 走 JDBC 预编译（带类型、防注入）；`${}` 是字符串拼接，只能放固定
   `<choose>` 或枚举校验过的列名/表名/排序片段，绝不能拼接用户输入。
8. **`LIKE` 用 `CONCAT`**（或 bind 变量），不要写 `'%#{}%'`：`AND name LIKE CONCAT('%', #{name}, '%')`。
9. **可空参数要写 `jdbcType`**，Oracle 上缺了会报 `Invalid column type: 1111`，其他库也建议写全：`#{name,jdbcType=VARCHAR}`
   。若 profile 开了 `noJdbcType` 则跟随项目约定。
10. **自增主键回填**：`useGeneratedKeys="true" keyProperty="id"`，列名与属性名不同时补 `keyColumn`；序列主键（Oracle /
    PostgreSQL 10 之前）用 `<selectKey order="BEFORE">`。
11. **statement 末尾不要加分号**，部分驱动与代理会报错。
12. **生产 mapper 里不要 `SELECT *`**：加列改列就静默错位，也用不上覆盖索引。按 `get_table_columns` 的返回列出所需列，或复用已有的
    `<sql>` 片段。
13. **`resultType` 与 `resultMap` 的边界**：只有当所有查询列都能映射到属性（同名或开了 `mapUnderscoreToCamelCase`）时才用
    `resultType`；关联、集合、discriminator、自定义 `typeHandler` 一律用 `resultMap`，且 SELECT 里的列别名要与 resultMap 的
    `column` 对齐。
14. **抽 `<sql>` + `<include>`** 复用列清单与公共条件；需要表别名时用 `<property name="alias" value="t"/>` 传参，在片段里用
    `${alias}`。
15. **保留字要按方言加引号**（MySQL 用反引号、PostgreSQL/Oracle 用双引号）；列名是保留字就在所有出现处统一加引号。

## 4. 硬规则：OGNL test 表达式

1. **数字类型绝不能和空字符串比较。** `test="status != ''"` 会让 `0` 表现得像"空值"，条件被静默丢弃。数字写
   `test="status != null"`；字符串才写 `test="name != null and name != ''"`。
2. **`'A'` 是 char 不是 String。** 对 String 属性写 `test="type == 'A'"` 永远为 false。正确写法：属性用单引号、字面量用双引号
   `test='type == "A"'`，或 `test='"A".equals(type)'`。
3. **`=` 是赋值，`==` 才是比较。** `test="id = 1"` 会变成赋值（插件的 OGNL 检查会报这个错）。
4. **空值链路要判空**：`test="user != null and user.id != null"`，不要在可能为 null 的对象上直接取属性。
5. **布尔值**：`test="enabled"`、`test="!enabled"` 可用；属性是可能为 null 的 `Boolean` 时显式比较 `enabled == true`。
6. **`test` 里禁止出现 `${}`**：它在 OGNL 解析前就被替换，表达式会直接崩掉。
7. **多数据库共用 mapper**：用 `_databaseId` 分支（`<if test="_databaseId == 'oracle'">`），不要复制一份 mapper。

## 5. MyBatis-Plus 专项

1. `BaseMapper<T>` 已提供单表 CRUD，不要再生成重复的 `insert/selectById/updateById/deleteById`（除非用户明确要接管 XML）。
2. 实体注解必须与真实表一致：`@TableName("t_user")`、`@TableId(value = "id", type = IdType.AUTO)`；只有在全局命名策略转换后仍不一致时才写
   `@TableField("user_name")`。
3. **区分 MP 注入的 CRUD 与自定义 SQL。** MP 注入的方法会按配置处理 `@TableLogic`；自定义 XML / 注解 SQL（包括
   `${ew.customSqlSegment}`）不能假定自动补齐逻辑删除条件，应按项目的未删除值和查询意图显式处理。
4. `selectPage` 依赖分页插件（`MybatisPlusInterceptor` + `PaginationInnerInterceptor`），没装会退化成全表查询。
5. 自定义 XML 配合 Wrapper：接口声明 `@Param(Constants.WRAPPER) Wrapper<T> ew`，XML 里可用 `${ew.customSqlSegment}`
   ；不要在其外再重复包 `<where>`。其他经过白名单校验的标识符替换仍可按项目约定使用，禁止拼接未经校验的外部输入。
6. `@TableField(fill = FieldFill.INSERT_UPDATE)` 需要 `MetaObjectHandler`；项目里没有就显式赋值时间字段。

## 6. 验证范围（按风险选择）

前两层提供快速反馈；数据库执行与实际 MyBatis 测试各有范围，不能互相替代，也不能据一次通过宣称全部运行期行为正确。

| 层级 | 跑什么                                           | 实际证明了什么                                                                                      | 看不到什么                                                                                   |
|------|--------------------------------------------------|-----------------------------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------|
| 1    | `validate_mybatis_mapper`                        | XML 语法、resultMap/属性解析、`#{}` 名字与方法签名、OGNL 语法、接口与 statement 配对、静态 SQL 解析 | 运行期分支取值、真实 JDBC 绑定                                                               |
| 2    | `run_mybatis_sql` `execute=false`                | 插件按参数或覆盖条件渲染的 SQL、Druid 语法结果                                                      | 真实 MyBatis 分支语义、JDBC 绑定、TypeHandler、resultMap 映射；`fallback` 求值只是启发式结果 |
| 3    | `run_mybatis_sql` `execute=true` + `dryRun=true` | 目标数据库能接受这段 SQL、真实方言、行数/影响行数                                                   | 同上；而且它是**普通 JDBC Statement**，参数值已经被内联进 SQL                                |
| 4    | 运行项目现有或补充后的 MyBatis 测试              | 实际加载的配置、插件、TypeHandler 和输入场景，以及断言检查的结果                                    | 未加载的生产配置、未覆盖分支及未断言的行为；生成骨架本身不提供业务证明                       |

判定规则：

- 静态校验与分支渲染用于验证相关改动，不要求每次局部编辑都执行完整流程。
- 动态 SQL、resultMap/关联、TypeHandler、拦截器、主键回填或 JDBC
  类型的改动，应优先运行覆盖它们的项目现有测试；缺少覆盖时补充有代表性的参数和断言。运行条件不足时，交付可完成的修改并明确未验证项。
- **生成 testcase 不等于验证。** 默认方法只用 `0` / `null` 等值调用 Mapper，没有业务断言。默认独立配置也不保证复现项目真实的
  Spring、租户、TypeHandler 或事务配置；优先复用项目测试配置，并补齐所需组件。
- **运行前检查副作用。** 生成的 setup 默认 `openSession(true)`
  ，会自动提交。对写入测试先核实目标为开发/测试库、参数和数据夹具，并配置适合该测试的回滚、隔离或清理；需要回滚时必须保留并关闭对应
  SqlSession，不能只把 `true` 改成 `false` 就认为事务已正确处理。`run_mybatis_sql` 的 `dryRun` 不适用于这些测试。

各层具体怎么跑：

1. 对改动过的每个 mapper 调用 `validate_mybatis_mapper`（传 `xmlPath` 或 `mapper`），并且按 `recommendation` 判断结论，而不是看到
   `valid=true` 就放心：
    - `ERRORS_FOUND`：阻塞项，`statements[].errors[]` / `globalErrors[]` 里是纯字符串，修完重跑。
    - `CONTAINS_DYNAMIC_TAGS`：静态检查未验证实际分支；本次修改影响动态 SQL 时按第 2 步渲染。
    - `PASSED_WITH_WARNINGS`：逐条读 warning，通常都是真问题（属性拼错、jdbcType 与真实列类型不符）。
    - `ALL_CHECKS_PASSED`：只有在 `summary.checksSkipped` 为空时才算真正全量通过。
      文件级 `recommendation`（`ALL_STATIC_PASSED`、`STATIC_CHECKS_PASSED_WITH_DYNAMIC_SQL`、`PASSED_WITH_WARNINGS`、
      `ERRORS_FOUND`）是整体结论。这里**故意没有置信度分数**：请引用 `summary.checksExecuted` / `checksSkipped`
      ，并明确说明哪些检查没跑（通常是没连数据源时的 schema 检查）。
2. 修改动态 SQL 时，用 `run_mybatis_sql(execute=false)` 渲染受影响的真实参数集，包括相关的 null、空集合及条件组合；检查
   `syntax.valid` 与 `renderedSql`。`ifTests` / 全 true / 全 false 仅用于结构探查，不能代替真实参数覆盖。
   `ifTests[].source=fallback` 是启发式求值，不能作为 MyBatis 实际分支的证明。`parameters[].provided=false`
   可能来自未启用分支中的参数：结合最终 SQL 判断实际参与渲染的值是否由你提供，不能机械地当作漏测。
3. `dbType` 要传对（`mysql`、`oracle`、`postgresql`、`sqlserver`、`h2`、`db2`）。**不传时按 MySQL 解析**，所以 PostgreSQL 的 `::`
   转换或 Oracle 的 `(+)` 外连接会被误判。
4. 需要数据库预检时，可使用用户指定的开发/测试库。插件内执行用 `execute=true, dryRun=true`，多个 IDE 数据源时指定
   `dataSource`；检查 `execution.executed` 和错误信息，不能仅凭顶层 `status=success` 宣称执行成功。也可把 `renderedSql`
   交给外部数据库 MCP 或客户端，使用其实际的事务和行数限制，插件的 `dryRun` 不会传递过去。没有用户真实写入的要求时，不要提交写入；DDL、非事务表等不能假定可回滚。
5. `generate_mapper_testcase` 用于起草缺少的测试，参数与返回字段见 `references/tools.md`
   。遇到索引中错误时等待索引结束再重试。运行前审阅生成文件、连接、参数、事务、实际加载的组件与断言，然后从
   `runWorkingDirectory` 执行 `runCommand`，或使用项目的 IDE 测试配置。确认目标测试确实被发现并执行；零测试、仅编译成功或无断言的调用成功，都不等于业务验证通过。

## 7. 汇报要求

结束时简要说明：

- 新建/修改了哪些文件（路径）；
- 调用了哪些工具、拿到了哪些关键事实（用了哪些列、校验结果）；
- 还有哪些没验证（例如："`ids = null` 的分支未覆盖"、"未连接数据源，schema 相关检查被跳过"）；
- 你不得不做的任何假设。

只跑了静态校验的 SQL，绝不能描述成"已测试通过"。

## 8. 参考文件

- `references/tools.md`：每个 MCP 工具的精确参数、返回结构与使用要点。
- `references/pitfalls.md`：上述问题的"错误 / 正确"代码对照，交付前当检查清单用。
