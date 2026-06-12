# GIS 平台一期基础实施计划

> **给执行代理的要求：** 必须使用子技能 `superpowers:subagent-driven-development`（推荐）或 `superpowers:executing-plans` 按任务逐项实施本计划。步骤使用复选框（`- [ ]`）跟踪进度。

**目标：** 为已确认的 GIS 平台建设第一期后端基础：新增 `ruoyi-gis` 模块，并完成企业、排口、应急池、归档元数据、空间要素 CRUD/检索基础能力。

**架构：** 将 `ruoyi-gis` 作为独立 RuoYi Plus 业务模块接入 Maven 聚合与 `ruoyi-admin`。认证、角色、菜单权限、OSS、Excel、日志、MyBatis 工具和审计能力继续复用现有框架模块；GIS 代码只负责 GIS 业务表与业务校验。

**技术栈：** Java 21、Spring Boot 4.1、RuoYi-Vue-Plus、MyBatis-Plus、Mapstruct Plus、Sa-Token 权限、通过 `ExcelBuilder` 使用 EasyExcel/Fesod、JUnit 5、Mockito。

---

## 范围

这是完整平台规格 [docs/superpowers/specs/2026-06-12-gis-platform-design.md](/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/specs/2026-06-12-gis-platform-design.md) 的第一份实施计划。

本计划只实现基础切片：

- `ruoyi-gis` Maven 模块。
- 基础切片所需的 MySQL 表结构和菜单初始化 SQL。
- 企业 CRUD。
- 企业排口 CRUD。
- 应急池 CRUD。
- 企业资料归档元数据 CRUD。
- 用于地图加载和全局检索的空间要素写入/同步能力。

以下独立子系统应另写实施计划：

- 设备监测与数据采集。
- 预警处置与看板聚合。
- 管网/拓扑、河道和水利设施管理。
- 移动标注流程。
- 前端 Vue 页面和地图 UI。

## 文件结构

创建或修改以下文件：

- 修改 `pom.xml`：将 `ruoyi-gis` 加入依赖管理。
- 修改 `ruoyi-modules/pom.xml`：加入模块声明。
- 修改 `ruoyi-admin/pom.xml`：引入 `ruoyi-gis` 依赖。
- 创建 `ruoyi-modules/ruoyi-gis/pom.xml`：定义 GIS 模块依赖。
- 创建 `script/sql/gis.sql`：基础切片的 MySQL 表结构和菜单初始化 SQL。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/*.java`：实体类。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/*.java`：请求/查询 BO。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/*.java`：响应/导出 VO。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/*.java`：MyBatis Mapper。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/*.java`：Service 接口。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/*.java`：Service 实现。
- 创建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/*.java`：REST Controller。
- 创建 `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/*Test.java`：Service 测试。

## 命名规则

类名和表名必须严格使用：

- `GisEnterprise` -> `gis_enterprise`
- `GisEnterpriseOutfall` -> `gis_enterprise_outfall`
- `GisEmergencyPool` -> `gis_emergency_pool`
- `GisEnterpriseArchive` -> `gis_enterprise_archive`
- `GisSpatialFeature` -> `gis_spatial_feature`

权限前缀必须严格使用：

- `gis:enterprise:*`
- `gis:outfall:*`
- `gis:emergencyPool:*`
- `gis:archive:*`
- `gis:spatial:*`

状态值必须严格使用：

- 正常/启用：`"0"`
- 禁用：`"1"`
- 删除标志-存在：`"0"`
- 删除标志-已删除：`"1"`

---

### 任务 1：创建并接入 `ruoyi-gis`

**文件：**

- 修改：`pom.xml`
- 修改：`ruoyi-modules/pom.xml`
- 修改：`ruoyi-admin/pom.xml`
- 创建：`ruoyi-modules/ruoyi-gis/pom.xml`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/package-info.java`

- [ ] **步骤 1：验证模块当前不存在**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：失败，Maven 提示找不到项目 `ruoyi-modules/ruoyi-gis`。

- [ ] **步骤 2：在根 `pom.xml` 增加依赖管理**

在 `<dependencyManagement><dependencies>` 中靠近其他业务模块的位置加入：

```xml
            <!-- GIS业务模块 -->
            <dependency>
                <groupId>org.dromara</groupId>
                <artifactId>ruoyi-gis</artifactId>
                <version>${revision}</version>
            </dependency>
```

- [ ] **步骤 3：在 `ruoyi-modules/pom.xml` 注册模块**

在 `ruoyi-ai` 之后加入：

```xml
        <module>ruoyi-gis</module>
```

- [ ] **步骤 4：在 `ruoyi-admin/pom.xml` 增加依赖**

在 `ruoyi-workflow` 之后加入：

```xml
        <!-- GIS业务模块 -->
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-gis</artifactId>
        </dependency>
```

- [ ] **步骤 5：创建 `ruoyi-modules/ruoyi-gis/pom.xml`**

使用以下模块 POM：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <parent>
        <groupId>org.dromara</groupId>
        <artifactId>ruoyi-modules</artifactId>
        <version>${revision}</version>
    </parent>
    <modelVersion>4.0.0</modelVersion>

    <artifactId>ruoyi-gis</artifactId>

    <description>
        gis业务模块
    </description>

    <dependencies>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-core</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-doc</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-mybatis</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-log</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-excel</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-security</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-common-sensitive</artifactId>
        </dependency>
        <dependency>
            <groupId>org.dromara</groupId>
            <artifactId>ruoyi-system</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>
</project>
```

- [ ] **步骤 6：创建 `package-info.java`**

创建：

```java
/**
 * 管网 GIS 平台业务模块。
 */
package org.dromara.gis;
```

- [ ] **步骤 7：验证模块可以编译**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：构建成功。

- [ ] **步骤 8：提交**

```bash
git add pom.xml ruoyi-modules/pom.xml ruoyi-admin/pom.xml ruoyi-modules/ruoyi-gis/pom.xml ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/package-info.java
git commit -m "feat: add gis business module"
```

---

### 任务 2：新增基础表结构和菜单 SQL

**文件：**

- 创建：`script/sql/gis.sql`

- [ ] **步骤 1：先验证 SQL 文件尚不存在**

运行：

```bash
test -f script/sql/gis.sql
```

预期：失败，因为 `script/sql/gis.sql` 尚不存在。

- [ ] **步骤 2：创建 `script/sql/gis.sql` 并写入基础表**

创建文件并写入以下章节和表定义：

```sql
-- ----------------------------
-- 管网 GIS 平台一期基础表
-- ----------------------------

create table gis_enterprise (
    enterprise_id       bigint(20)      not null                   comment '企业ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_code     varchar(64)     not null                   comment '企业编号',
    enterprise_name     varchar(100)    not null                   comment '企业名称',
    credit_code         varchar(64)     default null               comment '统一社会信用代码',
    industry            varchar(100)    default null               comment '所属行业',
    region_name         varchar(100)    default null               comment '所属区域',
    address             varchar(255)    default null               comment '企业地址',
    legal_person        varchar(50)     default null               comment '法定代表人',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    email               varchar(100)    default null               comment '邮箱',
    drainage_license_no varchar(100)    default null               comment '排水许可编号',
    license_valid_from  date            default null               comment '排水许可有效期开始',
    license_valid_to    date            default null               comment '排水许可有效期结束',
    longitude           decimal(12,8)   default null               comment '中心点经度',
    latitude            decimal(12,8)   default null               comment '中心点纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    boundary_json       longtext                                    comment '企业边界GeoJSON',
    business_scope      varchar(1000)   default null               comment '经营范围',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (enterprise_id),
    unique key uk_gis_enterprise_code (enterprise_code),
    unique key uk_gis_enterprise_credit_code (credit_code),
    key idx_gis_enterprise_dept_id (dept_id),
    key idx_gis_enterprise_name (enterprise_name)
) engine=innodb comment = 'GIS企业信息表';

create table gis_enterprise_outfall (
    outfall_id          bigint(20)      not null                   comment '排口ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      not null                   comment '所属企业ID',
    outfall_code        varchar(64)     not null                   comment '排口编号',
    outfall_name        varchar(100)    not null                   comment '排口名称',
    outfall_type        varchar(30)     not null                   comment '排口类型',
    discharge_type      varchar(50)     default null               comment '排放类型',
    discharge_direction varchar(100)    default null               comment '排放去向',
    river_id            bigint(20)      default null               comment '接入河道ID',
    longitude           decimal(12,8)   default null               comment '经度',
    latitude            decimal(12,8)   default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    pipe_diameter       decimal(10,2)   default null               comment '管径',
    pipe_bottom_elevation decimal(10,3) default null               comment '管底高程',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    status              char(1)         default '0'                comment '状态（0正常 1停用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (outfall_id),
    unique key uk_gis_outfall_code (outfall_code),
    key idx_gis_outfall_dept_id (dept_id),
    key idx_gis_outfall_enterprise_id (enterprise_id),
    key idx_gis_outfall_type_status (outfall_type, status)
) engine=innodb comment = 'GIS企业排口表';

create table gis_emergency_pool (
    pool_id             bigint(20)      not null                   comment '应急池ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      default null               comment '所属企业ID',
    pool_code           varchar(64)     not null                   comment '应急池编号',
    pool_name           varchar(100)    not null                   comment '应急池名称',
    pool_type           varchar(30)     default 'enterprise'       comment '应急池类型',
    location_desc       varchar(255)    default null               comment '位置描述',
    longitude           decimal(12,8)   default null               comment '经度',
    latitude            decimal(12,8)   default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    total_capacity      decimal(12,2)   default null               comment '总容量',
    available_capacity  decimal(12,2)   default null               comment '可用容量',
    current_level       decimal(10,2)   default null               comment '当前液位',
    available_status    varchar(30)     default 'available'        comment '可用状态',
    build_time          date            default null               comment '建设时间',
    operation_unit      varchar(100)    default null               comment '运维单位',
    contact_person      varchar(50)     default null               comment '联系人',
    contact_phone       varchar(30)     default null               comment '联系电话',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (pool_id),
    unique key uk_gis_pool_code (pool_code),
    key idx_gis_pool_dept_id (dept_id),
    key idx_gis_pool_enterprise_id (enterprise_id),
    key idx_gis_pool_available_status (available_status)
) engine=innodb comment = 'GIS应急池表';

create table gis_enterprise_archive (
    archive_id          bigint(20)      not null                   comment '归档ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      not null                   comment '所属企业ID',
    target_type         varchar(40)     not null                   comment '关联对象类型',
    target_id           bigint(20)      default null               comment '关联对象ID',
    archive_category    varchar(60)     not null                   comment '归档目录类型',
    archive_name        varchar(200)    not null                   comment '资料名称',
    oss_id              bigint(20)      not null                   comment 'OSS文件ID',
    version_no          int             default 1                  comment '版本号',
    visible_scope       varchar(30)     default 'enterprise'       comment '可见范围',
    status              char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (archive_id),
    key idx_gis_archive_enterprise_id (enterprise_id),
    key idx_gis_archive_target (target_type, target_id),
    key idx_gis_archive_oss_id (oss_id)
) engine=innodb comment = 'GIS企业资料归档表';

create table gis_spatial_feature (
    feature_id          bigint(20)      not null                   comment '空间要素ID',
    dept_id             bigint(20)      not null                   comment '所属组织/园区ID',
    enterprise_id       bigint(20)      default null               comment '所属企业ID',
    feature_type        varchar(40)     not null                   comment '要素类型',
    business_id         bigint(20)      not null                   comment '业务ID',
    feature_code        varchar(64)     default null               comment '要素编号',
    feature_name        varchar(100)    not null                   comment '要素名称',
    address             varchar(255)    default null               comment '地址',
    longitude           decimal(12,8)   default null               comment '经度',
    latitude            decimal(12,8)   default null               comment '纬度',
    coordinate_system   varchar(20)     default 'WGS84'            comment '坐标系',
    geometry_json       longtext                                    comment '空间几何GeoJSON',
    status              char(1)         default '0'                comment '状态',
    create_dept         bigint(20)      default null               comment '创建部门',
    create_by           bigint(20)      default null               comment '创建者',
    create_time         datetime                                   comment '创建时间',
    update_by           bigint(20)      default null               comment '更新者',
    update_time         datetime                                   comment '更新时间',
    del_flag            char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark              varchar(500)    default null               comment '备注',
    primary key (feature_id),
    unique key uk_gis_feature_business (feature_type, business_id),
    key idx_gis_feature_dept_id (dept_id),
    key idx_gis_feature_enterprise_id (enterprise_id),
    key idx_gis_feature_search (feature_type, feature_name),
    key idx_gis_feature_code (feature_code)
) engine=innodb comment = 'GIS统一空间要素表';
```

- [ ] **步骤 3：增加菜单初始化 SQL**

追加菜单初始化 SQL，使用避开现有种子数据范围的高位雪花风格 ID：

```sql
-- ----------------------------
-- GIS菜单权限
-- ----------------------------
insert into sys_menu values(1862400000000000000, '管网GIS', 0, 6, 'gis', null, '', 'N', 'Y', 'M', '0', '0', '', 'map', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网GIS平台目录');
insert into sys_menu values(1862400000000000100, '企业管理', 1862400000000000000, 1, 'enterprise', 'gis/enterprise/index', '', 'N', 'Y', 'C', '0', '0', 'gis:enterprise:list', 'building', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '企业管理菜单');
insert into sys_menu values(1862400000000000200, '排口管理', 1862400000000000000, 2, 'outfall', 'gis/outfall/index', '', 'N', 'Y', 'C', '0', '0', 'gis:outfall:list', 'location', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '排口管理菜单');
insert into sys_menu values(1862400000000000300, '应急池管理', 1862400000000000000, 3, 'emergencyPool', 'gis/emergencyPool/index', '', 'N', 'Y', 'C', '0', '0', 'gis:emergencyPool:list', 'component', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '应急池管理菜单');
insert into sys_menu values(1862400000000000400, '资料归档', 1862400000000000000, 4, 'archive', 'gis/archive/index', '', 'N', 'Y', 'C', '0', '0', 'gis:archive:list', 'documentation', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '资料归档菜单');

insert into sys_menu values(1862400000000000101, '企业查询', 1862400000000000100, 1, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000102, '企业新增', 1862400000000000100, 2, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:add', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000103, '企业修改', 1862400000000000100, 3, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:edit', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000104, '企业删除', 1862400000000000100, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1862400000000000105, '企业导出', 1862400000000000100, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:enterprise:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

- [ ] **步骤 4：验证表和菜单标识已写入**

运行：

```bash
rg "create table gis_enterprise|create table gis_spatial_feature|gis:enterprise:list|gis:archive:list" script/sql/gis.sql
```

预期：四个匹配项都能输出。

- [ ] **步骤 5：提交**

```bash
git add script/sql/gis.sql
git commit -m "feat: add gis foundation schema"
```

---

### 任务 3：实现空间要素写入/更新服务

**文件：**

- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisSpatialFeature.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisSpatialFeatureBo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisSpatialFeatureVo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisSpatialFeatureMapper.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java`

- [ ] **步骤 1：先写失败测试**

创建 `GisSpatialFeatureServiceImplTest`，包含以下测试：

```java
package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisSpatialFeature;
import org.dromara.gis.domain.bo.GisSpatialFeatureBo;
import org.dromara.gis.mapper.GisSpatialFeatureMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GisSpatialFeatureServiceImplTest {

    @Mock
    private GisSpatialFeatureMapper spatialFeatureMapper;

    @InjectMocks
    private GisSpatialFeatureServiceImpl spatialFeatureService;

    @Test
    void upsertByBusinessReplacesExistingFeature() {
        GisSpatialFeature existing = new GisSpatialFeature();
        existing.setFeatureId(100L);
        when(spatialFeatureMapper.selectByBusiness("enterprise", 1L)).thenReturn(existing);
        when(spatialFeatureMapper.updateById(any(GisSpatialFeature.class))).thenReturn(1);

        GisSpatialFeatureBo bo = featureBo();

        Boolean result = spatialFeatureService.upsertByBusiness(bo);

        assertThat(result).isTrue();
        verify(spatialFeatureMapper).updateById(argThat(feature ->
            feature.getFeatureId().equals(100L)
                && feature.getFeatureName().equals("测试企业")
                && feature.getLongitude().compareTo(new BigDecimal("120.10000000")) == 0
        ));
        verify(spatialFeatureMapper, never()).insert(any());
    }

    @Test
    void upsertByBusinessInsertsMissingFeature() {
        when(spatialFeatureMapper.selectByBusiness("enterprise", 1L)).thenReturn(null);
        when(spatialFeatureMapper.insert(any(GisSpatialFeature.class))).thenReturn(1);

        Boolean result = spatialFeatureService.upsertByBusiness(featureBo());

        assertThat(result).isTrue();
        verify(spatialFeatureMapper).insert(argThat(feature ->
            feature.getFeatureType().equals("enterprise")
                && feature.getBusinessId().equals(1L)
                && feature.getDeptId().equals(10L)
        ));
        verify(spatialFeatureMapper, never()).updateById(any());
    }

    private GisSpatialFeatureBo featureBo() {
        GisSpatialFeatureBo bo = new GisSpatialFeatureBo();
        bo.setDeptId(10L);
        bo.setEnterpriseId(1L);
        bo.setFeatureType("enterprise");
        bo.setBusinessId(1L);
        bo.setFeatureCode("ENT-001");
        bo.setFeatureName("测试企业");
        bo.setAddress("测试地址");
        bo.setLongitude(new BigDecimal("120.10000000"));
        bo.setLatitude(new BigDecimal("30.20000000"));
        bo.setCoordinateSystem("WGS84");
        bo.setGeometryJson("{\"type\":\"Point\",\"coordinates\":[120.1,30.2]}");
        bo.setStatus("0");
        return bo;
    }
}
```

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisSpatialFeatureServiceImplTest test
```

预期：失败，因为 GIS 空间要素相关类尚不存在。

- [ ] **步骤 3：实现空间要素 Entity、BO、VO、Mapper 和 Service**

创建生产代码类，并暴露以下字段/API：

```java
// GisSpatialFeature entity fields
private Long featureId;
private Long deptId;
private Long enterpriseId;
private String featureType;
private Long businessId;
private String featureCode;
private String featureName;
private String address;
private BigDecimal longitude;
private BigDecimal latitude;
private String coordinateSystem;
private String geometryJson;
private String status;
@TableLogic
private String delFlag;
private String remark;
```

```java
public interface GisSpatialFeatureMapper extends BaseMapperPlus<GisSpatialFeature, GisSpatialFeatureVo> {
    default GisSpatialFeature selectByBusiness(String featureType, Long businessId) {
        return this.lambda()
            .eq(GisSpatialFeature::getFeatureType, featureType)
            .eq(GisSpatialFeature::getBusinessId, businessId)
            .one();
    }
}
```

```java
public interface IGisSpatialFeatureService {
    Boolean upsertByBusiness(GisSpatialFeatureBo bo);
}
```

```java
@RequiredArgsConstructor
@Service
public class GisSpatialFeatureServiceImpl implements IGisSpatialFeatureService {

    private final GisSpatialFeatureMapper spatialFeatureMapper;

    @Override
    public Boolean upsertByBusiness(GisSpatialFeatureBo bo) {
        GisSpatialFeature feature = MapstructUtils.convert(bo, GisSpatialFeature.class);
        GisSpatialFeature existing = spatialFeatureMapper.selectByBusiness(bo.getFeatureType(), bo.getBusinessId());
        if (existing == null) {
            return spatialFeatureMapper.insert(feature) > 0;
        }
        feature.setFeatureId(existing.getFeatureId());
        return spatialFeatureMapper.updateById(feature) > 0;
    }
}
```

- [ ] **步骤 4：运行测试并确认通过**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisSpatialFeatureServiceImplTest test
```

预期：构建成功，2 个测试通过。

- [ ] **步骤 5：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisSpatialFeature.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisSpatialFeatureBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisSpatialFeatureVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisSpatialFeatureMapper.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImplTest.java
git commit -m "feat: add gis spatial feature service"
```

---

### 任务 4：实现企业 CRUD 与空间要素同步

**文件：**

- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java`

- [ ] **步骤 1：先写唯一性、空间同步和删除校验的失败测试**

创建 `GisEnterpriseServiceImplTest`，包含以下测试：

```java
@Test
void insertByBoRejectsDuplicateEnterpriseCode()
```

预期行为：当 `enterpriseMapper.existsByEnterpriseCode("ENT-001", null)` 返回 `true` 时，`insertByBo` 抛出 `ServiceException`，消息为 `企业编号已存在`。

```java
@Test
void insertByBoWritesSpatialFeatureAfterInsert()
```

预期行为：新增成功且 mapper 回填 `enterpriseId = 1L` 后，service 调用 `spatialFeatureService.upsertByBusiness(...)`，其中 `featureType = "enterprise"`、`businessId = 1L`、`featureCode = enterpriseCode`、`featureName = enterpriseName`。

```java
@Test
void deleteWithValidByIdsRejectsAssociatedEnterprise()
```

预期行为：当 mapper 的 `countAssociations(1L)` 返回 `1L` 时，删除 ID `1L` 抛出 `ServiceException`，消息为 `企业存在关联数据，不允许删除`。

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseServiceImplTest test
```

预期：失败，因为企业相关类尚不存在。

- [ ] **步骤 3：实现企业相关类**

实现以下 service 方法：

```java
GisEnterpriseVo queryById(Long enterpriseId);
PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery);
List<GisEnterpriseVo> queryList(GisEnterpriseBo bo);
Boolean insertByBo(GisEnterpriseBo bo);
Boolean updateByBo(GisEnterpriseBo bo);
Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
```

Mapper 必须暴露：

```java
default boolean existsByEnterpriseCode(String enterpriseCode, Long enterpriseId) {
    return this.lambda()
        .eq(GisEnterprise::getEnterpriseCode, enterpriseCode)
        .ne(enterpriseId != null, GisEnterprise::getEnterpriseId, enterpriseId)
        .exists();
}

default boolean existsByCreditCode(String creditCode, Long enterpriseId) {
    return this.lambda()
        .eqIfText(GisEnterprise::getCreditCode, creditCode)
        .ne(enterpriseId != null, GisEnterprise::getEnterpriseId, enterpriseId)
        .exists();
}

default long countAssociations(Long enterpriseId) {
    return 0L;
}
```

`countAssociations` 是第一阶段占位钩子。任务 5 和任务 6 中，需要在 service 中通过注入的 mapper 统计排口和应急池关联，替换这里返回 `0L` 的临时实现。

Controller 路径和方法：

```java
@RequestMapping("/gis/enterprise")
@SaCheckPermission("gis:enterprise:list")
@GetMapping("/list")
@SaCheckPermission("gis:enterprise:export")
@PostMapping("/export")
@SaCheckPermission("gis:enterprise:query")
@GetMapping("/{enterpriseId}")
@SaCheckPermission("gis:enterprise:add")
@PostMapping
@SaCheckPermission("gis:enterprise:edit")
@PutMapping
@SaCheckPermission("gis:enterprise:remove")
@DeleteMapping("/{enterpriseIds}")
```

- [ ] **步骤 4：运行企业测试**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseServiceImplTest test
```

预期：构建成功。

- [ ] **步骤 5：运行 GIS 模块编译**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：构建成功。

- [ ] **步骤 6：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterprise.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseMapper.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseServiceImplTest.java
git commit -m "feat: add gis enterprise management"
```

---

### 任务 5：实现企业排口 CRUD

**文件：**

- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseOutfall.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseOutfallBo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseOutfallVo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseOutfallMapper.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseOutfallService.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImpl.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseOutfallController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImplTest.java`

- [ ] **步骤 1：先写失败测试**

创建以下测试：

```java
@Test
void insertByBoRejectsDuplicateOutfallCode()
```

预期：编号重复时抛出 `ServiceException("排口编号已存在")`。

```java
@Test
void insertByBoRejectsMissingEnterprise()
```

预期：所属企业不存在时抛出 `ServiceException("所属企业不存在")`。

```java
@Test
void insertByBoWritesSpatialFeature()
```

预期：service 写入/更新空间要素，`featureType = "outfall"` 且 `businessId = outfallId`。

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseOutfallServiceImplTest test
```

预期：失败，因为排口相关类尚不存在。

- [ ] **步骤 3：实现排口相关类**

使用与任务 4 一致的标准 CRUD 方法。Controller 路径为：

```java
@RequestMapping("/gis/outfall")
```

权限为：

```java
gis:outfall:list
gis:outfall:export
gis:outfall:query
gis:outfall:add
gis:outfall:edit
gis:outfall:remove
```

Mapper 必须暴露：

```java
default boolean existsByOutfallCode(String outfallCode, Long outfallId) {
    return this.lambda()
        .eq(GisEnterpriseOutfall::getOutfallCode, outfallCode)
        .ne(outfallId != null, GisEnterpriseOutfall::getOutfallId, outfallId)
        .exists();
}

default long countByEnterpriseId(Long enterpriseId) {
    return this.lambda()
        .eq(GisEnterpriseOutfall::getEnterpriseId, enterpriseId)
        .count();
}
```

- [ ] **步骤 4：更新企业删除校验**

将 `GisEnterpriseOutfallMapper` 注入 `GisEnterpriseServiceImpl`，当 `countByEnterpriseId(id) > 0` 时拒绝删除企业。

- [ ] **步骤 5：运行测试**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseOutfallServiceImplTest,GisEnterpriseServiceImplTest test
```

预期：构建成功。

- [ ] **步骤 6：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseOutfallServiceImplTest.java
git commit -m "feat: add gis outfall management"
```

---

### 任务 6：实现应急池 CRUD

**文件：**

- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEmergencyPool.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEmergencyPoolBo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEmergencyPoolVo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEmergencyPoolService.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImpl.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEmergencyPoolController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java`

- [ ] **步骤 1：先写失败测试**

创建以下测试：

```java
@Test
void insertByBoRejectsDuplicatePoolCode()
```

预期：编号重复时抛出 `ServiceException("应急池编号已存在")`。

```java
@Test
void insertByBoRejectsMissingEnterpriseWhenEnterpriseIdIsPresent()
```

预期：所属企业不存在时抛出 `ServiceException("所属企业不存在")`。

```java
@Test
void insertByBoAllowsPublicPoolWithoutEnterprise()
```

预期：`enterpriseId = null` 且 `poolType = "public"` 时可以新增公共应急池。

```java
@Test
void insertByBoWritesSpatialFeature()
```

预期：空间要素被写入/更新，`featureType = "emergency_pool"`。

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEmergencyPoolServiceImplTest test
```

预期：失败，因为应急池相关类尚不存在。

- [ ] **步骤 3：实现应急池相关类**

使用与任务 4 一致的标准 CRUD 方法。Controller 路径为：

```java
@RequestMapping("/gis/emergencyPool")
```

权限为：

```java
gis:emergencyPool:list
gis:emergencyPool:export
gis:emergencyPool:query
gis:emergencyPool:add
gis:emergencyPool:edit
gis:emergencyPool:remove
```

Mapper 必须暴露：

```java
default boolean existsByPoolCode(String poolCode, Long poolId) {
    return this.lambda()
        .eq(GisEmergencyPool::getPoolCode, poolCode)
        .ne(poolId != null, GisEmergencyPool::getPoolId, poolId)
        .exists();
}

default long countByEnterpriseId(Long enterpriseId) {
    return this.lambda()
        .eq(GisEmergencyPool::getEnterpriseId, enterpriseId)
        .count();
}
```

- [ ] **步骤 4：更新企业删除校验**

将 `GisEmergencyPoolMapper` 注入 `GisEnterpriseServiceImpl`，当 `countByEnterpriseId(id) > 0` 时拒绝删除企业。

- [ ] **步骤 5：运行测试**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEmergencyPoolServiceImplTest,GisEnterpriseServiceImplTest test
```

预期：构建成功。

- [ ] **步骤 6：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEmergencyPoolServiceImplTest.java
git commit -m "feat: add gis emergency pool management"
```

---

### 任务 7：实现企业资料归档元数据 CRUD

**文件：**

- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisEnterpriseArchive.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisEnterpriseArchiveBo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisEnterpriseArchiveVo.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEnterpriseArchiveMapper.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisEnterpriseArchiveService.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImpl.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseArchiveController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisEnterpriseServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImplTest.java`

- [ ] **步骤 1：先写失败测试**

创建以下测试：

```java
@Test
void insertByBoRejectsMissingEnterprise()
```

预期：所属企业不存在时抛出 `ServiceException("所属企业不存在")`。

```java
@Test
void insertByBoIncrementsVersionForSameEnterpriseTargetAndName()
```

预期：当 mapper 返回最新版本号 `2` 时，新归档版本号为 `3`。

```java
@Test
void deleteWithValidByIdsUsesLogicalDelete()
```

预期：service 调用 mapper 的 `deleteByIds(ids)` 并返回 true；不调用 OSS 删除。

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseArchiveServiceImplTest test
```

预期：失败，因为归档相关类尚不存在。

- [ ] **步骤 3：实现归档相关类**

使用与任务 4 一致的标准 CRUD 方法。Controller 路径为：

```java
@RequestMapping("/gis/archive")
```

权限为：

```java
gis:archive:list
gis:archive:export
gis:archive:query
gis:archive:add
gis:archive:edit
gis:archive:remove
```

Mapper 必须暴露：

```java
default Integer selectLatestVersion(Long enterpriseId, String targetType, Long targetId, String archiveName) {
    GisEnterpriseArchive latest = this.lambda()
        .eq(GisEnterpriseArchive::getEnterpriseId, enterpriseId)
        .eq(GisEnterpriseArchive::getTargetType, targetType)
        .eq(targetId != null, GisEnterpriseArchive::getTargetId, targetId)
        .eq(GisEnterpriseArchive::getArchiveName, archiveName)
        .orderByDesc(GisEnterpriseArchive::getVersionNo)
        .last("limit 1")
        .one();
    return latest == null ? 0 : latest.getVersionNo();
}

default long countByEnterpriseId(Long enterpriseId) {
    return this.lambda()
        .eq(GisEnterpriseArchive::getEnterpriseId, enterpriseId)
        .count();
}
```

- [ ] **步骤 4：更新企业删除校验**

将 `GisEnterpriseArchiveMapper` 注入 `GisEnterpriseServiceImpl`，当 `countByEnterpriseId(id) > 0` 时拒绝删除企业。

- [ ] **步骤 5：运行测试**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisEnterpriseArchiveServiceImplTest,GisEnterpriseServiceImplTest test
```

预期：构建成功。

- [ ] **步骤 6：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisEnterpriseArchiveServiceImplTest.java
git commit -m "feat: add gis archive metadata management"
```

---

### 任务 8：新增地图要素和全局检索接口

**文件：**

- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisSpatialFeatureService.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisSpatialFeatureServiceImpl.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- 创建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisSearchController.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureQueryTest.java`

- [ ] **步骤 1：先写失败测试**

创建以下测试：

```java
@Test
void queryMapFeaturesFiltersByTypeAndStatus()
```

预期：service 将 `featureType` 和 `status` 传入 mapper 查询，并返回匹配的 VO 列表。

```java
@Test
void globalSearchRejectsBlankKeyword()
```

预期：空关键词直接返回空列表，不访问 mapper。

```java
@Test
void globalSearchUsesNameCodeAndAddress()
```

预期：关键词 `ENT` 同时检索 `featureName`、`featureCode` 和 `address`。

- [ ] **步骤 2：运行测试并确认失败**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisSpatialFeatureQueryTest test
```

预期：失败，因为查询方法尚不存在。

- [ ] **步骤 3：增加 service 查询方法**

新增：

```java
List<GisSpatialFeatureVo> queryMapFeatures(GisSpatialFeatureBo bo);
List<GisSpatialFeatureVo> globalSearch(String keyword);
```

实现规则：

- `queryMapFeatures` 按 `featureType`、`deptId`、`enterpriseId` 和 `status` 过滤。
- `globalSearch` 在关键词为空时返回 `List.of()`。
- `globalSearch` 对 `featureName`、`featureCode` 和 `address` 做 `like` 检索。
- 先按 `featureType` 排序，再按 `featureName` 排序。

- [ ] **步骤 4：增加 Controller**

创建 `GisMapController`：

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/map")
public class GisMapController extends BaseController {

    private final IGisSpatialFeatureService spatialFeatureService;

    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/features")
    public R<List<GisSpatialFeatureVo>> features(GisSpatialFeatureBo bo) {
        return R.ok(spatialFeatureService.queryMapFeatures(bo));
    }
}
```

创建 `GisSearchController`：

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/search")
public class GisSearchController extends BaseController {

    private final IGisSpatialFeatureService spatialFeatureService;

    @SaCheckPermission("gis:spatial:list")
    @GetMapping("/global")
    public R<List<GisSpatialFeatureVo>> global(@RequestParam String keyword) {
        return R.ok(spatialFeatureService.globalSearch(keyword));
    }
}
```

- [ ] **步骤 5：运行测试和编译**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisSpatialFeatureQueryTest test
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：两个命令都构建成功。

- [ ] **步骤 6：提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisSpatialFeatureQueryTest.java
git commit -m "feat: add gis map feature search endpoints"
```

---

### 任务 9：最终验证与开发复盘记录

**文件：**

- 修改：`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- 修改：`.codex/skills/gis/SKILL.md`

- [ ] **步骤 1：运行目标测试**

运行：

```bash
mvn -pl ruoyi-modules/ruoyi-gis test
```

预期：构建成功。

- [ ] **步骤 2：通过 admin 运行集成编译**

运行：

```bash
mvn -pl ruoyi-admin -am -DskipTests compile
```

预期：构建成功，并且 reactor 中包含 `ruoyi-gis`。

- [ ] **步骤 3：检查 diff**

运行：

```bash
git diff --stat
git diff --name-only
```

预期：只包含 GIS 模块、`pom.xml`、SQL、测试和 GIS skill 复盘记录相关改动。

- [ ] **步骤 4：更新 GIS 问题复盘记录**

按四段式格式向 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` 追加一条记录：

```markdown
## GIS 一期基础模块落地复盘

**现象**：完整 GIS 平台需求覆盖多个独立子系统，直接一次性实现会导致模块边界、权限模型和验证范围失控。

**根因**：企业、排口、应急池、资料归档、空间索引、设备、预警、看板虽然同属 GIS 平台，但依赖关系不同，适合按可验证闭环分期交付。

**解决方案**：先落地 `ruoyi-gis` 模块、核心业务表、企业/排口/应急池/归档 CRUD 和统一空间索引，再在独立计划中实现设备监测、预警看板、管网拓扑和移动标注。

**相关文件**：`ruoyi-modules/ruoyi-gis/`、`script/sql/gis.sql`、`docs/superpowers/specs/2026-06-12-gis-platform-design.md`
```

- [ ] **步骤 5：更新 GIS skill 进度**

在 `.codex/skills/gis/SKILL.md` 中，将 `## 当前进度` 更新为：

```markdown
- 已完成管网 GIS 平台完整设计规格，并拆分一期后端基础实施计划。
- 一期后端基础范围：`ruoyi-gis` 模块、GIS 基础表、企业/排口/应急池/归档 CRUD、统一空间索引、地图要素与全局检索接口。
```

将 `## 已知问题` 更新为：

```markdown
- 完整平台仍需后续独立计划覆盖设备监测、预警看板、管网拓扑、移动标注和前端 GIS 页面。
- 坐标系转换、真实设备协议、远程控制二次验证需在对应子系统实施前再次细化。
```

- [ ] **步骤 6：提交复盘记录**

```bash
git add .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs: record gis foundation implementation review"
```

---

## 自检

本计划覆盖的规格范围：

- 已覆盖：`ruoyi-gis` 模块、权限前缀、`gis_` 表前缀、企业/排口/应急池/归档 CRUD、仅保存元数据的 OSS 归档模型、空间索引、地图要素接口、全局检索接口、service 层校验、Maven 接入、MySQL 表结构、菜单权限。
- 按设计延期到独立计划：设备监测、预警看板、管网拓扑、移动标注流程、前端页面、真实地图渲染、异步导入导出批次、数据质量报告。

占位扫描：

- 本计划没有未解决的 `TBD`、`TODO` 或未指定路径。
- 延期工作已经明确排除在本计划范围之外，并命名为后续独立计划。

类型一致性：

- Entity、BO、VO、Mapper、Service 和 Controller 名称统一使用 `GisEnterprise`、`GisEnterpriseOutfall`、`GisEmergencyPool`、`GisEnterpriseArchive` 和 `GisSpatialFeature`。
- 本计划中的要素类型常量为字符串值：`enterprise`、`outfall`、`emergency_pool`。
- 权限前缀与已确认设计一致。
