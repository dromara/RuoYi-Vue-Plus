# 企业导入按名称更新实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**Goal:** 企业 Excel 导入按全库企业名称匹配，已存在企业更新原记录，不存在企业继续新增，避免重复导入产生重复企业。

**Architecture:** 在企业 Service 增加只供 Excel 导入使用的 `importByBo` 方法。该方法先标准化名称并通过企业 Mapper 精确查询；命中后保留企业 ID 调用更新入口，未命中则复用现有新增入口。Controller 仅替换企业导入传入的函数引用，通用 `GisExcelImportService` 和手工新增语义不变。

**Tech Stack:** Java 25、Spring、MyBatis-Plus、JUnit 5、Mockito、Maven。

## Global Constraints

- 全库按去除首尾空格后的企业名称精确匹配，不区分所属园区；名称匹配查询不受当前部门数据权限过滤，命中后的更新仍必须经过企业 Mapper 数据权限。
- 仅企业 Excel 导入采用更新或新增，手工新增接口保持原有新增语义。
- 空企业名称继续由现有校验处理，不作为匹配键。
- 同一文件重复名称按导入顺序以后者覆盖前者。
- 不清理历史重复数据，不新增数据库唯一索引。
- 遵循 GIS 模块 JavaDoc、`@author Liu Hao`、数据权限和 JDK 25 约定。

### Task 1：补充企业导入服务回归测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

**Interfaces:**
- Consumes: 计划中的 `GisEnterpriseServiceImpl.importByBo(GisEnterpriseBo)` 和 `GisEnterpriseMapper.selectByEnterpriseName(String)`。
- Produces: 可验证企业名称更新、新增、名称空格规范化及同批后者覆盖的测试契约。

- [x] **Step 1: 编写命中名称后更新原企业的失败测试**

在现有测试类中增加测试：构造名称带首尾空格的 BO，Mock `selectByEnterpriseName("南京测试企业")` 返回已有 `GisEnterprise`（ID 为 9），Mock `updateById` 返回 1；调用 `service.importByBo(bo)`，断言返回 true、更新实体 ID 为 9、名称为去空格后的值，并断言不调用 `insert`。

- [x] **Step 2: 编写名称不存在时新增的失败测试**

Mock `selectByEnterpriseName` 返回 null，Mock 企业编号和统一社会信用代码校验通过，Mock `insert` 返回 1；调用 `importByBo`，断言调用 `insert` 且不调用 `updateById`。

- [x] **Step 3: 编写同批重复名称以后者覆盖的失败测试**

连续调用两次 `importByBo`：第一次名称为同名企业且查询为空并返回新增 ID，第二次按同名查询返回第一次新增企业 ID；断言第二次走 `updateById`，更新字段来自第二个 BO，证明导入服务按顺序处理时后者覆盖前者。

- [x] **Step 4: 运行测试确认按预期失败**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false \
-Dtest=GisEnterpriseServiceImplTest -Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

预期：测试因 `importByBo` 或名称查询方法尚未存在而失败，确认失败原因来自待实现功能而不是测试配置。

### Task 2：实现名称匹配更新逻辑并接入企业导入

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`

**Interfaces:**
- Consumes: Task 1 的测试契约和现有 `insertByBo/updateByBo` 校验逻辑。
- Produces: `GisEnterpriseMapper.selectByEnterpriseName(String)`、`IGisEnterpriseService.importByBo(GisEnterpriseBo)`，以及企业 Controller 对 `/import` 的接入。

- [x] **Step 1: 增加带数据权限的企业名称查询 Mapper 方法**

在 `GisEnterpriseMapper` 增加带 JavaDoc 的默认方法：使用 `selectOne(Wrappers.lambdaQuery(GisEnterprise.class).eq(GisEnterprise::getEnterpriseName, enterpriseName))` 精确查询，不添加 `@DataPermission`，保证名称判重覆盖全库；命中后的更新仍调用已有带 `@DataPermission` 的 `updateById`。

- [x] **Step 2: 增加企业导入 Service 接口方法**

在 `IGisEnterpriseService` 声明 `Boolean importByBo(GisEnterpriseBo bo)`，明确该方法只用于 Excel 导入的按名称新增或更新。

- [x] **Step 3: 实现最小导入 upsert 流程**

在 `GisEnterpriseServiceImpl` 中：

```java
public Boolean importByBo(GisEnterpriseBo bo) {
    String normalizedName = StringUtils.trim(bo == null ? null : bo.getEnterpriseName());
    if (bo != null) {
        bo.setEnterpriseName(normalizedName);
    }
    GisEnterprise existing = StringUtils.isBlank(normalizedName)
        ? null : enterpriseMapper.selectByEnterpriseName(normalizedName);
    if (existing != null) {
        bo.setEnterpriseId(existing.getEnterpriseId());
        return updateByBo(bo);
    }
    return insertByBo(bo);
}
```

实现需保持空 BO 的现有异常语义，名称非空时先更新或新增；更新路径复用 `updateByBo`，新增路径复用 `insertByBo`，不得复制或削弱既有编号、统一社会信用代码和经纬度校验。

- [x] **Step 4: 仅替换企业 Controller 导入函数引用**

将 `GisEnterpriseController.importData` 中 `enterpriseService::insertByBo` 替换为 `enterpriseService::importByBo`，保持导入日志、失败聚合、权限注解和事务行为不变。

- [x] **Step 5: 运行 Task 1 测试确认通过**

重复执行 Task 1 测试命令，预期新增导入测试和原有企业服务测试全部通过。

### Task 3：验证、复盘和文档台账收口

**Files:**
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `docs/superpowers/plans/2026-08-22-gis-enterprise-import-name-upsert.md`

**Interfaces:**
- Consumes: Task 2 的实现和测试结果。
- Produces: 可复现的验收记录、GIS 复盘记录和完成状态。

- [x] **Step 1: 运行企业服务目标测试**

运行 JDK 25 Maven 目标测试，确认 `GisEnterpriseServiceImplTest` 通过且无新增失败。

- [x] **Step 2: 运行主模块编译**

运行：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
bash mvnw -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期 Maven `BUILD SUCCESS`。

- [x] **Step 3: 执行差异和残留检查**

运行 `git diff --check`，并静态确认企业导入已不再传入 `enterpriseService::insertByBo`，其他 GIS 导入仍保持原调用方式。

- [x] **Step 4: 更新 GIS 复盘文档**

在 `GIS-INTEGRATION-PITFALLS.md` 追加“现象 → 根因 → 解决方案 → 相关文件”四段式记录；在 `SKILL.md` 当前进度追加完成项；在一期台账补充实现、验证和状态；将本计划清单更新为完成状态。

- [x] **Step 5: 最终核对工作区**

确认不覆盖用户已有的 `ruoyi-admin/src/main/resources/application.yml` 修改；检查 `git status --short`、`git diff --check` 和目标测试输出后再汇报结果。
