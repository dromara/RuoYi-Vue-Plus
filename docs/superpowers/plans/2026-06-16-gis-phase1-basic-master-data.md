# GIS 一期第 1 步基础主数据实施计划

**目标**：按方案 A 完成 GIS 一期第 1 步后端闭环，覆盖企业、河道、管网三类基础主数据。

**范围**：仅实现基础主数据 SQL、Entity、BO、VO、Mapper、Service、Controller、分页查询、详情、新增、修改、启用/禁用、逻辑删除和基础校验。不扩展二期/四期测试中引用的设备、监测、弹窗配置、用户标注等后续模块。

**技术约束**：代码位于 `ruoyi-modules/ruoyi-gis`，表名前缀为 `gis_`，类注释使用 `@author Liu Hao`，字段与方法补 JavaDoc，SQL 表和字段注释使用中文，小数字段使用 `double`，日期字段使用 `LocalDate`/`LocalDateTime`。

## 执行清单

- [x] 新增 GIS 通用状态、河道等级、管网类型枚举。
- [x] 新增 `gis_enterprise`、`gis_river`、`gis_pipeline` 三张表 SQL。
- [x] 新增企业基础信息 Entity、BO、VO、Mapper、Service、Controller。
- [x] 新增河道基础信息 Entity、BO、VO、Mapper、Service、Controller。
- [x] 新增管网基础信息 Entity、BO、VO、Mapper、Service、Controller。
- [x] 企业新增/修改校验企业编号唯一、统一社会信用代码唯一、状态合法、经纬度成对填写且范围合法。
- [x] 企业删除前校验排口、应急池、归档资料关联数量。
- [x] 企业新增/修改后同步统一空间要素。
- [x] 河道新增/修改校验河道编号唯一、状态合法、河道等级合法、长度和流域面积非负。
- [x] 管网新增/修改校验管网编号唯一、状态合法、管网类型合法、总长度/管径/埋深非负。
- [x] 控制器补齐列表、详情、新增、修改、状态修改、删除接口，并添加权限、日志和防重复提交注解。
- [x] 补齐 JavaDoc、计划文档和 GIS 复盘文档。
- [x] 运行 `git diff --check`。
- [x] 运行 GIS 主模块编译验证。

## 验证策略

本轮主验收命令为：

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests clean compile
```

说明：当前 `ruoyi-gis/src/test/java` 已存在多个后续阶段测试，引用本次第 1 步范围外的类；Maven 在执行指定测试前仍会编译全部测试源码，因此不能用“全量 testCompile 通过”作为本轮验收标准。本轮不为通过历史测试而补做后续阶段模块。
