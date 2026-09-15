# 前端规范 / 构建测试 / 既有失败基线

## 构建与测试（后端）

- `./mvnw` **无执行权限** → 用系统 `mvn`（3.9.16）或 `sh mvnw`。
- 父 pom 默认 `maven.test.skip=true` → 跑测试必须显式 `-Dmaven.test.skip=false`。
- surefire 按 `@Tag` 过滤 → **新测试必须打 `@Tag("local")` + `@Tag("dev")`**。
- 单模块要带 `-am`：
  `mvn -o -pl <模块> -am test -Dmaven.test.skip=false -Pdev -Dtest='XxxTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`
- 测试风格：JUnit5 + AssertJ + Mockito；`*PolicyTest`/`*ContractTest` 放 `src/test/java/org/dromara/<module>/`，Service 单测放 `.../service/`。
- 归档测试：`*Test` 放 `src/test/java/org/dromara/<module>/` 根下。

### 已知既有失败清单（2026-09-15 实测，非新改动引入）

`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev` 全量 **1112 项** → **7 失败 + 1 错误**：

| 测试类 | 失败 | 错误 |
|---|---|---|
| `GisDeptParkFieldPolicyTest` | 2 | 0 |
| `GisPipelineExcelImportPolicyTest` | 2 | 0 |
| `GisMqttCommentPolicyTest` | 1 | 0 |
| `GisRelationObjectVoPolicyTest` | 1 | 0 |
| `GisControlReplyRuleEvaluatorTest` | 1 | 0 |
| `GisPhase3ControllerPolicyTest` | 0 | 1 |

→ 判断回归**只比对这张清单**，不要比总数、更不要要求全绿（总数随仓库演进而漂移）。

### 量「真基线」的方法（别信记忆里的数字）

记忆里的项数会过期（曾记「969 项」「469 通过」都已被后续提交改变）。需要精确基线时**当场量**：

```bash
# 后端：直接看 surefire 报告，列出失败清单
cd ruoyi-modules/ruoyi-gis/target/surefire-reports && python3 - <<'PY'
import glob, xml.etree.ElementTree as ET
tot=f_=e_=0; bad=[]
for p in glob.glob('TEST-*.xml'):
    r=ET.parse(p).getroot()
    tf=int(r.get('failures') or 0); te=int(r.get('errors') or 0)
    tot+=int(r.get('tests') or 0); f_+=tf; e_+=te
    if tf or te: bad.append((r.get('name').split('.')[-1], tf, te))
print(f'tests={tot} failures={f_} errors={e_}')
for n,tf,te in sorted(bad): print(f'  {n}  failures={tf} errors={te}')
PY

# 前端：stash 掉本次改动前后各跑一次（前端是独立 git 仓库、工作区通常只有本次改动，stash 安全）
cd nanda-gis-web && git stash push -u -m probe && npx vue-tsc --noEmit --skipLibCheck 2>&1 | grep -cE 'error TS' && git stash pop
```

⚠️ **不要用 `rm -rf target/test-classes` 强刷测试编译**：会被安全删除守卫拦下（>50 个文件需确认）。Maven 增量编译在**改了测试源码**时会正常重编；遇到「改了源码但报错行号对不上」的老症状，再考虑 `mvn clean`（更慢但不会被拦）。

## 前端（nanda-gis-web）

- **独立 git 仓库**，提交/看 diff 需 `cd nanda-gis-web`。
- 单测 `npx vitest run --dom <路径>`；类型检查 `npx vue-tsc --noEmit --skipLibCheck`。
- **既有失败基线（2026-09-15 实测）**：`vue-tsc` **209** 项报错（存量 `src/views/workflow/**` 等）；`vitest run --dom` **463 项 / 460 通过 / 3 失败**（失败固定为 `global-search`、`enterprise-schema`、`detail-by-code`）。同样**只比对失败清单**，项数会漂移。
- ⚠️ `vue-tsc` 的报错数**可能被业务改动降低**：清掉一处既存死代码（未使用的常量/变量）就会 −1。核对时看「新增/改动文件是否 0 报错」，而不是总数是否相等。
- 格式化先 `npx eslint --fix` 再 `npx prettier --write`；⚠️ `eslint --fix` 会顺改全文件 import 顺序，超长存量文件（`largeScreen/.../tables/index.tsx`）需手工回退无关 diff。
- 请求走 `alovaInstance`（`@/utils/http`），全局 `timeout: 10_000`；**单接口可用 method config 覆盖 `timeout`**（如 `{ params, timeout: 30_000 }`）。
- `*-search.vue` 统一 `defineExpose({ getValues, resetFields })` + `useTableQuery(searchFormRef, tableRef)`；列表导出走 `useBlobExport(api)`，**导出文件名前端拼**（后端只写 `{uuid}_{sheetName}.xlsx`）。
- 跨视图共享纯逻辑放 `views/gisControl/_shared/*.ts`（`<script setup>` 内不能 `export`），单测放 `_shared/__tests__/`。
- vxe-table + `withDefaultVxeGridOptions`（返回 `reactive()`）：动态列需**赋新数组**才触发 `loadColumn`；`proxyConfig.ajax.query` 返回 `{rows,total}` 即走全局映射。默认 `pageSize: 10`、`pageSizes: [10,20,30]`。
- 图表用 `@/components/echarts`（已按需注册），无共享图表组件，需自建薄封装。
- 时间串 `yyyy-MM-dd HH:mm:ss` **禁止 `new Date(x).toISOString()`**（UTC 偏移 8 小时）。
- ⛔ **`largeScreen/content/main/tables/index.tsx` 的地图打点/定位（`flyToPoint`）是禁改区**，改前先问；各面板（PFK/LLJC/YWJC/SZJC/BZJC/SZWZ…）须保持一致的调用模式。数组分支 2D 自动跳过 `lat/lng==null`、3D 不跳；单对象分支只查找不新建点位，且 `info_map` 必须传**字段完整的设备原对象**。
