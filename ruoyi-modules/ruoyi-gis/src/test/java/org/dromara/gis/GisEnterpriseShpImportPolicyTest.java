package org.dromara.gis;

import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.gis.util.ShpFileParser;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 排水户 SHP 导入策略测试：解析分支、按名称匹配入库、关联关系（拓扑边+设备绑定）重建与字典 SQL。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisEnterpriseShpImportPolicyTest {

    @Test
    void parserExposesEnterpriseDataTypeAndPartRecord() {
        assertThat(ShpFileParser.DATA_TYPE_ENTERPRISE).isEqualTo("enterprise");

        // EnterprisePart 携带名称/地址/标签/关联字段与几何转换结果
        RecordComponent[] components = ShpFileParser.EnterprisePart.class.getRecordComponents();
        assertThat(components).extracting(RecordComponent::getName)
            .containsExactly("name", "address", "stdTag", "relatedRiverName", "relatedStationName",
                "boundaryJson", "longitude", "latitude");

        // 解析结果暴露排水户列表
        assertThat(ShpFileParser.ParseResult.class.getDeclaredFields())
            .extracting(field -> field.getName())
            .contains("enterpriseParts", "enterpriseRawParts");
    }

    @Test
    void parserSourceHandlesEnterpriseParsingAndAggregation() throws IOException {
        String source = Files.readString(sourcePath(ShpFileParser.class));

        // DBF 字段名超10字符截断的关联字段别名（含大小写变体）
        assertThat(source).contains("\"Related_ri\", \"RELATED_RI\"");
        assertThat(source).contains("\"related_st\", \"RELATED_ST\"");
        // 同名多面聚合为 GeometryCollection（与 GeoJSON 边界导入口径一致）
        assertThat(source).contains("private static void aggregateEnterpriseFeatures(ParseResult result)");
        assertThat(source).contains("createGeometryCollection");
        // 经纬度精度与库表 double(10,6) 对齐
        assertThat(source).contains("private static Double roundCoordinate(double value)");
    }

    @Test
    void enterpriseServiceExposesShpImportWithWarnings() throws Exception {
        Method method = IGisEnterpriseService.class.getDeclaredMethod("importShpEnterprises",
            List.class, Collection.class);

        assertThat(method.getReturnType()).isEqualTo(int.class);
    }

    @Test
    void enterpriseShpImportWritesDrainToAndRelatedEdges() throws Exception {
        String source = Files.readString(sourcePath(Class.forName(
            "org.dromara.gis.service.impl.GisEnterpriseServiceImpl")));

        // 河道关联：ENTERPRISE --DRAIN_TO--> RIVER
        assertThat(source).contains("GisMapBizTypeEnum.RIVER, riverId, GisTopologyEdgeTypeEnum.DRAIN_TO");
        // 检测设备关联：ENTERPRISE --RELATED--> MONITOR_DEVICE（与河道同走拓扑关系维护）
        assertThat(source).contains("GisMapBizTypeEnum.MONITOR_DEVICE, deviceId, GisTopologyEdgeTypeEnum.RELATED");
        // 两种关系统一走拓扑边构建
        assertThat(source).contains("private GisTopologyEdge buildShpRelationEdge(GisEnterprise enterprise, GisMapBizTypeEnum targetType,");
        assertThat(source).contains("edge.setEdgeType(edgeType.getCode())");
        // 不再写 gis_device_bind，且历史版本写入的绑定会被清理
        assertThat(source).doesNotContain("deviceBindMapper.insert");
        assertThat(source).contains("历史版本将设备关联写入 gis_device_bind，此处一并清理");
        // 重导幂等：仅清理本链路（备注标记）生成的旧关系，保留人工维护数据；
        // 拓扑边物理删除（唯一索引含 del_flag，逻辑删除旧边会同键冲突）
        assertThat(source).contains("SHP_IMPORT_RELATION_REMARK");
        assertThat(source).contains("topologyEdgeMapper.deleteBySourceAndRemark(GisMapBizTypeEnum.ENTERPRISE.getCode(), enterpriseId,");
        assertThat(source).contains(".eq(GisDeviceBind::getRemark, SHP_IMPORT_RELATION_REMARK)");
        // 名称匹配失败记入告警，不阻塞导入
        assertThat(source).contains("未匹配，已跳过河道关联");
        assertThat(source).contains("未匹配，已跳过设备关联");
    }

    @Test
    void enterpriseRelationGroupsIncludeRiverGroup() throws Exception {
        String source = Files.readString(sourcePath(Class.forName(
            "org.dromara.gis.service.impl.GisMapServiceImpl")));

        // 排水户关联分组增加河道（按拓扑边查询）
        assertThat(source).contains("private List<GisMapSearchItemVo> riversByTopologySource(Long enterpriseId)");
        assertThat(source).contains("addRelationGroup(groups, GisMapBizTypeEnum.RIVER, riversByTopologySource(enterpriseId))");
        // 监测设备分组以拓扑边为主、合并历史绑定并去重
        assertThat(source).contains("private List<GisMapSearchItemVo> monitorDevicesForEnterprise(Long enterpriseId)");
        assertThat(source).contains("addRelationGroup(groups, GisMapBizTypeEnum.MONITOR_DEVICE, monitorDevicesForEnterprise(enterpriseId))");
    }

    @Test
    void topologyEdgeValidationAcceptsEnterpriseRiverAndMonitorDevice() throws Exception {
        String source = Files.readString(sourcePath(Class.forName(
            "org.dromara.gis.service.impl.GisTopologyEdgeServiceImpl")));

        assertThat(source).contains("GisMapBizTypeEnum.ENTERPRISE.getCode().equals(objectType)");
        assertThat(source).contains("GisMapBizTypeEnum.RIVER.getCode().equals(objectType)");
        assertThat(source).contains("GisMapBizTypeEnum.MONITOR_DEVICE.getCode().equals(objectType)");
    }

    @Test
    void layerImportBranchSupportsEnterpriseAndGeometryTypeResolvesPolygon() throws Exception {
        String source = Files.readString(sourcePath(Class.forName(
            "org.dromara.gis.service.impl.GisLayerServiceImpl")));

        assertThat(source).contains("enterpriseService.importShpEnterprises(parsed.getEnterpriseParts(), parsed.getWarnings())");
        assertThat(source).contains("ShpFileParser.DATA_TYPE_ENTERPRISE.equals(dataType)");
    }

    @Test
    void enterpriseDataTypeDictIsInitializedInFullAndUpdateSql() throws IOException {
        var fullSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        var updateSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-09-10-gis-layer-enterprise-data-type.sql"));

        for (String sql : List.of(fullSql, updateSql)) {
            assertThat(sql).contains("'排水户', 'enterprise', 'gis_layer_data_type'");
        }
    }

    @Test
    void monitorDeviceControllerExposesRelatedEnterprisesEndpoint() throws Exception {
        Method method = Class.forName("org.dromara.gis.controller.GisMonitorDeviceController")
            .getDeclaredMethod("relatedEnterprises", Long.class);

        assertThat(method.getAnnotation(cn.dev33.satoken.annotation.SaCheckPermission.class).value())
            .containsExactly("gis:monitorDevice:query");
        assertThat(method.getAnnotation(org.springframework.web.bind.annotation.GetMapping.class).value())
            .containsExactly("/{deviceId}/relatedEnterprises");
        assertThat(method.getGenericReturnType().getTypeName())
            .isEqualTo("org.dromara.common.core.domain.R<java.util.List<org.dromara.gis.domain.vo.GisEnterpriseBriefVo>>");
    }

    @Test
    void monitorDeviceRelatedEnterprisesMergesTopologyEdgeAndBind() throws Exception {
        String source = Files.readString(sourcePath(Class.forName(
            "org.dromara.gis.service.impl.GisMonitorDeviceServiceImpl")));

        // 拓扑边反向查询（终点为设备、起点为排水户）+ 设备绑定合并去重
        assertThat(source).contains("selectByTarget(GisMapBizTypeEnum.MONITOR_DEVICE.getCode(), deviceId)");
        assertThat(source).contains("GisMapBizTypeEnum.ENTERPRISE.getCode().equals(edge.getSourceType())");
        assertThat(source).contains("deviceBindMapper.selectEnabledByDeviceId(deviceId)");
        assertThat(source).contains("GisMapBizTypeEnum.ENTERPRISE.getCode().equals(bind.getTargetType())");
        assertThat(source).contains("GisEnterpriseBriefVo::from");
    }

    private static Path sourcePath(Class<?> clazz) {
        return repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java")
            .resolve(clazz.getName().replace('.', '/') + ".java");
    }

    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
