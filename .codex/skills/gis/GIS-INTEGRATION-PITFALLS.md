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

## 2026-06-12 应急池 CRUD 与 Mapstruct Plus 编译缓存

**现象：** 应急池服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEmergencyPool`、`GisEmergencyPoolBo`、`GisEmergencyPoolMapper`、`GisEmergencyPoolServiceImpl` 等符号不存在。补齐生产代码后，沙箱内 Maven 编译失败，提示 `java.io.FileNotFoundException: /Users/ahao/.msp/incrementMark (Operation not permitted)`。

**根因：** 第一类失败是预期 RED，应急池管理分层尚未实现；第二类失败来自 Mapstruct Plus 编译期增量缓存会写入用户目录 `~/.msp`，当前工作区沙箱只允许写项目目录和临时目录，因此需要在允许访问用户目录的环境中运行 Maven 验证。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增应急池 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现应急池编号唯一性校验、企业应急池所属企业存在校验、公共应急池无企业新增、应急池空间要素同步。企业删除校验注入 `GisEmergencyPoolMapper` 并纳入应急池关联统计。验证命令在沙箱外运行，确认目标测试和模块编译通过。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`

## 2026-06-12 企业资料归档元数据 CRUD 与版本号规则

**现象：** 企业资料归档服务测试按 TDD 写入后，首次在 `testCompile` 阶段失败，提示 `GisEnterpriseArchive`、`GisEnterpriseArchiveBo`、`GisEnterpriseArchiveMapper`、`GisEnterpriseArchiveServiceImpl` 等符号不存在。补齐生产代码后，沙箱内 Maven 编译再次触发 `java.io.FileNotFoundException: /Users/ahao/.msp/incrementMark (Operation not permitted)`。

**根因：** 第一类失败是预期 RED，归档元数据分层尚未实现；第二类失败仍来自 Mapstruct Plus 编译期增量缓存写入用户目录 `~/.msp`，当前沙箱不允许写该路径。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业资料归档 Entity/BO/VO/Mapper/Service/Controller。归档新增时校验所属企业存在，通过 `GisEnterpriseArchiveMapper.selectLatestVersion(...)` 按企业、关联对象类型、关联对象 ID、资料名称获取最新版本号并自增；删除仅删除归档元数据，不删除 OSS 文件。企业删除校验注入 `GisEnterpriseArchiveMapper` 并纳入归档关联统计。验证命令在沙箱外运行，确认归档服务和企业服务目标测试通过。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseArchive.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseArchiveBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseArchiveVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseArchiveMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseArchiveController.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImplTest.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`
