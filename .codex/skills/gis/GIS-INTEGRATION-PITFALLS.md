# GIS 集成问题复盘

## 2026-06-16 GIS 一期第 1 步基础主数据

**现象**：本轮按方案 A 新增企业、河道、管网基础主数据时，`ruoyi-gis/src/test/java` 已存在大量后续阶段测试，但 `src/main/java` 只应实现第 1 步范围；若直接运行指定测试，Maven 仍会先编译全部测试源码，导致被范围外类缺失阻塞。

**根因**：仓库测试基线包含地图展示、弹窗、拓扑、用户标注等后续模块用例，而本轮验收目标是企业、河道、管网基础 CRUD；Maven Surefire 的 `-Dtest` 过滤发生在测试编译之后，无法绕开历史测试源码编译。

**解决方案**：本轮严格收敛到第 1 步，新增三张 `gis_` 主数据表和对应后端 CRUD 分层；补齐中文 SQL 注释、枚举、JavaDoc、企业关联删除校验和企业空间要素同步；验收以 `ruoyi-gis` 主代码 `clean compile`、`git diff --check` 和 SQL 规则核查为准，不为通过后续阶段测试而扩大实现范围。

**相关文件**：`script/sql/gis.sql`、`docs/superpowers/plans/2026-06-16-gis-phase1-basic-master-data.md`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisRiverController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisRiverServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
