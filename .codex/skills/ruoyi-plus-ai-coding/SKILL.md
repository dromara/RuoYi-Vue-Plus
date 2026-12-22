---
name: ruoyi-plus-ai-coding
description: 在仓库内按代码生成器模板、项目 reference 文档和既有约定生成或修改代码。用于新增或修改 CRUD 模块、controller/service/mapper/BO/VO/entity、MyBatis-Plus/MPJ 查询、数据权限、缓存、翻译/JSON 增强、公共 common 模块能力、JavaDoc 注释，以及与后端接口配套的 Vue 或 React 前端页面、types 和 api 文件；触发后应先按任务类型读取对应 references，再阅读目标模块真实代码和 generator 模板。
---

# RuoYi Plus AI 编码规范

先对齐代码生成器产物，再叠加仓库里真实业务代码已经形成的更强约定。

## 适用场景

在下面这些任务里优先使用此 skill：

- 新增标准 CRUD 模块。
- 根据新表结构补齐 entity、bo、vo、mapper、service、controller。
- 修改已有模块的查询、校验、导入导出、数据权限、事务逻辑。
- 修改 `ruoyi-common` 公共能力，例如 mybatis 查询构造器、translation、json enhance、excel、oss、redis、web 配置。
- 补充或修正 JavaDoc 注释，尤其是公共 API、接口、BO/VO/Entity 字段、Mapper 默认方法、Service/Controller 方法。
- 在系统、监控、工作流、demo 等模块内按现有约定扩展业务代码。
- 为后端新增接口同步补前端 `api/types` 和 Vue `index.vue` 或 React `index.tsx` 页面骨架。

## 不适用场景

下面这些任务不要机械套用本 skill 的 CRUD 规则：

- 基础框架升级、Spring Boot 主版本迁移。
- 与当前分层明显不同的实验性模块。
- 第三方中间件深度接入、基础设施改造。
- 完全脱离 generator 体系的独立子系统。

## 工具选择与模板同步

- 在目标仓库运行 `git status --short`、`git diff` 和 `git diff --cached`，区分已有改动。用 `rg --files` 定位文件，再用 `rg -n` 限定模块查定义、调用和测试。优先用 `apply_patch` 或等价的小范围编辑，保留用户改动和原有格式。
- 对象转换用 `CopyUtils`，入口校验复用 BO 注解，业务编排与事务放 Service。查同模块和 `ruoyi-common` 的真实调用，再按目标模块依赖确认 Hutool 等工具的语义。
- 同步模板时，按技术栈逐文件比较前端 `gen/` 和两个 Boot4 仓库 `ruoyi-modules/ruoyi-gen/src/main/resources/fm/` 下对应的 vue 或 react 目录。用 `git log -p --` 跟踪具体文件，结合真实页面和接口判断有效变化。保留双方独有功能，按任务范围合并，避免按日期整目录覆盖。
- 用 `git diff --no-index --ignore-cr-at-eol` 复查对应模板，核对普通表、树表的字段、权限、导出和按钮。生成逻辑变化时渲染样例并对生成代码做类型检查和 lint。缺失的仓库或未验证的分支要说明。
- 交付前检查 `git diff --check`、实际差异和未跟踪文件，说明验证结果及剩余改动。

## Git 提交规范

- 遵循 Conventional Commits，标题写成 `type: 中文摘要` 或 `type(scope): 中文摘要`。类型用小写英文，范围可选，英文冒号后空一格。摘要用中文动词开头，写明改动对象和效果，末尾不加句号。
- 新功能用 `feat`，缺陷修复用 `fix`，重构用 `refactor`，性能优化用 `perf`，文档用 `docs`，测试用 `test`，仅格式调整用 `style`，构建和依赖用 `build`，持续集成用 `ci`，其他维护用 `chore`。
- 例如 `fix: 修复重置查询后日期范围未清空的问题`、`feat(user): 增加用户批量导出功能`。需要正文时空一行，用中文说明原因和影响。破坏性变更在冒号前加 `!`，并说明迁移方式。
- 一次提交只处理一个目的，相关实现和测试一起提交。提交前用 `git diff --cached` 核对暂存内容，用 `git diff --cached --check` 检查格式。提交后核对提交记录和工作区状态。

## 执行流程

1. 先判断任务类型，并按“文档读取规则”读取当前任务需要的 reference。
2. 确认目标模块，优先复用同模块中最近似功能的写法；新增工具类或通用辅助方法前，执行“已有能力检索”。
3. 新增标准 CRUD 代码前，先读取 `ruoyi-modules/ruoyi-gen/src/main/resources/fm/` 下的 FreeMarker 模板。
4. 命名和分层保持与仓库一致：
   `domain` entity、`domain.bo`、`domain.vo`、`mapper`、`service`、`service.impl`、`controller`。
5. 优先在生成器结构上扩展，不要自行发明新的分层。
6. 修改 `ruoyi-system` 这类复杂模块前，先阅读同类现有实现，因为这些模块通常比生成器默认产物多出数据权限、联表、缓存、安全校验等逻辑。
7. 修改 `ruoyi-common` 公共模块前，先阅读同包接口、实现类和调用点，优先保持已有 API 语义与兼容性。
8. 只补注释或文档时，不运行无关格式化，不重排 import，不改代码逻辑。

### 已有能力检索

1. 按能力类别搜索同模块、`ruoyi-common` 和已有依赖，例如类型转换、字符串处理、集合处理、日期计算；不要只搜拟新增的方法名。
2. 优先阅读实际调用示例，再核对候选实现或依赖 API；结合目标模块的 `pom.xml`、传递依赖及版本确认可用性，不能仅凭仓库其他模块有调用或根 POM 管理了版本就认定可用。
3. 按适用 reference 核对业务语义；满足需求时直接复用，不添加无业务语义的包装。不满足时保留必要的业务差异，再决定是否新增。

## 功能变更与单元测试

- 测试命令、测试分层和结果判定见 [references/testing.md](references/testing.md)。

- 新增、修改功能或修复缺陷时，必须同步新增或更新对应单元测试。先查目标模块的测试目录和运行方式，优先扩展已有用例，缺少对应测试时补建。仅修改文档、注释或格式且不改变行为时免测。
- 逐项核对变更点，用断言验证正常结果、关键边界和异常分支。修复缺陷时补充能复现原问题的回归用例，保留对未变更行为的断言，禁止通过删除、跳过用例或放宽断言使测试通过。
- 交付前运行受影响的测试，确认目标用例实际执行并通过。说明覆盖的行为、执行命令和结果。若测试受阻或失败，列明原因和未验证范围，不得将编译成功或零用例执行视为通过。

## 文档读取规则

使用本 skill 时，先按任务类型读取适用 reference，不一次性展开所有文档：

- 后端 Java、Mapper、Service、Controller、BO、VO、Entity、权限、查询、公共模块或 JavaDoc 任务，先读 [references/backend.md](references/backend.md)。
- 前端 Vue、React、TypeScript、api、types 或页面任务，先读 [references/frontend.md](references/frontend.md)。
- 不确定任务边界、需要标准调用方式或需要对照典型场景时，再读 [references/examples.md](references/examples.md)。

reference 用来约束实现方式和自检范围；本技能的明确编码要求优先于旧代码和模板，其他差异再以当前模块真实代码和实际调用点为准。

## 优先级规则

先遵守用户当前要求及本技能的明确编码要求，再按下面顺序选择参考实现：

1. 当前模块内最近似业务代码。
2. 当前仓库公共基础模块约定，例如 `common-mybatis`、`common-core`、`common-web`。
3. 代码生成器模板。
4. 通用 Spring Boot / MyBatis-Plus 习惯。

也就是说：

- 同模块已有成熟实现时，优先复用该实现。
- 同模块没有现成代码时，再参考 generator 模板。
- 不要因为“更通用”就覆盖掉项目已形成的强约定。

## 后端规则

Java、MyBatis-Plus、BO/VO/entity、controller、mapper、service 的具体规则见 [references/backend.md](references/backend.md)。

## 前端规则

Vue 3、React、TypeScript API 文件、生成式列表页、表单状态、字典和日期范围约定见 [references/frontend.md](references/frontend.md)。

## 使用案例

具体调用方式见 [references/examples.md](references/examples.md)。

## 仓库通用规则

- 遵循 [`.editorconfig`](../../../.editorconfig)：UTF-8、LF，默认 4 空格，JSON/YAML 为 2 空格。
- 后端开发和测试使用 JDK 21 或更高版本，代码使用 Java 21 正式支持的语法和 API，优先采用能简化当前实现的现代写法，不使用预览特性；具体规则见后端 reference。
- 同等业务语义且当前模块依赖可用时，通用处理优先使用 Hutool；项目已有业务封装继续复用，不重复造工具或添加无业务语义的包装。
- 确需新增的工具能力按工具类封装，放在所属模块的 `utils` 包或其子包；业务编排仍放 Service。
- 禁止手写 SQL；单表使用 MyBatis-Plus，多表查询必须通过 `MPJBaseMapper` 和 MPJ wrapper 实现。
- 新增、修改的字段约束优先放 BO 校验注解，并在接口入口触发；禁止无用校验、重复校验及对数据库查询结果再次套用请求字段校验。
- 代码中需要主动触发对象校验时，优先使用项目 `ValidatorUtils.validate(object, groups...)` 复用注解约束；已由入口完成相同校验时不再重复调用。
- 补全必要 JavaDoc、分支和空值处理；`if/else` 等分支体必须使用大括号，单行分支也不省略，避免无依据的防御性判空。
- 不要把 `BaseMapperPlus`、`PageQuery`、`PageResult`、`R`、`CopyUtils` 或项目工具类替换成临时自造方案。
- 仓库已使用 `List.of(...)` 的地方，数组转列表优先继续沿用。
- import、注解顺序、文件结构以附近代码为准，不要顺手重排整个文件。
- 公共 API、接口、BO/VO/Entity 字段、Mapper 默认方法、Service/Controller 方法按后端 reference 补全 JavaDoc；实现内注释只解释不直观的业务规则。

## 决策规则

- 如果任务是围绕单表的标准 CRUD，尽量贴近生成器默认产物。
- 如果目标模块已经存在必要的业务校验、数据权限、事务、缓存、Excel 导入导出、联表查询等逻辑，应在此基础上扩展；不要照搬无用或重复校验，也不要沿用与本技能明确要求冲突的旧写法。
- 如果附近 controller 接口已经带有权限、日志、防重、加密、分组校验等注解，新接口默认同步保持一致，除非有明确理由不这样做。
- 如果 BO 或 VO 需要字段校验、翻译、Excel 注解，应优先参考同模块同用途对象，不要机械套通用注解。
- 如果修改公共基础模块，优先保持公开 API 兼容，新增能力要查调用点和同包风格。
- 如果任务只涉及注释，默认补 JavaDoc 并保持实现不变；框架覆写方法不强行重复注释，除非业务语义不直观。

## 目录映射规则

标准后端模块通常按下面结构组织：

- `src/main/java/.../domain/Entity.java`
- `src/main/java/.../domain/bo/EntityBo.java`
- `src/main/java/.../domain/vo/EntityVo.java`
- `src/main/java/.../mapper/EntityMapper.java`
- `src/main/java/.../service/IEntityService.java`
- `src/main/java/.../service/impl/EntityServiceImpl.java`
- `src/main/java/.../controller/EntityController.java`
- `src/main/java/.../utils/BusinessUtils.java`（确需新增的工具类）

标准生成器模板通常对应：

- `fm/java/domain.java.ftl` -> entity
- `fm/java/bo.java.ftl` -> bo
- `fm/java/vo.java.ftl` -> vo
- `fm/java/mapper.java.ftl` -> mapper
- `fm/java/service.java.ftl` -> service interface
- `fm/java/serviceImpl.java.ftl` -> service impl
- `fm/java/controller.java.ftl` -> controller
- `fm/xml/mapper.xml.ftl` -> 仅用于识别既有 XML 结构，不据此新增手写 SQL

## 任务分型

### 1. 标准单表 CRUD

优先按 generator 模板落骨架，再补校验、权限、导出、翻译等项目约定。

### 2. 强业务模块扩展

如果目标模块像 `system`、`workflow` 一样已经有复杂逻辑，优先增量修改，不要回退成模板式简化代码。

### 3. 基础能力复用

如果涉及数据权限、缓存、事务、导入导出、字典、翻译、加密、分组校验，优先查项目已有做法并复用公共能力。

### 4. 公共基础模块修改

修改 `ruoyi-common` 下的基础能力时，优先保证二进制/API 兼容：不要轻易改公开方法签名、泛型、返回值或异常语义。新增注释和小范围能力时，先查同包现有风格，例如 `common-mybatis` 的链式 wrapper、`common-translation` 的 `TranslationInterface` 实现、`common-json` 的字段处理器。

### 5. 注释修正任务

只要求“加注释/完善注释”时，默认补 JavaDoc，不改实现。优先补公共 API、接口方法、字段含义、复杂私有辅助方法；覆写框架回调方法只有在当前文件已有注释风格或业务语义不直观时才补。

## 输出要求

使用本 skill 时，默认期望产出应满足：

- 后端分层完整，不直接在 controller 里堆业务逻辑。
- `BO/VO/Entity` 职责分明。
- 查询、分页、删除校验、写入校验逻辑闭环完整。
- 权限、日志、防重、事务、数据权限尽量贴近同模块现有实现。
- 如果同步改前端，前端 API 路径和后端接口保持一致。
- 确需新增工具类或通用辅助方法时，在交付说明中简述检索过的现有能力为何不适用，无需为此额外添加代码注释；既有 JavaDoc 规则仍适用。

## 快速检查清单

- 每个功能变更点是否都有对应的单元测试断言，相关用例是否实际执行并通过。
- 新增工具类或通用辅助方法是否已完成同类能力检索与语义核对，避免重复实现或无业务语义的包装。
- 包路径和 `@RequestMapping` 与模块保持一致。
- 权限标识遵循 `${module}:${business}:${action}`。
- 单表 Mapper 继承 `BaseMapperPlus<Entity, Vo>`；多表查询的 Mapper 必须具备 `MPJBaseMapper<Entity>` 能力。
- 手写 Service 注入 Mapper 时使用具体业务短名；代码生成器模板按类名首字母小写命名，例如 `SysRoleMapper` 生成 `sysRoleMapper`。
- Service 按场景返回 `PageResult` 或 `List<Vo>`。
- 单表查询使用 `LambdaQueryWrapper`，多表查询使用 MPJ wrapper；不得在 XML、注解或字符串片段中手写 SQL。
- 通用处理是否优先复用 Hutool，新增工具类是否放在所属模块 `utils` 包并禁止实例化。
- 新增、修改字段约束是否由 BO 注解在入口校验，是否存在重复校验、无业务意义的判空或数据库结果字段重校验。
- Java 代码是否使用 Java 21 正式能力，分支是否带大括号，JavaDoc、空值语义和格式是否完整一致。
- 公共 Mapper 链式能力优先沿用 `LambdaCrudChainWrapper`、`LambdaQueryBuilder`、`LambdaQueryCondition` 的 `IfPresent` / `IfText` / `IfNotEmpty` 风格。
- 翻译能力优先沿用 `TranslationInterface` + `@TranslationType` + `@Translation`，批量翻译实现 `translationBatch`，避免退化成逐条查询。
- JSON 响应增强优先沿用 `JsonFieldProcessor` 的 `collect` / `prepare` / `process` 三阶段模型。
- 前端 API 路径与后端路由完全对应。
- 前端列表页继续使用对应前端工程已有工具：Vue 侧如 useDateRangeQuery、modal、requestDownload、`useDict`、`pagination`；React 侧如 `ProTable`、`ModalForm`、`useTableSelection`、`useDateRangeQuery`、`useTableExport`。

## 推荐提问方式

推荐把任务描述到下面这个粒度：

- 目标模块和业务名
- 是新建模块还是修改已有模块
- 表名或接口前缀
- 是否需要分页、导出、导入、数据权限、字典、翻译、联表
- 希望参考哪个现有模块

例如：

- 使用 `$ruoyi-plus-ai-coding` 在 `system` 模块新增一个标准单表 CRUD，参考 `SysConfig` 与 generator 模板。
- 使用 `$ruoyi-plus-ai-coding` 修改 `workflow/category` 的查询和导出逻辑，保持现有模块风格。
