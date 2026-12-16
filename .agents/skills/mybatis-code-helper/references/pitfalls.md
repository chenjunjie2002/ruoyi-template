# MyBatis 陷阱检查清单

按本次 Mapper 改动选择相关检查；不要求无关的局部修改执行完整数据库验证流程。

## 1. XML 直接解析失败

| 错误                            | 正确                                               | 现象                                                                 |
|---------------------------------|----------------------------------------------------|----------------------------------------------------------------------|
| `AND create_time < #{end}`      | `AND create_time &lt; #{end}` 或 `<![CDATA[ < ]]>` | `The content of elements must consist of well-formed character data` |
| 整段 statement 包在 CDATA 里    | 只把运算符包进 CDATA                               | `<if>`/`<foreach>` 变成纯文本，动态 SQL 静默失效                     |
| `WHERE 1=1` 与 `<where>` 同时用 | 只用 `<where>`                                     | 条件重复或被误剥，渲染结果不可预期                                   |
| statement 里带结尾 `;`          | 去掉分号                                           | 驱动/代理报错，尤其是禁用了多语句时                                  |

另外：属性值里含 `"` 时，属性要用单引号包（`test='type == "A"'`）。

## 2. OGNL test 表达式

```xml
<!-- 错误：0 被当成"空"，status=0 的条件被静默丢弃 -->
<if test="status != ''">AND status = #{status}</if>

        <!-- 正确 -->
<if test="status != null">AND status = #{status}</if>

        <!-- 错误：'A' 是 char，与 String 比较恒为 false -->
<if test="type == 'A'">AND type = #{type}</if>

        <!-- 正确 -->
<if test='type == "A"'>AND type = #{type}</if>
        <!-- 或 -->
<if test='"A".equals(type)'>AND type = #{type}</if>

        <!-- 错误：赋值，恒为真 -->
<if test="id = 1">...</if>

        <!-- 正确 -->
<if test="id == 1">...</if>

        <!-- 正确：字符串要两个判断 -->
<if test="name != null and name != ''">AND name = #{name}</if>
```

其他陷阱：

- `test` 里出现 `${}` 会在解析前被替换，表达式必然报错。
- 不判空直接取嵌套属性（`user.id`）会在 `user` 为 null 时抛异常。
- `Boolean` 属性：某些 OGNL 版本下 `test="flag"` 在值为 null 时抛错，写 `test="flag != null and flag"`。

## 3. 参数绑定失败

```
org.apache.ibatis.binding.BindingException: Parameter 'name' not found.
Available parameters are [arg0, arg1, param1, param2]
```

原因：多参数没加 `@Param`。**改接口，不是改 XML**：

```java
// 错误
List<User> selectByCondition(String name, Integer status);

// 正确
List<User> selectByCondition(@Param("name") String name, @Param("status") Integer status);
```

相关：

- 单个 `List`/数组参数：`collection` 只能用 `list`/`collection`/`array`；加上 `@Param("ids")` 后写 `collection="ids"`（推荐）。
- `parameterType` 与方法实际参数形态不一致（比如 bean 参数写成 `java.lang.String`）会让 MyBatis 构造错误的参数对象。
- `#{}` 里写的是**属性名**不是列名：`#{userName}`，不是 `#{user_name}`（参数是 `Map` 时才按 key 取值）。

## 4. `<foreach>` 与集合

```xml
<!-- 错误：空集合可能留下不完整的 IN 条件 -->
        AND id IN
<foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>

        <!-- 按指定 ID 操作：null / 空集合不命中任何行 -->
<choose>
<when test="ids != null and ids.size() > 0">
    AND id IN
    <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
</when>
<otherwise>AND 1 = 0</otherwise>
</choose>
```

- 上例放在 `<where>` 或已有条件后；也可在调用前拒绝空 ID 集合。只有业务明确允许忽略筛选时才用 `<if>` 删除整个条件，否则可能扩大查询或写入范围。
- 按目标数据库版本检查 `IN` 列表长度限制，需要时分批或使用临时表。
- 批量插入几千行会撞 `max_allowed_packet` / 语句长度限制，在 service 层分批。
- `<foreach>` 的 `separator` 是"元素之间"的分隔符，标签体内不要再加逗号。

## 5. 插入、主键与空值

```xml
<!-- 正确：自增主键回填实体 -->
<insert id="insert" useGeneratedKeys="true" keyProperty="id" keyColumn="id">
    INSERT INTO t_user (user_name, status) VALUES (#{userName}, #{status})
</insert>

        <!-- 正确：Oracle 序列 -->
<insert id="insert">
<selectKey keyProperty="id" order="BEFORE" resultType="java.lang.Long">
    SELECT seq_user.NEXTVAL FROM dual
</selectKey>
INSERT INTO t_user (id, user_name) VALUES (#{id}, #{userName})
</insert>
```

- Oracle 上可空参数必须写 `jdbcType`：`#{name,jdbcType=VARCHAR}`。
- 选择性插入/更新（`<trim suffixOverrides=",">`）不能渲染出空列清单，至少保留一个必填列。
- 想"把字段更新为 null"，`<if test="field != null">` 表达不了——需要单独一条语句并显式写 `#{field,jdbcType=VARCHAR}`。

## 6. 一更新就改全表

```xml
<!-- 错误：没有 WHERE，且所有 <if> 都不命中时 SET 为空 -->
<update id="update">
    UPDATE t_user
    <set>
        <if test="name != null">name = #{name},</if>
    </set>
</update>

        <!-- 正确 -->
<update id="update">
UPDATE t_user
<set>
    <if test="name != null">name = #{name},</if>
    update_time = #{updateTime}
</set>
WHERE id = #{id}
</update>
```

保持更新/删除的操作范围明确。上例假定业务确实要求写入 `update_time`；若所有更新字段都是可选的，应在没有待更新字段时拒绝调用或跳过更新，不要为了凑出
SET 而新增字段或无条件赋值。

## 7. `${}` 误用

```xml
<!-- 错误：SQL 注入 + 无类型转换 -->
        AND name LIKE '%${keyword}%'
        ORDER BY ${sortColumn}

        <!-- 正确 -->
        AND name LIKE CONCAT('%', #{keyword}, '%')
        ORDER BY
<choose>
    <when test='"createTime".equals(sortField)'>create_time</when>
    <when test='"amount".equals(sortField)'>amount</when>
    <otherwise>id</otherwise>
</choose>
        ${order}  <!-- order 已校验，只允许 "ASC"/"DESC" -->
```

`${}` 只能用于来自固定白名单的标识符，用户输入一律走 `#{}`。

## 8. resultMap / resultType

- 列名与属性名对不上（又没开 `mapUnderscoreToCamelCase`）时，`resultType` 会静默返回 null。
- 别名冲突：`SELECT a.id, b.id` 其中一个映射不上，必须显式起别名（`a.id AS user_id`）。
- `<resultMap>` 要用 `resultMap="..."` 引用（跨文件需带 namespace）；同一条语句上 `resultType` 与 `resultMap` 互斥。
- 嵌套 `<association>` / `<collection>` 必须给 `javaType`/`ofType`，缺 `ofType` 启动期就报错。
- 一个 `resultMap` 里同一个 `column` 出现两次会被插件的检查判为错误。

## 9. 分页与方言

| 方言             | 写法                                                              |
|------------------|-------------------------------------------------------------------|
| MySQL            | `LIMIT #{offset}, #{size}`                                        |
| PostgreSQL       | `LIMIT #{size} OFFSET #{offset}`                                  |
| Oracle 12c+      | `OFFSET #{offset} ROWS FETCH NEXT #{size} ROWS ONLY`              |
| Oracle 11g       | `ROWNUM` 子查询                                                   |
| SQL Server 2012+ | `ORDER BY ... OFFSET #{offset} ROWS FETCH NEXT #{size} ROWS ONLY` |

- `OFFSET/FETCH` 必须有 `ORDER BY`，否则翻页结果不确定。
- MyBatis-Plus 的 `selectPage` 需要 `PaginationInnerInterceptor`；PageHelper 需要紧邻查询调用 `PageHelper.startPage`。
- 用 `run_mybatis_sql` 校验语句时，`dbType` **默认按 MySQL 解析**。PostgreSQL 的 `::` 转换、Oracle 的 `(+)`、SQL Server 的
  `TOP` 会被错误的方言判掉，非 MySQL 项目务必显式传 `dbType`。

## 10. MyBatis-Plus 专项

- MP 注入的 CRUD 会处理 `@TableLogic`；自定义 XML / 注解 SQL 不保证自动添加逻辑删除条件，包括使用 `${ew.customSqlSegment}`
  的 SQL。按项目配置的未删除值和查询意图显式处理，不能一律删掉 `deleted = 0`。
- `@TableField(fill = ...)` 没有 `MetaObjectHandler` 时字段会是 null。
- 使用 `${ew.customSqlSegment}` 时给 Wrapper 参数标 `@Param(Constants.WRAPPER)`，不要重复包 `<where>`
  ；其他白名单标识符替换仍可按项目约定使用。
- `IdType.AUTO` 与 `IdType.ASSIGN_ID` 用反了（雪花 id 配自增列或反之）会导致插入失败。
- 自定义 XML 可以接管 `BaseMapper` 的同名方法；不要假定 MP 会覆盖它。核查实际加载的 statement，并自行保证自定义 SQL
  所需的逻辑删除、租户等行为。

## 11. 校验工具会给出的几种结论

`validate_mybatis_mapper` 的 `recommendation` 是带枚举前缀的，按它处理而不是靠猜：

| 结论                                                              | 含义                                                        | 处理                                                      |
|-------------------------------------------------------------------|-------------------------------------------------------------|-----------------------------------------------------------|
| `ERRORS_FOUND`                                                    | `statements[].errors[]` / `globalErrors[]` 里至少一条 error | 修完重跑                                                  |
| `PASSED_WITH_WARNINGS`                                            | 没有 error，但 warning 通常都是真问题                       | 逐条看（属性拼错、jdbcType 不符、statement 没有对应方法） |
| `ALL_CHECKS_PASSED` / `ALL_STATIC_PASSED`                         | 静态 SQL、无 error、无实义 warning                          | 仍要看 `summary.checksSkipped`                            |
| `CONTAINS_DYNAMIC_TAGS` / `STATIC_CHECKS_PASSED_WITH_DYNAMIC_SQL` | 存在动态标签                                                | 用 `run_mybatis_sql` 把每个分支渲染一遍                   |

容易忽略的几条：

- `Select statement 'x' must specify either 'resultType' or 'resultMap'`：`select` 两者都不能省。
- `Unable to resolve table 'x' in any configured data source`：只在连了数据源时出现，通常是表名写错或表在别的 schema。
- `${...}` 会被列进 `dynamicTags` 并标注 `String substitution / SQL injection risk`：不是硬错误，但必须能解释为什么要用它。
- statement 的 `id` 在接口里找不到方法只是 warning；反过来（接口方法没有 statement）由方法/statement 配对检查覆盖。

## 12. 交付前自检

- [ ] 对本次 Mapper 改动做了相关的静态契约检查，已处理错误并如实报告 `checksSkipped`。
- [ ] 动态 SQL 的受影响分支用真实参数渲染过，`dbType` 正确；强制条件与 `fallback` 求值未被当作真实 MyBatis 分支证明。
- [ ] 需要运行期验证时优先使用项目现有测试，检查了实际配置、输入和业务断言；未运行或未覆盖的内容已说明。
- [ ] 运行写入测试前核实了开发/测试库、操作范围和事务/清理方式；已注意生成的 setup 默认自动提交。
- [ ] 相关集合与单值的 null / 空值语义明确，空 ID 集合不会意外移除操作范围限制。
- [ ] 新增接口方法与 statement id 一一对应（反向也成立）。
- [ ] 除白名单标识符外没有 `${}`。
- [ ] 渲染出的 SQL 里，UPDATE/DELETE 都有 WHERE，SET 不为空。
