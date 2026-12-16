# MyBatisCodeHelperPro MCP 工具参考

所有工具返回 JSON 字符串（多数经过美化缩进）。可选参数可以省略。

`projectPath` 只在**同时打开多个项目**时才需要：单项目会自动定位，多项目时服务不会替你猜。

第三列说明工具需要哪类数据库配置。表结构工具与插件内 SQL 执行使用 IDE Database 数据源；测试生成器使用项目测试连接配置或可复用的测试配置
XML。`list_data_sources` 用来发现 IDE 连接，没配连接也会成功返回空数组。

| 工具                            | 会改文件            | 需要已连接的数据库                                               | 需要授权 |
|---------------------------------|---------------------|------------------------------------------------------------------|----------|
| `list_data_sources`             | 否                  | 否（没连接时返回 `dataSources: []`）                             | 否       |
| `list_tables`                   | 否                  | 是（否则返回 `error`）                                           | 否       |
| `get_table_columns`             | 否                  | 是（否则 `columns` 为空 + `note`）                               | 否       |
| `find_mapper_xml`               | 否                  | 否                                                               | 否       |
| `find_mapper_interface`         | 否                  | 否                                                               | 否       |
| `list_mapper_statements`        | 否                  | 否                                                               | 否       |
| `get_mybatis_generator_profile` | 否                  | 否                                                               | 否       |
| `set_mybatis_generator_profile` | 改插件配置          | 否                                                               | 否       |
| `generate_crud`                 | 是（`dryRun` 时否） | 是                                                               | 是       |
| `generate_mapper_testcase`      | 是                  | 需要测试连接配置或可复用的测试配置 XML；不要求 IDE Database 连接 | 否       |
| `validate_mybatis_mapper`       | 否                  | 否（有连接才多做 schema 检查）                                   | 否       |
| `run_mybatis_sql`               | 否                  | 否（仅 `execute=true` 需要）                                     | 是       |

需要授权的工具在未激活时返回 `{"error":"license validation failed"}`。这不是代码问题：告诉用户插件需要激活，并改用未受限的工具。

## list_data_sources

```json
{}
```

返回：

```json
{
  "dataSources": [
    {
      "name": "dev-mysql",
      "dbType": "MySQL",
      "url": "jdbc:mysql://...",
      "driverClass": "com.mysql.cj.jdbc.Driver",
      "username": "root"
    }
  ]
}
```

**`dataSources` 为空只表示插件未发现 IDE 数据源**。插件依赖该元数据的调用会失败或跳过相应检查；外部数据库 MCP、用户提供的
DDL 和项目迁移脚本仍可作为依据，注明来源。SQL 渲染和其他不依赖数据库的工具仍可使用。

## list_tables

```json
{
  "dataSource": "dev-mysql",
  "schema": "public",
  "search": "user",
  "limit": 100
}
```

所有筛选参数都可省略。`dataSource`、`schema` 为忽略大小写的精确匹配，`search` 为忽略大小写的表名子串。`limit` 默认 100、最大
500。返回 `hasMore=true` 时，下一次调用保持相同筛选条件并原样传回 `nextCursor`。

返回全局 `totalCount` / `returnedCount` / `hasMore`，并保留 `dataSources[]` 分组。每个数据源的 `tableCount` 是本页数量，
`matchedTableCount` 是分页前匹配总数。某个取不到的数据源会单独带 `error` 字段；完全没配置时返回
`{"error":"no data sources configured in the Database tool window"}`。

## get_table_columns

从 IDE 数据源读取列及关系元数据；也可使用外部数据库 MCP 或可信 DDL 等来源。多库同名表时用可选的 `dataSource`、`schema`
精确定位。选择条件不足时会返回 `code: "AMBIGUOUS_TABLE"` 和候选 `matches`，不会静默取第一个表。

```json
{
  "table": "t_user",
  "dataSource": "dev-mysql",
  "schema": "public"
}
```

返回：

```json
{
  "table": "t_user",
  "columns": [
    {
      "name": "id",
      "dbType": "BIGINT",
      "javaType": "java.lang.Long",
      "nullable": false,
      "primaryKey": true,
      "autoIncrement": true,
      "comment": "主键"
    },
    {
      "name": "user_name",
      "dbType": "VARCHAR",
      "javaType": "java.lang.String",
      "nullable": true,
      "primaryKey": false,
      "autoIncrement": false
    }
  ],
  "primaryKey": {
    "name": "pk_user",
    "columns": [
      "id"
    ]
  },
  "indexes": [
    {
      "name": "idx_user_name",
      "unique": false,
      "functionBased": false,
      "columns": [
        "user_name"
      ]
    }
  ],
  "uniqueConstraints": [
    {
      "name": "uk_user_email",
      "columns": [
        "email"
      ]
    }
  ],
  "foreignKeys": [
    {
      "name": "fk_user_org",
      "columns": [
        "org_id"
      ],
      "referencedTable": "org",
      "referencedColumns": [
        "id"
      ]
    }
  ]
}
```

`defaultValue`、`comment` 为空时字段不存在。表找不到时仍有 `table` + 空的 `columns`，并附带 `note` ——
那是"表未知"，不是"表没有列"。

## find_mapper_xml

```json
{
  "mapper": "com.example.mapper.UserMapper"
}
```

支持全限定名或 `.java` 路径，返回对应的 XML 路径与 namespace。改代码前先定位，确保改的是项目真正加载的文件。

## find_mapper_interface

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml"
}
```

返回 namespace 与 Java Mapper 接口（全限定名 + 文件路径）。

## list_mapper_statements

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml"
}
```

返回：

```json
{
  "statements": [
    {
      "id": "selectByCondition",
      "type": "select",
      "file": ".../UserMapper.xml",
      "line": 21
    }
  ],
  "methods": [
    "selectByCondition",
    "insertSelective"
  ]
}
```

`methods` 是接口方法名，和 `statements[].id` 一比就知道哪边缺了对应项。

## get_mybatis_generator_profile

```json
{}
```

返回生成配置：`javaModelPackage` / `javaModelPath`、`javaMapperPackage` / `javaMapperPath`、`xmlMapperPackage` /
`xmlMapperPath`、`javaControllerPackage` / `controllerFolderPath`、`mapperSuffix`、`mapperPrefix`、`modelPrefix`、`xmlPrefix`
、按模块的路径映射以及各开关。生成或手写代码前先读它。

## set_mybatis_generator_profile

只改传入的字段，其余保持用户原值。改包名会影响后续所有生成的落点，先和用户确认。

```json
{
  "mapperPackage": "com.example.mapper",
  "xmlPackage": "mapper",
  "useMybatisPlus": "true"
}
```

接受与 `get_mybatis_generator_profile` 对应的一组字段（`modelPackage`、`modelSrcRoot`、`mapperPackage`、`mapperSrcRoot`、
`xmlPackage`、`xmlSrcRoot`、`servicePackage`、`serviceSrcRoot`、`serviceInterfacePackage`、`serviceInterfaceSrcRoot`、
`controllerPackage`、`controllerSrcRoot`、`mapperPrefix`、`mapperSuffix`、`modelPrefix`、`xmlPrefix`、`xmlSuffix`）以及布尔开关（
`generateService`、`generateServiceInterface`、`generateController`、`useLombok`、`mapperAnnotation`、`useMybatisPlus`、
`mybatisFlex`、`useSwagger`、`noJdbcType`、`generateComment`、`database`），布尔值可传 true/false 或 `"true"`/`"false"`。

## generate_crud

为一张表生成实体 + Mapper 接口 + Mapper XML（可选 service/controller）。

最小调用：

```json
{
  "table": "t_user",
  "dryRun": true
}
```

推荐调用（从已有 mapper 推导版式）：

```json
{
  "table": "t_user",
  "referenceMapperXml": "/abs/path/src/main/resources/mapper/OrderMapper.xml",
  "modelName": "User",
  "dryRun": true
}
```

行为：

- `dryRun` 可传真正的布尔值，也可传字符串 `"true"`/`"false"`。为 true 时不写入项目，文件落在临时目录并在 `tempDirectory`
  返回，方便先审阅。
- 需要已连接的数据源 + 有效授权。
- 返回 `status`、`table`、`modelName`、`dryRun`、`tempDirectory`（dry run 时）、`generatedFiles[]`、`warnings[]`，以及解析出的
  `modelPackage` / `mapperPackage` / `xmlPackage`。
- 路径覆盖参数：`modelPackage`、`modelSrcRoot`、`mapperPackage`、`mapperSrcRoot`、`xmlPackage`、`xmlSrcRoot`、`servicePackage`、
  `serviceSrcRoot`、`serviceInterfacePackage`、`serviceInterfaceSrcRoot`。优先级：显式参数 → `referenceMapperXml` 的版式 →
  项目 profile。
- 方法开关（默认取 profile）：`insertMethod`、`insertSelective`、`selectByPrimaryKey`、`updateByPrimaryKey`、
  `updateByPrimaryKeySelective`、`deleteByPrimaryKey`、`batchInsert`、`updateBatch`、`updateBatchSelective`。
- 风格开关：`useLombok`、`lombokGetterSetter`、`lombokBuilder`，以及 service/controller 开关。
- 生成的代码是草稿：新 XML 要过 `validate_mybatis_mapper`，含动态标签的还要过 `run_mybatis_sql`。

## generate_mapper_testcase

为 mapper 方法创建或补充 JUnit 测试：测试类、`setUpMybatisDatabase`、可选测试配置 XML、测试方法。

```json
{
  "mapper": "com.example.mapper.UserMapper",
  "methodName": "selectByCondition",
  "testFramework": "JUNIT5"
}
```

可选 `dataSource`（测试数据源选择器）、`testPackage`。省略 `methodName` 时只生成骨架；传入 Mapper 方法 `selectByCondition`
时生成的测试方法名为 `testSelectByCondition`。首次生成需要项目测试连接配置，或可复用的测试配置 XML；只有 MyBatis-Flex
时仍需要连接配置。返回 `testClassName`、`testClassPath`、`configurationPath`、`generatedFiles[]`、`warnings[]`，以及
**供审阅后运行的命令**：

```json
{
  "buildTool": "gradle",
  "runCommand": "./gradlew :service:test --tests \"com.example.mapper.UserMapperTest.testSelectByCondition\"",
  "runWorkingDirectory": "/path/to/project",
  "runNote": "task targets the module that owns the test (service)",
  "runHint": "Review generated tests before running ..."
}
```

命令按项目实际情况生成：有 `gradlew`/`gradlew.bat` 就用 wrapper 并带上所属模块的 `:module:test`；有 `pom.xml` 就用 `mvnw`/
`mvn` 并在模块目录下执行（`-Dtest=Class#method`）。识别不出构建方式时这几个字段不返回，此时用 IDE 里直接跑测试类。

若 IDE 还在建索引，会返回 `project is indexing; retry generate_mapper_testcase after indexing finishes`
——等索引完成后重试，不要当成失败上报。

**它只生成、不会自动运行，生成结果是测试骨架。** 默认方法以 `0` / `null` 等参数调用 Mapper，没有业务断言；独立的配置与 setup
不会保证加载项目实际的 Spring、租户插件、TypeHandler 等组件。优先复用项目现有测试，必要时补齐配置、有效夹具和结果/影响行数/主键回填等相关断言。没有异常只说明这次调用未抛错。

**默认 setup 使用 `openSession(true)`，写入会自动提交。** 执行返回的命令前，检查实际连接与生成内容；数据源省略或选择器未匹配时，生成器可能选用排序后的第一个配置，已有测试
setup 也可能保留原连接。写入测试必须在适合的开发/测试库上安排回滚、隔离或清理，保留并关闭测试使用的 SqlSession。插件 SQL 工具的
`dryRun` 不作用于这些测试。运行后确认目标测试数量、输入、断言和实际结果，不能把零测试或无断言执行当成业务验证通过。

## validate_mybatis_mapper

基于 IntelliJ 检查体系的静态契约校验。

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml"
}
```

```json
{
  "mapper": "com.example.mapper.UserMapper",
  "statementId": "selectByCondition"
}
```

返回结构：

```json
{
  "valid": true,
  "xmlPath": ".../UserMapper.xml",
  "namespace": "com.example.mapper.UserMapper",
  "mapperInterface": "com.example.mapper.UserMapper",
  "statements": [
    {
      "id": "selectByCondition",
      "type": "select",
      "line": 21,
      "errors": [],
      "warnings": [
        "..."
      ],
      "hasDynamicSql": true,
      "dynamicTags": [
        "<if>",
        "${order} (String substitution / SQL injection risk)"
      ],
      "valid": true,
      "recommendation": "CONTAINS_DYNAMIC_TAGS: ..."
    }
  ],
  "resultMaps": [
    {
      "id": "BaseResultMap",
      "type": "resultMap",
      "errors": [],
      "warnings": [],
      "valid": true
    }
  ],
  "globalErrors": [],
  "globalWarnings": [],
  "summary": {
    "totalStatements": 3,
    "staticStatements": 1,
    "dynamicStatements": 2,
    "totalErrors": 0,
    "totalWarnings": 1,
    "checksExecuted": [
      "xmlSyntax",
      "resultMapPropertyContract (DOM)",
      "parameterBinding (#{...} vs @Param/POJO properties)",
      "..."
    ],
    "checksSkipped": [
      "tableColumnResolution + jdbcTypeVsDbType: no database data source introspected in the IDE; ..."
    ]
  },
  "recommendation": "STATIC_CHECKS_PASSED_WITH_DYNAMIC_SQL: ..."
}
```

怎么读：

- `valid` 只有在没有 error 时才为 true；`errors` / `warnings` 都是纯字符串数组。
- `recommendation` 是带枚举前缀的结论。单条 statement：`ERRORS_FOUND`、`PASSED_WITH_WARNINGS`、`ALL_CHECKS_PASSED`、
  `CONTAINS_DYNAMIC_TAGS`；文件级：`ERRORS_FOUND`、`PASSED_WITH_WARNINGS`、`STATIC_CHECKS_PASSED_WITH_DYNAMIC_SQL`、
  `ALL_STATIC_PASSED`。
- `summary.checksExecuted` / `checksSkipped` 是覆盖度契约。这里**故意没有置信度分数**——不要自己编；也不要把 `valid=true`
  当成"运行期已证明"。`checksSkipped` 非空时（通常是没连数据源的 schema 检查，或动态分支），必须说明哪些检查没执行。
- `hasDynamicSql=true` 的语句，永远不要声称 `ALL_STATIC_PASSED`。

## run_mybatis_sql

用真实参数渲染语句、求值动态标签、用 Druid 校验 SQL，必要时真正执行。

只渲染（默认，最安全）：

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml",
  "methodName": "selectByCondition",
  "params": {
    "name": "Alice",
    "status": 0
  }
}
```

强制分支：

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml",
  "statementId": "selectByCondition",
  "params": {
    "ids": []
  },
  "ifTests": {
    "name != null and name != ''": true
  }
}
```

直接给片段（不依赖文件）：

```json
{
  "rawXml": "<select id=\"find\">SELECT id, name FROM t_user WHERE id = #{id}</select>",
  "params": {
    "id": 1
  },
  "dbType": "mysql"
}
```

连库执行（仅开发/测试库）：

```json
{
  "xmlPath": "src/main/resources/mapper/UserMapper.xml",
  "methodName": "updateStatus",
  "params": {
    "id": 1,
    "status": 2
  },
  "execute": true,
  "dryRun": true,
  "maxRows": 20
}
```

返回结构：

```json
{
  "status": "success",
  "statementId": "selectByCondition",
  "statementType": "select",
  "source": "xmlPath",
  "sourceFile": ".../UserMapper.xml",
  "renderedSql": "SELECT id, name FROM t_user WHERE name = 'Alice'",
  "parameters": [
    {
      "token": "#{name}",
      "property": "name",
      "valueUsed": "'Alice'",
      "provided": true
    }
  ],
  "ifTests": [
    {
      "test": "name != null and name != ''",
      "evaluated": true,
      "source": "ognl"
    }
  ],
  "syntax": {
    "valid": true,
    "statementType": "SELECT",
    "dialect": "mysql"
  },
  "execution": null,
  "warnings": []
}
```

- 定位方式三选一：`mapper` + `methodName`、`xmlPath` + `statementId`、`rawXml`。`statementId` 是 `methodName` 的别名；
  `source` 告诉你实际走了哪条（`rawXml`、`xmlPath`、`mapperXml`、`annotation`）。
- `params` 按参数名给值，支持 `#{user.id}` 这类嵌套对象。`parameters[]` 包含提取到的参数，`provided=false`
  表示使用默认值或未传值，可能属于未启用分支；结合 `renderedSql` 判断是否影响本次覆盖。`ifTests[]` 回显 test 的求值及来源（
  `explicit`、`allIfTestsTrue`、`allIfTestsFalse`、`ognl`、`fallback`）；`fallback` 是启发式结果，强制覆盖条件也不等于真实
  MyBatis 参数求值。
- `format`（默认 true）美化 SQL，`checkSyntax`（默认 true）走 Druid 解析。`dbType` 支持 `mysql`、`oracle`、`postgresql`（别名
  `pgsql`/`postgres`）、`sqlserver`、`h2`、`db2`——**不传时默认按 `mysql` 解析，不会从数据源推断**，非 MySQL 项目务必显式传。
- `execute` 默认 false；`dryRun` 默认 true，对支持事务的 DML 执行回滚（见 `execution.isDryRunRolledBack`），不保证 DDL
  或非事务表可回滚。`maxRows` 默认 50，取值会被限制在 1..1000。`execute=true` 通过 IDE 数据源执行；`dataSource` 选择已有连接，
  `username`、`password` 只覆盖凭据，不能通过它们提供新的连接地址。多数据源时必须指定 `dataSource`。
- 可用 `execute=false` 取得 `renderedSql` 后交给已接入的外部数据库 MCP 或客户端执行。使用该工具自身的连接、事务与行数限制，插件的
  `dryRun` 不会传递到外部工具。没有可用执行工具时报告只完成渲染/静态检查，不必要求用户配置 IDE Database。
- 顶层 `status=success` 表示渲染调用完成，不代表语法或数据库执行通过；分别检查 `syntax.valid`、`execution.executed` 及其错误字段。
- `syntax.valid=false` 表示渲染出的 SQL 解析不通过——去修语句，不要用 `checkSyntax=false` 掩盖。
- 需要授权：`{"error":"license validation failed"}` 表示插件未激活。

使用规矩：先只渲染（`execute=false`），用真实参数覆盖受影响的条件、null /
空集合场景，再按需要选择数据库预检。空集合的结果应符合业务语义；不能为了让语法通过而删除本应限制操作范围的条件。

**边界说明**：这个工具把参数值**内联**进 SQL 后用普通 JDBC `Statement` 执行，不经过 MyBatis 的参数绑定、TypeHandler、拦截器与
resultMap 映射。渲染、语法通过和执行通过分别只证明相应检查的结果；涉及上述运行期行为时，需要实际加载相关配置、使用有效输入并有断言的
MyBatis 测试。

## 错误处理

失败通常返回 `{"error":"..."}`（有时带 `status`）；SQL 工具还可能返回 `syntax.valid=false` 或 `execution.executed=false`
及嵌套的错误信息。常见原因包括路径、Mapper 歧义、数据源、索引和授权。按实际错误修正参数或等待索引后重试；条件未变时不要循环重试，如实报告未完成的检查。
