## 2026-06-12 企业管理 CRUD 与空间要素同步

**现象：** 企业服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEnterprise`、`GisEnterpriseBo`、`GisEnterpriseMapper`、`GisEnterpriseServiceImpl` 等符号不存在。补齐生产代码后再次运行，编译失败提示 `com.alibaba.excel.annotation` 包不存在。

**根因：** 第一类失败是预期 RED，企业管理分层尚未实现；第二类失败是项目当前 Excel 依赖已使用 Fesod 包名，VO 注解不能沿用旧 EasyExcel 的 `com.alibaba.excel.annotation`。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现企业编号、统一社会信用代码唯一性校验、删除前关联校验、企业空间要素同步。VO Excel 注解统一使用 `org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated` 和 `org.apache.fesod.sheet.annotation.ExcelProperty`。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

## 2026-06-12 企业排口 CRUD 与 Mapstruct 测试上下文

**现象：** 企业排口服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEnterpriseOutfall`、`GisEnterpriseOutfallBo`、`GisEnterpriseOutfallMapper`、`GisEnterpriseOutfallServiceImpl` 等符号不存在。补齐生产代码后，单测单独运行可以通过，但与企业、空间要素服务测试连续运行时会出现 `MapstructUtils` 找不到 converter 或 mapper 的顺序依赖问题。

**根因：** 第一类失败是预期 RED，排口管理分层尚未实现；第二类失败来自 `MapstructUtils` 内部静态持有 `Converter`，多个最小 Spring 测试上下文顺序执行时，后启动的上下文如果只注册本测试用到的 Mapstruct mapper，会覆盖静态 converter，导致其他 GIS 对象转换缺少对应 mapper。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业排口 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现排口编号唯一性校验、所属企业存在校验、排口空间要素同步。所有当前 GIS 服务最小 Spring 测试上下文统一注册企业、排口、空间要素三组 Mapstruct mapper，避免静态 converter 的测试顺序依赖。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseOutfall.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseOutfallBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseOutfallVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseOutfallMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`
