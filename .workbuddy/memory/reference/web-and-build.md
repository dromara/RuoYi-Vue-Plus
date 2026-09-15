# 前端规范 / 构建测试 / 既有失败基线

## 构建与测试（后端）

- `./mvnw` **无执行权限** → 用系统 `mvn`（3.9.16）或 `sh mvnw`。
- 父 pom 默认 `maven.test.skip=true` → 跑测试必须显式 `-Dmaven.test.skip=false`。
- surefire 按 `@Tag` 过滤 → **新测试必须打 `@Tag("local")` + `@Tag("dev")`**。
- 单模块要带 `-am`：
  `mvn -o -pl <模块> -am test -Dmaven.test.skip=false -Pdev -Dtest='XxxTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`
- 测试风格：JUnit5 + AssertJ + Mockito；`*PolicyTest`/`*ContractTest` 放 `src/test/java/org/dromara/<module>/`，Service 单测放 `.../service/`。
- 归档测试：`*Test` 放 `src/test/java/org/dromara/<module>/` 根下。

### 已知既有失败（2026-09-15，非新改动引入）

`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev` 全量约 969 项 → **7 失败 + 1 错误**：
`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`。
→ 判断回归用「与上表比对」，不要要求全绿。

## 前端（nanda-gis-web）

- **独立 git 仓库**，提交/看 diff 需 `cd nanda-gis-web`。
- 单测 `npx vitest run --dom <路径>`；类型检查 `npx vue-tsc --noEmit --skipLibCheck`。
- **既有失败基线（2026-09-15，stash 已复现，勿误判回归）**：`vue-tsc` **210** 项报错（存量 `src/views/workflow/**` 等）；`vitest run --dom` 全量 **469 通过 / 3 失败**（global-search、enterprise-schema、detail-by-code）。
- 格式化先 `npx eslint --fix` 再 `npx prettier --write`；⚠️ `eslint --fix` 会顺改全文件 import 顺序，超长存量文件（`largeScreen/.../tables/index.tsx`）需手工回退无关 diff。
- 请求走 `alovaInstance`（`@/utils/http`），全局 `timeout: 10_000`；**单接口可用 method config 覆盖 `timeout`**（如 `{ params, timeout: 30_000 }`）。
- `*-search.vue` 统一 `defineExpose({ getValues, resetFields })` + `useTableQuery(searchFormRef, tableRef)`；列表导出走 `useBlobExport(api)`，**导出文件名前端拼**（后端只写 `{uuid}_{sheetName}.xlsx`）。
- 跨视图共享纯逻辑放 `views/gisControl/_shared/*.ts`（`<script setup>` 内不能 `export`），单测放 `_shared/__tests__/`。
- vxe-table + `withDefaultVxeGridOptions`（返回 `reactive()`）：动态列需**赋新数组**才触发 `loadColumn`；`proxyConfig.ajax.query` 返回 `{rows,total}` 即走全局映射。默认 `pageSize: 10`、`pageSizes: [10,20,30]`。
- 图表用 `@/components/echarts`（已按需注册），无共享图表组件，需自建薄封装。
- 时间串 `yyyy-MM-dd HH:mm:ss` **禁止 `new Date(x).toISOString()`**（UTC 偏移 8 小时）。
- ⛔ **`largeScreen/content/main/tables/index.tsx` 的地图打点/定位（`flyToPoint`）是禁改区**，改前先问；各面板（PFK/LLJC/YWJC/SZJC/BZJC/SZWZ…）须保持一致的调用模式。数组分支 2D 自动跳过 `lat/lng==null`、3D 不跳；单对象分支只查找不新建点位，且 `info_map` 必须传**字段完整的设备原对象**。
