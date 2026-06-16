# GIS Phase 1 Monitor Device Bind Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成 GIS 一期第 3 步监测设备与设备绑定后端闭环。

**Architecture:** 沿用 `ruoyi-gis` 现有单表 CRUD 分层，新增设备档案和设备绑定两组 Entity/BO/VO/Mapper/Service/Controller。设备删除和企业删除通过绑定 Mapper 做有效绑定保护，绑定解除保留历史记录并更新状态。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、RuoYi common modules、JUnit 5、Mockito、MySQL DDL。

---

## 总进度

状态：✅ 已完成

- ✅ 新增第 3 步 SQL。
- ✅ 新增监测设备和设备绑定枚举。
- ✅ 新增监测设备后端 CRUD。
- ✅ 新增设备绑定后端接口与解除绑定逻辑。
- ✅ 强化设备删除和企业删除保护。
- ✅ 补齐服务测试、枚举策略测试和 SQL 策略检查。
- ✅ 更新 GIS 复盘文档和技能进度。

## 文件结构

- `script/sql/gis.sql`：追加 `gis_monitor_device`、`gis_device_bind` 建表语句。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/`：新增设备类型、协议类型、健康状态、绑定对象类型、绑定状态枚举。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorDevice.java`：监测设备实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceBo.java`：监测设备入参。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`：监测设备返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`：监测设备 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDeviceService.java`：监测设备服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`：监测设备业务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`：监测设备接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceBind.java`：设备绑定实体。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceBindBo.java`：设备绑定入参。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceBindVo.java`：设备绑定返回对象。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java`：设备绑定 Mapper。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceBindService.java`：设备绑定服务接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`：设备绑定业务实现。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`：设备绑定接口。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`：企业删除保护追加企业设备绑定校验。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/`：补充枚举和服务测试。

## 任务清单

### Task 1：测试先行

- ✅ 新增 `GisMonitorDeviceServiceImplTest`，覆盖设备编号唯一、设备枚举、经纬度成对、存在启用绑定禁止删除设备。
- ✅ 新增 `GisDeviceBindServiceImplTest`，覆盖重复有效绑定禁止新增、默认绑定时间、解除绑定更新状态和解绑时间。
- ✅ 更新 `GisEnumTypePolicyTest`，断言第 3 步新增枚举满足 `getCode` / `getInfo` 契约。
- ✅ 运行目标测试并确认因生产代码缺失而失败。

### Task 2：SQL、枚举和分层代码

- ✅ 在 `script/sql/gis.sql` 追加两张表和索引。
- ✅ 新增 5 个设备相关枚举。
- ✅ 新增监测设备 Entity、BO、VO、Mapper、Service、Controller。
- ✅ 新增设备绑定 Entity、BO、VO、Mapper、Service、Controller。

### Task 3：业务规则与删除保护

- ✅ 监测设备保存前校验编号、名称、枚举和坐标。
- ✅ 监测设备删除前校验是否存在启用绑定。
- ✅ 设备绑定保存前校验设备、对象类型、对象 ID、绑定状态和重复有效绑定。
- ✅ 解除绑定时批量更新 `bind_status = UNBOUND` 和 `unbind_time`。
- ✅ 企业删除前追加企业类型启用绑定校验。

### Task 4：验证与复盘

- ✅ 运行目标服务测试。
- ✅ 运行 GIS 主模块编译。
- ✅ 运行 `git diff --check` 和 SQL `decimal` 检查。
- ✅ 更新 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`。
- ✅ 更新 `.codex/skills/gis/SKILL.md`。
