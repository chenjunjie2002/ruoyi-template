# 若依基座协作规范

## 按任务加载技能

在设计、实现、排查或审查前，按实际改动和影响范围读取下列 `SKILL.md`。跨端、跨层任务取并集，同一任务内同一技能只需加载一次。可用
`$技能名` 显式调用。即使环境未自动发现技能，也要按仓库路径读取。参与任务的子代理遵循同一规则。

| 任务                                                                 | 必须加载                                                                                                                       |
|----------------------------------------------------------------------|--------------------------------------------------------------------------------------------------------------------------------|
| Java 后端、服务端接口、业务服务、事务和数据访问                      | [`ruoyi-backend`](.agents/skills/ruoyi-backend/SKILL.md)                                                                       |
| 数据库表设计、字段、主键、虚拟外键（逻辑外键）、索引、约束和增量 SQL | [`ruoyi-db-design`](.agents/skills/ruoyi-db-design/SKILL.md)                                                                   |
| MyBatis 代码生成、Mapper 接口、XML、映射 SQL 与动态查询              | `ruoyi-backend` + [`mybatis-code-helper`](.agents/skills/mybatis-code-helper/SKILL.md)                                         |
| 新建或修改数据库表并同步生成代码                                     | `ruoyi-db-design` + `ruoyi-backend` + `mybatis-code-helper`                                                                    |
| PC Web、H5、微信小程序、共享逻辑、前端 API 与类型                    | [`ruoyi-frontend`](.agents/skills/ruoyi-frontend/SKILL.md)                                                                     |
| 视觉方案、截图评审、明暗主题与交互设计                               | [`ruoyi-ui`](.agents/skills/ruoyi-ui/SKILL.md)                                                                                 |
| 页面开发、组件实现、布局或样式调整                                   | `ruoyi-frontend` + `ruoyi-ui`                                                                                                  |
| 完整前后端业务功能                                                   | `ruoyi-backend` + `ruoyi-frontend` + `ruoyi-ui`，涉及表结构再加载 `ruoyi-db-design`，涉及 MyBatis 再加载 `mybatis-code-helper` |

技能名称与 `.agents/skills/` 下的目录名一致。详细规范在对应技能中维护。项目路径相对仓库根目录，Markdown 链接相对所在文件。

## 公共约束

- 优先复用既有结构和能力，严禁过度设计、无关修改及未经授权的架构调整。只完成当前任务，保持未涉及的业务流程。
- 这是全新系统。新需求与旧逻辑冲突时以新需求为准，禁止添加旧逻辑兼容分支。
- 业务状态、类型和阈值必须使用常量或枚举，禁止业务魔法值。普通计数、索引、数学运算及语义明确的字面量无需封装。
- 未经授权严禁执行 Git 提交、推送、合并或回滚。尊重工作区已有改动，区分代码修改、实际执行和验证结果。

## 设计文档与 SQL

- 每项业务在 `doc/design/` 只维护一份 `某某某业务计划和实施.md`，复用已有文档。用注释标明实施日期。向用户征询方案时，记录当时的问题、提供的选项和用户最终选择。
- SQL 变更写入 `doc/sql/change/`。同一对话只维护一个 `某某某业务变更.sql`，用注释说明变更原因和日期。文档与 SQL 均禁止以日期命名。
- 已有表的字段、索引和约束必须使用 `ALTER TABLE` 增量调整，严禁删除表后重建。仅新建表时允许 `CREATE TABLE`。
