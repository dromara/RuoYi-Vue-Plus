package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.enums.GisImportResultStatusEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.json.JsonMapper;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

/**
 * 企业 GeoJSON 导入服务测试。
 */
@Tag("local")
@Tag("dev")
class GisEnterpriseGeoJsonImportServiceTest {

    @Test
    void importsGeometryByTrimmedExactEnterpriseNameAndReportsIgnoredRecords() {
        GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
        GisAuditLogService auditLogService = mock(GisAuditLogService.class);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("安徽省徽芽食品有限公司");
        when(enterpriseMapper.selectVoList(any(Wrapper.class))).thenReturn(List.of(enterprise));
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);
        GisEnterpriseServiceImpl service = service(enterpriseMapper, auditLogService);

        String result = service.importBoundaryGeoJson("企业.geojson", stream("""
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":" 安徽省徽芽食品有限公司 "},"geometry":{"type":"Polygon","coordinates":[]}},
              {"type":"Feature","properties":{"name":"不存在企业"},"geometry":{"type":"Polygon","coordinates":[]}}
            ]}
            """));

        ArgumentCaptor<GisEnterprise> updateCaptor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).updateById(updateCaptor.capture());
        assertThat(updateCaptor.getValue().getEnterpriseId()).isEqualTo(1L);
        assertThat(updateCaptor.getValue().getBoundaryJson()).isEqualTo("{\"type\":\"Polygon\",\"coordinates\":[]}");
        assertThat(result).contains("共 2 条", "成功更新 1 条", "忽略 1 条", "不存在企业");
        verify(auditLogService).recordImport("enterprise-geojson", "企业.geojson", 2, 1, 1,
            GisImportResultStatusEnum.SUCCESS.getCode(), result);
    }

    @Test
    void rejectsNonFeatureCollectionAndRecordsFailureLog() {
        GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
        GisAuditLogService auditLogService = mock(GisAuditLogService.class);
        GisEnterpriseServiceImpl service = service(enterpriseMapper, auditLogService);

        assertThatThrownBy(() -> service.importBoundaryGeoJson("企业.json", stream("{\"type\":\"Feature\"}")))
            .isInstanceOf(ServiceException.class)
            .hasMessage("GeoJSON 必须是 FeatureCollection 格式");

        verify(auditLogService).recordImport("enterprise-geojson", "企业.json", 0, 0, 0,
            GisImportResultStatusEnum.FAIL.getCode(), "GeoJSON 必须是 FeatureCollection 格式");
    }

    @Test
    void combinesDuplicateEnterpriseFeaturesIntoGeometryCollection() {
        GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
        GisAuditLogService auditLogService = mock(GisAuditLogService.class);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("重复企业");
        when(enterpriseMapper.selectVoList(any(Wrapper.class))).thenReturn(List.of(enterprise));
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);
        GisEnterpriseServiceImpl service = service(enterpriseMapper, auditLogService);

        String result = service.importBoundaryGeoJson("企业.geojson", stream("""
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"重复企业"},"geometry":{"type":"Polygon","coordinates":[[[1,1]]]}},
              {"type":"Feature","properties":{"name":"重复企业"},"geometry":{"type":"Polygon","coordinates":[[[2,2]]]}}
            ]}
            """));

        ArgumentCaptor<GisEnterprise> updateCaptor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper, times(1)).updateById(updateCaptor.capture());
        assertThat(updateCaptor.getValue().getBoundaryJson())
            .isEqualTo("{\"type\":\"GeometryCollection\",\"geometries\":[{\"type\":\"Polygon\",\"coordinates\":[[[1,1]]]},{\"type\":\"Polygon\",\"coordinates\":[[[2,2]]]}]}");
        assertThat(result).contains("共 2 条", "成功更新 2 条", "忽略 0 条");
    }

    @Test
    void failsWhenNoFeatureMatchesAnyEnterprise() {
        GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
        GisAuditLogService auditLogService = mock(GisAuditLogService.class);
        when(enterpriseMapper.selectVoList(any(Wrapper.class))).thenReturn(List.of());
        GisEnterpriseServiceImpl service = service(enterpriseMapper, auditLogService);

        assertThatThrownBy(() -> service.importBoundaryGeoJson("企业.geojson", stream("""
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"name":"不存在企业"},"geometry":{"type":"Polygon","coordinates":[]}}
            ]}
            """)))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("成功更新 0 条", "不存在企业");
    }

    @Test
    void limitsImportLogRemarkButReturnsCompleteIgnoredList() {
        GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
        GisAuditLogService auditLogService = mock(GisAuditLogService.class);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseName("匹配企业");
        when(enterpriseMapper.selectVoList(any(Wrapper.class))).thenReturn(List.of(enterprise));
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);
        GisEnterpriseServiceImpl service = service(enterpriseMapper, auditLogService);
        StringBuilder features = new StringBuilder("""
            {"type":"Feature","properties":{"name":"匹配企业"},"geometry":{"type":"Polygon","coordinates":[]}}
            """);
        for (int i = 0; i < 400; i++) {
            features.append(",{\"type\":\"Feature\",\"properties\":{\"name\":\"不存在企业")
                .append(i).append("\"},\"geometry\":{\"type\":\"Polygon\",\"coordinates\":[]}}");
        }

        String result = service.importBoundaryGeoJson("企业.geojson", stream(
            "{\"type\":\"FeatureCollection\",\"features\":[" + features + "]}"
        ));

        ArgumentCaptor<String> remarkCaptor = ArgumentCaptor.forClass(String.class);
        verify(auditLogService).recordImport(eq("enterprise-geojson"), eq("企业.geojson"), eq(401), eq(1), eq(400),
            eq(GisImportResultStatusEnum.SUCCESS.getCode()), remarkCaptor.capture());
        assertThat(result).contains("不存在企业399");
        assertThat(remarkCaptor.getValue()).hasSizeLessThanOrEqualTo(2000)
            .contains("完整清单见导入结果弹窗");
    }

    private GisEnterpriseServiceImpl service(GisEnterpriseMapper enterpriseMapper, GisAuditLogService auditLogService) {
        return new GisEnterpriseServiceImpl(
            enterpriseMapper,
            mock(GisOutfallMapper.class),
            mock(GisEmergencyPoolMapper.class),
            mock(GisEnterpriseArchiveMapper.class),
            mock(GisDeviceBindMapper.class),
            mock(GisRiverMapper.class),
            mock(GisMonitorDeviceMapper.class),
            mock(GisTopologyEdgeMapper.class),
            mock(GisParkDeptResolver.class),
            mock(BusinessCodeService.class),
            auditLogService,
            JsonMapper.builder().build()
        );
    }

    private ByteArrayInputStream stream(String content) {
        return new ByteArrayInputStream(content.getBytes(StandardCharsets.UTF_8));
    }
}
