## 2026-06-12 企业管理 CRUD 与空间要素同步

**现象：** 企业服务测试按 TDD 写入后，首次运行在 `testCompile` 阶段失败，提示 `GisEnterprise`、`GisEnterpriseBo`、`GisEnterpriseMapper`、`GisEnterpriseServiceImpl` 等符号不存在。补齐生产代码后再次运行，编译失败提示 `com.alibaba.excel.annotation` 包不存在。

**根因：** 第一类失败是预期 RED，企业管理分层尚未实现；第二类失败是项目当前 Excel 依赖已使用 Fesod 包名，VO 注解不能沿用旧 EasyExcel 的 `com.alibaba.excel.annotation`。

**解决方案：** 按生成器风格在 `ruoyi-gis` 新增企业 Entity/BO/VO/Mapper/Service/Controller，并在 Service 中实现企业编号、统一社会信用代码唯一性校验、删除前关联校验、企业空间要素同步。VO Excel 注解统一使用 `org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated` 和 `org.apache.fesod.sheet.annotation.ExcelProperty`。

**相关文件：** `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`、`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`、`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`
