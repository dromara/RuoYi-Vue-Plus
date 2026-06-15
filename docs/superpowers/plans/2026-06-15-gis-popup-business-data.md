# GIS 弹窗业务数据维护 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**目标：** 完成 GIS 弹窗业务数据配置维护，支持配置树上下级关系，并支持显式维护业务对象上下游拓扑。

**架构：** 新增 `gis_popup_config` 保存弹窗配置层级，新增 `gis_topology_edge` 保存上下游拓扑边。标准 CRUD 服务负责维护和校验；`GisPopupController` 暴露弹窗懒加载接口；`GisMapDisplayServiceImpl` 继续作为弹窗摘要聚合服务，只拼装 lazyUrl。

**技术栈：** Java 21/25 project、Spring Boot、RuoYi-Vue-Plus、MyBatis-Plus、Mapstruct Plus、JUnit 5、Mockito。

---

## 范围检查

已确认的 spec 包含两项相关能力：弹窗配置层级和业务拓扑边。两者分别由独立服务实现和测试，最后在现有弹窗模块中接入。它们共同服务 GIS 弹窗详情模块，作为一个后端切片交付。

## 文件结构

- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPopupConfig.java`：`gis_popup_config` 实体。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisTopologyEdge.java`：`gis_topology_edge` 实体。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPopupConfigBo.java`：弹窗配置查询和写入 BO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisTopologyEdgeBo.java`：拓扑边查询和写入 BO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPopupConfigVo.java`：弹窗配置树 VO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyEdgeVo.java`：拓扑边列表、详情、导出 VO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyNodeVo.java`：弹窗拓扑节点 VO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisTopologyDetailVo.java`：当前节点、上游、下游聚合响应 VO。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPopupDisplayTypeEnum.java`：弹窗展示类型枚举。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPopupDataSourceEnum.java`：弹窗数据来源枚举。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisTopologyRelationTypeEnum.java`：拓扑关系类型枚举。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPopupConfigMapper.java`：弹窗配置 Mapper 和树辅助查询。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisTopologyEdgeMapper.java`：拓扑边 Mapper 和唯一性辅助查询。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPopupConfigService.java`：弹窗配置服务接口。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java`：拓扑边服务接口。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPopupConfigServiceImpl.java`：弹窗配置 CRUD、树构建、父子校验。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java`：拓扑边 CRUD、关系校验、弹窗拓扑查询。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupConfigController.java`：弹窗配置维护接口。
- 新建 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java`：拓扑边维护接口。
- 修改 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java`：新增弹窗配置树和拓扑懒加载接口。
- 修改 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapDisplayService.java`：不新增维护方法，保持弹窗摘要接口稳定。
- 修改 `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`：调整业务数据和拓扑 tab 的 lazyUrl。
- 修改 `script/sql/gis.sql`：新增两张表并初始化弹窗配置数据。
- 修改 `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`：验证新的 lazyUrl。
- 新建 `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPopupConfigServiceImplTest.java`：弹窗配置服务测试。
- 新建 `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java`：拓扑边服务测试。
- 修改 `.codex/skills/gis/SKILL.md`：验证后更新进度和已知问题。
- 修改 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：验证后追加开发复盘。

## 任务 1：弹窗配置、拓扑和弹窗 tab 失败测试

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPopupConfigServiceImplTest.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`

- [ ] **步骤 1：新增弹窗配置树失败测试**

创建 `GisPopupConfigServiceImplTest`，加入以下测试方法和最小 Spring 配置。这些测试在任务 2 创建引用类后可以编译，第一轮提交保持红灯测试。

```java
@Test
void queryConfigTreeMergesCommonAndFeatureConfigThenSortsChildren() {
    GisPopupConfigVo commonRoot = config(1L, 0L, null, "common", "通用", 1);
    GisPopupConfigVo enterpriseRoot = config(2L, 0L, "enterprise", "enterprise", "企业", 2);
    GisPopupConfigVo childA = config(4L, 2L, "enterprise", "archives", "附件资料", 20);
    GisPopupConfigVo childB = config(3L, 2L, "enterprise", "basic", "基础信息", 10);
    when(popupConfigMapper.selectVoList(any(LambdaQueryWrapper.class)))
        .thenReturn(List.of(childA, enterpriseRoot, commonRoot, childB));

    List<GisPopupConfigVo> tree = service.queryConfigTree("enterprise");

    assertThat(tree).extracting(GisPopupConfigVo::getConfigCode)
        .containsExactly("common", "enterprise");
    assertThat(tree.get(1).getChildren())
        .extracting(GisPopupConfigVo::getConfigCode)
        .containsExactly("basic", "archives");
}

@Test
void updateRejectsSelfParent() {
    GisPopupConfigBo bo = new GisPopupConfigBo();
    bo.setConfigId(10L);
    bo.setParentId(10L);
    bo.setConfigCode("basic");
    bo.setConfigName("基础信息");

    assertThatThrownBy(() -> service.updateByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("父级配置不能选择自身");
}

@Test
void deleteRejectsConfigWithChildren() {
    when(popupConfigMapper.countByParentId(10L)).thenReturn(1L);

    assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(10L), true))
        .isInstanceOf(ServiceException.class)
        .hasMessage("存在子级配置，不能删除");
}
```

- [ ] **步骤 2：新增拓扑失败测试**

创建 `GisTopologyEdgeServiceImplTest`，加入以下用例。

```java
@Test
void queryPopupTopologyReturnsCurrentUpstreamsAndDownstreams() {
    GisSpatialFeature current = feature("outfall", 1L, "OUT-001", "一号排口");
    GisSpatialFeature upstream = feature("enterprise", 2L, "ENT-001", "上游企业");
    GisSpatialFeature downstream = feature("emergency_pool", 3L, "POOL-001", "下游应急池");
    when(spatialFeatureMapper.selectByBusiness("outfall", 1L)).thenReturn(current);
    when(topologyEdgeMapper.selectVoList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
        edge(11L, "enterprise", 2L, "outfall", 1L, "drainage"),
        edge(12L, "outfall", 1L, "emergency_pool", 3L, "emergency_link")
    ));
    when(spatialFeatureMapper.selectByBusiness("enterprise", 2L)).thenReturn(upstream);
    when(spatialFeatureMapper.selectByBusiness("emergency_pool", 3L)).thenReturn(downstream);

    GisTopologyDetailVo detail = service.queryPopupTopology("outfall", 1L);

    assertThat(detail.getCurrent().getFeatureName()).isEqualTo("一号排口");
    assertThat(detail.getUpstreams()).extracting(GisTopologyNodeVo::getFeatureName)
        .containsExactly("上游企业");
    assertThat(detail.getDownstreams()).extracting(GisTopologyNodeVo::getFeatureName)
        .containsExactly("下游应急池");
}

@Test
void insertRejectsSelfLoop() {
    GisTopologyEdgeBo bo = new GisTopologyEdgeBo();
    bo.setUpstreamFeatureType("outfall");
    bo.setUpstreamBusinessId(1L);
    bo.setDownstreamFeatureType("outfall");
    bo.setDownstreamBusinessId(1L);
    bo.setRelationType("drainage");

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("上下游对象不能相同");
}

@Test
void insertRejectsDuplicateRelation() {
    GisTopologyEdgeBo bo = validEdgeBo();
    when(topologyEdgeMapper.existsByRelation("enterprise", 2L, "outfall", 1L, "drainage", null))
        .thenReturn(true);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("上下游拓扑关系已存在");
}
```

- [ ] **步骤 3：新增弹窗 tab 懒加载 URL 断言**

在 `GisMapDisplayServiceImplTest` 新增以下测试。

```java
@Test
void queryPopupDetailProvidesBusinessDataAndTopologyLazyUrls() {
    GisEnterpriseOutfallVo outfall = new GisEnterpriseOutfallVo();
    outfall.setOutfallId(9L);
    outfall.setOutfallCode("OUT-009");
    outfall.setOutfallName("九号排口");
    outfall.setOutfallType("rain");
    outfall.setLongitude(118.8D);
    outfall.setLatitude(32.0D);
    outfall.setStatus("0");
    when(outfallMapper.selectVoById(9L)).thenReturn(outfall);

    GisPopupDetailVo detail = service.queryPopupDetail("outfall", 9L);

    assertThat(detail.getTabs())
        .filteredOn(tab -> "businessData".equals(tab.getTabKey()))
        .singleElement()
        .extracting(GisPopupTabVo::getLazyUrl)
        .isEqualTo("/gis/popup/config-tree?featureType=outfall");
    assertThat(detail.getTabs())
        .filteredOn(tab -> "topology".equals(tab.getTabKey()))
        .singleElement()
        .extracting(GisPopupTabVo::getLazyUrl)
        .isEqualTo("/gis/popup/outfall/9/topology");
}
```

- [ ] **步骤 4：运行目标测试并确认失败原因**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPopupConfigServiceImplTest,GisTopologyEdgeServiceImplTest,GisMapDisplayServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：FAIL，原因是生产类和 lazyUrl 行为尚未实现。

- [ ] **步骤 5：提交红灯测试**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPopupConfigServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java
git commit -m "test: 增加GIS弹窗配置和拓扑关系测试"
```

## 任务 2：SQL、枚举、Entity、BO、VO 和 Mapper

**文件：**
- 修改：`script/sql/gis.sql`
- 新建：文件结构中列出的 domain、bo、vo、enum、mapper 文件

- [ ] **步骤 1：新增 SQL 表和弹窗配置初始化数据**

在 `script/sql/gis.sql` 中将表结构追加到 `gis_map_legend` 后、基础数据插入前。

```sql
create table gis_popup_config (
    config_id          bigint(20)      not null                   comment '配置ID',
    parent_id          bigint(20)      default 0                  comment '父配置ID',
    tree_path          varchar(500)    default null               comment '树路径',
    config_code        varchar(64)     not null                   comment '配置编码',
    config_name        varchar(100)    not null                   comment '配置名称',
    feature_type       varchar(40)     default null               comment '适用要素类型',
    display_type       varchar(40)     not null                   comment '展示类型',
    data_source        varchar(40)     default 'static'           comment '数据来源类型',
    data_key           varchar(100)    default null               comment '数据键',
    lazy_url           varchar(255)    default null               comment '懒加载接口',
    default_visible    char(1)         default '1'                comment '是否默认显示（0否 1是）',
    sort_order         int             default 0                  comment '排序',
    status             char(1)         default '0'                comment '状态（0启用 1禁用）',
    create_dept        bigint(20)      default null               comment '创建部门',
    create_by          bigint(20)      default null               comment '创建者',
    create_time        datetime                                   comment '创建时间',
    update_by          bigint(20)      default null               comment '更新者',
    update_time        datetime                                   comment '更新时间',
    del_flag           char(1)         default '0'                comment '删除标志（0代表存在 1代表删除）',
    remark             varchar(500)    default null               comment '备注',
    primary key (config_id),
    unique key uk_gis_popup_config_code (feature_type, parent_id, config_code),
    key idx_gis_popup_config_parent_id (parent_id),
    key idx_gis_popup_config_feature_type (feature_type, status)
) engine=innodb comment = 'GIS弹窗配置表';

create table gis_topology_edge (
    edge_id                 bigint(20)      not null               comment '拓扑边ID',
    upstream_feature_type   varchar(40)     not null               comment '上游要素类型',
    upstream_business_id    bigint(20)      not null               comment '上游业务ID',
    downstream_feature_type varchar(40)     not null               comment '下游要素类型',
    downstream_business_id  bigint(20)      not null               comment '下游业务ID',
    relation_type           varchar(40)     not null               comment '关系类型',
    sort_order              int             default 0              comment '排序',
    status                  char(1)         default '0'            comment '状态（0启用 1禁用）',
    create_dept             bigint(20)      default null           comment '创建部门',
    create_by               bigint(20)      default null           comment '创建者',
    create_time             datetime                               comment '创建时间',
    update_by               bigint(20)      default null           comment '更新者',
    update_time             datetime                               comment '更新时间',
    del_flag                char(1)         default '0'            comment '删除标志（0代表存在 1代表删除）',
    remark                  varchar(500)    default null           comment '备注',
    primary key (edge_id),
    unique key uk_gis_topology_edge_relation (upstream_feature_type, upstream_business_id, downstream_feature_type, downstream_business_id, relation_type),
    key idx_gis_topology_edge_upstream (upstream_feature_type, upstream_business_id),
    key idx_gis_topology_edge_downstream (downstream_feature_type, downstream_business_id),
    key idx_gis_topology_edge_status (status)
) engine=innodb comment = 'GIS上下游拓扑边表';
```

在地图图层和图例初始化数据后追加以下弹窗配置初始化数据：

```sql
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003001, 0, '0', 'enterprise_popup', '企业弹窗', 'enterprise', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003002, 1862400000000003001, '0,1862400000000003001', 'basic', '基础信息', 'enterprise', 'group', 'basic_info', 'basic', null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '企业基础信息');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003010, 0, '0', 'outfall_popup', '排口弹窗', 'outfall', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口弹窗根配置');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003011, 1862400000000003010, '0,1862400000000003010', 'topology', '上下游拓扑', 'outfall', 'topology', 'lazy_url', 'topology', '/gis/popup/outfall/{businessId}/topology', '1', 30, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '排口上下游拓扑');
insert into gis_popup_config(config_id, parent_id, tree_path, config_code, config_name, feature_type, display_type, data_source, data_key, lazy_url, default_visible, sort_order, status, create_dept, create_by, create_time, update_by, update_time, del_flag, remark)
values(1862400000000003020, 0, '0', 'emergency_pool_popup', '应急池弹窗', 'emergency_pool', 'tab', 'static', null, null, '1', 1, '0', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '0', '应急池弹窗根配置');
```

- [ ] **步骤 2：新增枚举**

创建枚举类，使用中文 JavaDoc，并在业务代码中通过 `getCode()` 取值。

```java
@Getter
@AllArgsConstructor
public enum GisPopupDisplayTypeEnum {
    TAB("tab", "标签页"),
    GROUP("group", "分组"),
    FIELD("field", "字段"),
    LAZY_TABLE("lazy_table", "懒加载表格"),
    TOPOLOGY("topology", "上下游拓扑");

    private final String code;
    private final String info;
}
```

```java
@Getter
@AllArgsConstructor
public enum GisPopupDataSourceEnum {
    /**
     * 静态配置。
     */
    STATIC("static", "静态配置"),

    /**
     * 基础信息。
     */
    BASIC_INFO("basic_info", "基础信息"),

    /**
     * 懒加载接口。
     */
    LAZY_URL("lazy_url", "懒加载接口");

    /**
     * 数据来源编码。
     */
    private final String code;

    /**
     * 数据来源说明。
     */
    private final String info;
}
```

```java
@Getter
@AllArgsConstructor
public enum GisTopologyRelationTypeEnum {
    /**
     * 排水关系。
     */
    DRAINAGE("drainage", "排水关系"),

    /**
     * 溢流关系。
     */
    OVERFLOW("overflow", "溢流关系"),

    /**
     * 应急联动关系。
     */
    EMERGENCY_LINK("emergency_link", "应急联动关系");

    /**
     * 关系类型编码。
     */
    private final String code;

    /**
     * 关系类型说明。
     */
    private final String info;
}
```

- [ ] **步骤 3：新增 Entity、BO、VO 和 Mapper**

按现有 `GisEnterpriseOutfall` 结构创建文件。弹窗配置 Mapper 必须包含以下辅助方法：

```java
default long countByParentId(Long parentId) {
    return this.lambda().eq(GisPopupConfig::getParentId, parentId).count();
}

default boolean existsByConfigCode(String featureType, Long parentId, String configCode, Long configId) {
    return this.lambda()
        .eq(GisPopupConfig::getFeatureType, featureType)
        .eq(GisPopupConfig::getParentId, parentId)
        .eq(GisPopupConfig::getConfigCode, configCode)
        .ne(configId != null, GisPopupConfig::getConfigId, configId)
        .exists();
}
```

拓扑边 Mapper 必须包含以下辅助方法：

```java
default boolean existsByRelation(String upstreamFeatureType, Long upstreamBusinessId,
                                 String downstreamFeatureType, Long downstreamBusinessId,
                                 String relationType, Long edgeId) {
    return this.lambda()
        .eq(GisTopologyEdge::getUpstreamFeatureType, upstreamFeatureType)
        .eq(GisTopologyEdge::getUpstreamBusinessId, upstreamBusinessId)
        .eq(GisTopologyEdge::getDownstreamFeatureType, downstreamFeatureType)
        .eq(GisTopologyEdge::getDownstreamBusinessId, downstreamBusinessId)
        .eq(GisTopologyEdge::getRelationType, relationType)
        .ne(edgeId != null, GisTopologyEdge::getEdgeId, edgeId)
        .exists();
}
```

- [ ] **步骤 4：运行编译**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：BUILD SUCCESS。

- [ ] **步骤 5：提交模型层**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper
git commit -m "feat: 新增GIS弹窗配置和拓扑基础模型"
```

## 任务 3：弹窗配置 Service 和 Controller

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPopupConfigService.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPopupConfigServiceImpl.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupConfigController.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPopupConfigServiceImplTest.java`

- [ ] **步骤 1：实现服务接口**

```java
public interface IGisPopupConfigService {
    GisPopupConfigVo queryById(Long configId);
    PageResult<GisPopupConfigVo> queryPageList(GisPopupConfigBo bo, PageQuery pageQuery);
    List<GisPopupConfigVo> queryList(GisPopupConfigBo bo);
    List<GisPopupConfigVo> queryConfigTree(String featureType);
    Boolean insertByBo(GisPopupConfigBo bo);
    Boolean updateByBo(GisPopupConfigBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
```

- [ ] **步骤 2：实现树构建和校验逻辑**

`GisPopupConfigServiceImpl` 的核心逻辑：

```java
private void validEntityBeforeSave(GisPopupConfig config) {
    if (config.getParentId() == null) {
        config.setParentId(0L);
    }
    if (config.getConfigId() != null && config.getConfigId().equals(config.getParentId())) {
        throw new ServiceException("父级配置不能选择自身");
    }
    if (popupConfigMapper.existsByConfigCode(config.getFeatureType(), config.getParentId(), config.getConfigCode(), config.getConfigId())) {
        throw new ServiceException("同级弹窗配置编码已存在");
    }
    fillTreePath(config);
}

private void fillTreePath(GisPopupConfig config) {
    if (config.getParentId() == null || config.getParentId() == 0L) {
        config.setTreePath("0");
        return;
    }
    GisPopupConfig parent = popupConfigMapper.selectById(config.getParentId());
    if (parent == null) {
        throw new ServiceException("父级配置不存在");
    }
    config.setTreePath(parent.getTreePath() + "," + parent.getConfigId());
}
```

树构建逻辑：

```java
private List<GisPopupConfigVo> buildTree(List<GisPopupConfigVo> configs) {
    configs.forEach(config -> config.setChildren(new ArrayList<>()));
    Map<Long, GisPopupConfigVo> configMap = new LinkedHashMap<>();
    for (GisPopupConfigVo config : configs) {
        configMap.put(config.getConfigId(), config);
    }
    List<GisPopupConfigVo> roots = new ArrayList<>();
    for (GisPopupConfigVo config : configs) {
        Long parentId = config.getParentId();
        if (parentId == null || parentId == 0L || !configMap.containsKey(parentId)) {
            roots.add(config);
        } else {
            configMap.get(parentId).getChildren().add(config);
        }
    }
    sortTree(roots);
    return roots;
}
```

- [ ] **步骤 3：实现 Controller**

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/popup-config")
public class GisPopupConfigController extends BaseController {
    private final IGisPopupConfigService popupConfigService;

    @SaCheckPermission("gis:popupConfig:list")
    @GetMapping("/list")
    public R<PageResult<GisPopupConfigVo>> list(GisPopupConfigBo bo, PageQuery pageQuery) {
        return R.ok(popupConfigService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("gis:popupConfig:export")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisPopupConfigBo bo, HttpServletResponse response) {
        List<GisPopupConfigVo> list = popupConfigService.queryList(bo);
        ExcelBuilder.of(list, GisPopupConfigVo.class).sheetName("GIS弹窗配置").toResponse(response);
    }

    @SaCheckPermission("gis:popupConfig:query")
    @GetMapping("/{configId}")
    public R<GisPopupConfigVo> getInfo(@NotNull(message = "配置ID不能为空") @PathVariable Long configId) {
        return R.ok(popupConfigService.queryById(configId));
    }

    @SaCheckPermission("gis:popupConfig:add")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisPopupConfigBo bo) {
        return toAjax(popupConfigService.insertByBo(bo));
    }

    @SaCheckPermission("gis:popupConfig:edit")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisPopupConfigBo bo) {
        return toAjax(popupConfigService.updateByBo(bo));
    }

    @SaCheckPermission("gis:popupConfig:remove")
    @Log(title = "GIS弹窗配置", businessType = BusinessType.DELETE)
    @DeleteMapping("/{configIds}")
    public R<Void> remove(@NotEmpty(message = "配置ID不能为空") @PathVariable Long[] configIds) {
        return toAjax(popupConfigService.deleteWithValidByIds(List.of(configIds), true));
    }
}
```

- [ ] **步骤 4：运行弹窗配置测试**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPopupConfigServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：Tests PASS。

- [ ] **步骤 5：提交弹窗配置服务**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisPopupConfigService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPopupConfigServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupConfigController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPopupConfigServiceImplTest.java
git commit -m "feat: 实现GIS弹窗配置树维护"
```

## 任务 4：拓扑边 Service 和 Controller

**文件：**
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java`
- 新建：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java`

- [ ] **步骤 1：实现服务接口**

```java
public interface IGisTopologyEdgeService {
    GisTopologyEdgeVo queryById(Long edgeId);
    PageResult<GisTopologyEdgeVo> queryPageList(GisTopologyEdgeBo bo, PageQuery pageQuery);
    List<GisTopologyEdgeVo> queryList(GisTopologyEdgeBo bo);
    GisTopologyDetailVo queryPopupTopology(String featureType, Long businessId);
    Boolean insertByBo(GisTopologyEdgeBo bo);
    Boolean updateByBo(GisTopologyEdgeBo bo);
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
```

- [ ] **步骤 2：实现校验**

```java
private void validEntityBeforeSave(GisTopologyEdge edge) {
    validFeatureType(edge.getUpstreamFeatureType());
    validFeatureType(edge.getDownstreamFeatureType());
    if (edge.getUpstreamFeatureType().equals(edge.getDownstreamFeatureType())
        && edge.getUpstreamBusinessId().equals(edge.getDownstreamBusinessId())) {
        throw new ServiceException("上下游对象不能相同");
    }
    if (topologyEdgeMapper.existsByRelation(edge.getUpstreamFeatureType(), edge.getUpstreamBusinessId(),
        edge.getDownstreamFeatureType(), edge.getDownstreamBusinessId(), edge.getRelationType(), edge.getEdgeId())) {
        throw new ServiceException("上下游拓扑关系已存在");
    }
}

private void validFeatureType(String featureType) {
    boolean supported = Arrays.stream(GisFeatureTypeEnum.values()).anyMatch(item -> item.getCode().equals(featureType));
    if (!supported) {
        throw new ServiceException("不支持的GIS要素类型");
    }
}
```

- [ ] **步骤 3：实现弹窗拓扑查询**

```java
public GisTopologyDetailVo queryPopupTopology(String featureType, Long businessId) {
    GisSpatialFeature currentFeature = spatialFeatureMapper.selectByBusiness(featureType, businessId);
    if (currentFeature == null) {
        throw new ServiceException("GIS空间要素不存在");
    }
    GisTopologyEdgeBo bo = new GisTopologyEdgeBo();
    bo.setStatus(GisCommonStatusEnum.ENABLED.getCode());
    List<GisTopologyEdgeVo> edges = topologyEdgeMapper.selectVoList(QueryBuilder.lambda(GisTopologyEdge.class)
        .eq(GisTopologyEdge::getStatus, GisCommonStatusEnum.ENABLED.getCode())
        .and(wrapper -> wrapper
            .eq(GisTopologyEdge::getUpstreamFeatureType, featureType)
            .eq(GisTopologyEdge::getUpstreamBusinessId, businessId)
            .or()
            .eq(GisTopologyEdge::getDownstreamFeatureType, featureType)
            .eq(GisTopologyEdge::getDownstreamBusinessId, businessId))
        .orderByAsc(GisTopologyEdge::getSortOrder)
        .build());
    GisTopologyDetailVo detail = new GisTopologyDetailVo();
    detail.setCurrent(toNode(currentFeature, null, "current", 0));
    detail.setUpstreams(edges.stream()
        .filter(edge -> featureType.equals(edge.getDownstreamFeatureType()) && businessId.equals(edge.getDownstreamBusinessId()))
        .map(edge -> toNode(edge.getUpstreamFeatureType(), edge.getUpstreamBusinessId(), edge.getRelationType(), "upstream", edge.getSortOrder()))
        .toList());
    detail.setDownstreams(edges.stream()
        .filter(edge -> featureType.equals(edge.getUpstreamFeatureType()) && businessId.equals(edge.getUpstreamBusinessId()))
        .map(edge -> toNode(edge.getDownstreamFeatureType(), edge.getDownstreamBusinessId(), edge.getRelationType(), "downstream", edge.getSortOrder()))
        .toList());
    return detail;
}
```

使用上面的 wrapper，并通过返回的上游/下游列表断言行为，不断言 SQL 文本；本接口的可观察契约是弹窗拓扑响应。

- [ ] **步骤 4：实现 Controller**

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/topology-edge")
public class GisTopologyEdgeController extends BaseController {
    private final IGisTopologyEdgeService topologyEdgeService;

    @SaCheckPermission("gis:topologyEdge:list")
    @GetMapping("/list")
    public R<PageResult<GisTopologyEdgeVo>> list(GisTopologyEdgeBo bo, PageQuery pageQuery) {
        return R.ok(topologyEdgeService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("gis:topologyEdge:export")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(GisTopologyEdgeBo bo, HttpServletResponse response) {
        List<GisTopologyEdgeVo> list = topologyEdgeService.queryList(bo);
        ExcelBuilder.of(list, GisTopologyEdgeVo.class).sheetName("GIS上下游拓扑").toResponse(response);
    }

    @SaCheckPermission("gis:topologyEdge:query")
    @GetMapping("/{edgeId}")
    public R<GisTopologyEdgeVo> getInfo(@NotNull(message = "拓扑边ID不能为空") @PathVariable Long edgeId) {
        return R.ok(topologyEdgeService.queryById(edgeId));
    }

    @SaCheckPermission("gis:topologyEdge:add")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.insertByBo(bo));
    }

    @SaCheckPermission("gis:topologyEdge:edit")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisTopologyEdgeBo bo) {
        return toAjax(topologyEdgeService.updateByBo(bo));
    }

    @SaCheckPermission("gis:topologyEdge:remove")
    @Log(title = "GIS上下游拓扑", businessType = BusinessType.DELETE)
    @DeleteMapping("/{edgeIds}")
    public R<Void> remove(@NotEmpty(message = "拓扑边ID不能为空") @PathVariable Long[] edgeIds) {
        return toAjax(topologyEdgeService.deleteWithValidByIds(List.of(edgeIds), true));
    }
}
```

- [ ] **步骤 5：运行拓扑测试**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgeServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：Tests PASS。

- [ ] **步骤 6：提交拓扑服务**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisTopologyEdgeService.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisTopologyEdgeController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyEdgeServiceImplTest.java
git commit -m "feat: 实现GIS上下游拓扑维护"
```

## 任务 5：弹窗懒加载接口和展示集成

**文件：**
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java`
- 修改：`ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java`
- 测试：`ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java`

- [ ] **步骤 1：在弹窗 Controller 中新增懒加载接口**

注入 `IGisPopupConfigService` 和 `IGisTopologyEdgeService`。

```java
@SaCheckPermission("gis:spatial:list")
@GetMapping("/config-tree")
public R<List<GisPopupConfigVo>> configTree(@RequestParam(required = false) String featureType) {
    return R.ok(popupConfigService.queryConfigTree(featureType));
}

@SaCheckPermission("gis:spatial:list")
@GetMapping("/{featureType}/{businessId}/topology")
public R<GisTopologyDetailVo> topology(@PathVariable String featureType, @PathVariable Long businessId) {
    return R.ok(topologyEdgeService.queryPopupTopology(featureType, businessId));
}
```

- [ ] **步骤 2：更新弹窗 tabs**

在 `buildEnterprisePopup` 中加入：

```java
tab("businessData", "业务数据", "/gis/popup/config-tree?featureType=enterprise")
```

在 `buildOutfallPopup` 中加入：

```java
tab("businessData", "业务数据", "/gis/popup/config-tree?featureType=outfall"),
tab("topology", "上下游拓扑", "/gis/popup/outfall/" + outfallId + "/topology")
```

在 `buildEmergencyPoolPopup` 中加入：

```java
tab("businessData", "业务数据", "/gis/popup/config-tree?featureType=emergency_pool")
```

- [ ] **步骤 3：保持地图展示测试配置不变**

`GisMapDisplayServiceImpl` 继续只接收 `GisMapLayerMapper`、`GisMapLegendMapper`、`GisEnterpriseMapper`、`GisEnterpriseOutfallMapper`、`GisEmergencyPoolMapper` 和 `GisEnterpriseArchiveMapper`。本任务不要向该构造器新增弹窗配置或拓扑服务；懒加载接口方法由服务测试覆盖，Controller 装配在模块编译中验证。

- [ ] **步骤 4：运行地图展示测试**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapDisplayServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：Tests PASS。

- [ ] **步骤 5：提交弹窗集成**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPopupController.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapDisplayServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapDisplayServiceImplTest.java
git commit -m "feat: 接入GIS弹窗业务数据和拓扑懒加载"
```

## 任务 6：完整验证和回归检查

**文件：**
- 读取：`ruoyi-modules/ruoyi-gis/pom.xml`
- 读取：`.codex/skills/gis/SKILL.md`

- [ ] **步骤 1：运行 GIS 组合测试**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPopupConfigServiceImplTest,GisTopologyEdgeServiceImplTest,GisMapDisplayServiceImplTest,GisEnumTypePolicyTest,GisDecimalTypePolicyTest,GisVoDateTimeTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

预期：BUILD SUCCESS，所有指定测试通过。

- [ ] **步骤 2：运行模块编译**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

预期：BUILD SUCCESS。

- [ ] **步骤 3：检查 diff**

Run:

```bash
git diff --stat
git diff --check
git status --short
```

预期：`git diff --check` 没有空白错误；`git status --short` 只列出预期的 GIS、SQL、测试和文档文件。

## 任务 7：开发复盘和最终提交

**文件：**
- 修改：`.codex/skills/gis/SKILL.md`
- 修改：`.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

- [ ] **步骤 1：更新 GIS skill 进度**

向 `.codex/skills/gis/SKILL.md` 追加一条进度：

```markdown
- 2026-06-15：GIS 弹窗详情业务数据维护已完成。新增弹窗配置树和上下游拓扑边维护能力，弹窗详情接入业务数据配置与拓扑懒加载接口；目标测试 `GisPopupConfigServiceImplTest`、`GisTopologyEdgeServiceImplTest`、`GisMapDisplayServiceImplTest` 通过。
```

- [ ] **步骤 2：追加问题复盘**

向 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` 追加：

```markdown
## GIS 弹窗业务数据与拓扑维护

**现象**：弹窗详情中“上下游拓扑”只有标签页，没有真实业务维护表和懒加载接口。

**根因**：基础展示阶段只实现了弹窗聚合和附近应急设施，拓扑边和弹窗配置树属于后续业务维护能力，未在首轮落表。

**解决方案**：新增 `gis_popup_config` 管理弹窗配置树，新增 `gis_topology_edge` 管理显式上下游边；弹窗主详情只返回 lazyUrl，配置树和拓扑详情由独立服务维护和查询。

**相关文件**：`script/sql/gis.sql`、`GisPopupConfigServiceImpl.java`、`GisTopologyEdgeServiceImpl.java`、`GisPopupController.java`、`GisMapDisplayServiceImpl.java`
```

- [ ] **步骤 3：提交复盘记录**

```bash
git add .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs: 更新GIS弹窗业务数据维护复盘"
```

- [ ] **步骤 4：查看最终状态**

Run:

```bash
git status --short
```

预期：工作区干净；如果用户有无关本地改动，则只保留那些无关改动。
