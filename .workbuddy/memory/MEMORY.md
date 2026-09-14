# nanda-gis 项目长期记忆

## 模块依赖关系（重要）

- `ruoyi-gis` 与 `ruoyi-system` **互不依赖**，两者都只依赖 `ruoyi-api`（`org.dromara.system.api.*` 跨模块接口所在模块）。
- 因此**跨模块 SPI / 共享契约必须放 `ruoyi-api`**，不能放 `ruoyi-system`。
- `ruoyi-common-core` 放通用枚举（如 `OssExtBizTypeEnum`）与工具类。

## 构建与测试

- `./mvnw` **没有执行权限**，用系统的 `mvn`（3.9.16）或 `sh mvnw`。
- 父 pom 默认 `<maven.test.skip>true</maven.test.skip>`，跑测试必须显式 `-Dmaven.test.skip=false`。
- surefire 用 `<groups>${profiles.active}</groups>` 按 `@Tag` 过滤，**新测试必须打 `@Tag("local")` + `@Tag("dev")`**，否则不会被执行。
- 只编译/测试单个模块时要带 `-am`，否则解析不到同级模块的 jar（仓库里没 install 过）。
- 典型命令：
  - 编译：`mvn -o -pl ruoyi-api,ruoyi-modules/ruoyi-system -am test-compile -Dmaven.test.skip=false -Pdev`
  - 跑指定测试：`mvn -o -pl ruoyi-modules/ruoyi-system -am test -Dmaven.test.skip=false -Pdev -Dtest='XxxTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`
- 测试风格：`@Tag("local") @Tag("dev")` + JUnit5 + AssertJ + Mockito；"PolicyTest"/"ContractTest" 放 `src/test/java/org/dromara/<module>/`，Service 单测放 `.../service/`。
- 环境：MyBatis 3.5.19（`Reflector` 支持 record 属性访问，mapper 里可用 `#{point.field}` / `${point.field}`）、MyBatis-Plus 3.5.17、JDK 21 编译目标。

## 数据库与 SQL 约定

- 主库 MySQL 8；`script/sql/` 为基础脚本，`script/sql/update/YYYY-MM-DD-描述.sql` 为增量脚本。
- 增量脚本需**幂等**：用 `information_schema` + `set @sql / prepare stmt / execute / deallocate` 模式（参考 `2026-07-14-gis-attachment-url-ossid.sql`）。
- 逻辑删除列统一 `del_flag char(1) default '0'`；判断「未删除」即 `del_flag = '0'`。

## 前端仓库与约定

- `nanda-gis-web` 是**独立的 git 仓库**（自带 `.git`），主仓库看不到它的改动；提交/看 diff 要 `cd nanda-gis-web`。
- 单测：`npx vitest run --dom <路径>`；类型检查 `npx vue-tsc --noEmit --skipLibCheck`（存量约 200 个 error，看新增文件是否有报错即可）。
- 格式化用 prettier（`npx prettier --write <files>`）；注意 prettier 会重排 Vue 模板属性换行。
- 「*-search.vue」统一 `defineExpose({ getValues, resetFields })`，用 `useTableQuery(searchFormRef, tableRef)` 把表单值合并进表格查询。
- 列表页导出统一走 `useBlobExport(api)`；**导出文件名由前端拼**（后端 `ExcelBuilder` 只写 `{uuid}_{sheetName}.xlsx`，前端靠 `download` 属性覆盖）。

## 设计文档流程

- 用 `openspec` 管理变更：`openspec/changes/<change-id>/` 下放 `proposal.md` / `design.md` / `tasks.md` / `specs/<capability>/spec.md`。
- 完成后跑 `openspec validate <change-id> --strict` 和 `git diff --check`。
- `tasks.md` 要在实现后回填勾选状态，并如实记录与计划的偏差，不要留过期描述。

## OSS 引用关系（截至 2026-09-11）

- 全系统引用 `sys_oss.oss_id` 的引用点仅 4 处：`gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`、`sys_user.avatar`。
- **新增保存 ossId 的业务列时，必须新增/扩展 `OssReferenceContributor` 实现**，否则文件会被误判为无引用而遭误删。
- `sys_oss.ext1`（`bizType/refType/refId/isTemp`）是弱绑定，**不可**用于引用判定。
