package org.dromara.gis.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.bo.GisEmergencyPoolBo;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisEmergencyPoolVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisOperationRecordVo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

/**
 * GIS附件业务对象解析器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisAttachmentBizResolverTest {

    private IGisEnterpriseService enterpriseService;

    private IGisOutfallService outfallService;

    private IGisEmergencyPoolService emergencyPoolService;

    private IGisRiverService riverService;

    private IGisHydraulicFacilityService hydraulicFacilityService;

    private IGisPipelineService pipelineService;

    private IGisPipelineNodeService pipelineNodeService;

    private IGisMonitorDeviceService monitorDeviceService;

    private IGisMarkerService markerService;

    private IGisOperationRecordService operationRecordService;

    private IGisInspectionRecordService inspectionRecordService;

    private GisAttachmentBizResolver resolver;

    /**
     * 初始化解析器和依赖。
     */
    @BeforeEach
    void setUp() {
        enterpriseService = mock(IGisEnterpriseService.class);
        outfallService = mock(IGisOutfallService.class);
        emergencyPoolService = mock(IGisEmergencyPoolService.class);
        riverService = mock(IGisRiverService.class);
        hydraulicFacilityService = mock(IGisHydraulicFacilityService.class);
        pipelineService = mock(IGisPipelineService.class);
        pipelineNodeService = mock(IGisPipelineNodeService.class);
        monitorDeviceService = mock(IGisMonitorDeviceService.class);
        markerService = mock(IGisMarkerService.class);
        operationRecordService = mock(IGisOperationRecordService.class);
        inspectionRecordService = mock(IGisInspectionRecordService.class);
        resolver = new GisAttachmentBizResolver(
            enterpriseService,
            outfallService,
            emergencyPoolService,
            riverService,
            hydraulicFacilityService,
            pipelineService,
            pipelineNodeService,
            monitorDeviceService,
            markerService,
            operationRecordService,
            inspectionRecordService
        );
    }

    /**
     * 校验企业附件按业务编码解析。
     */
    @Test
    void resolveEnterpriseByBusinessCode() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseCode("ENT-001");
        enterprise.setEnterpriseName("示例企业");
        when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of(enterprise));

        GisAttachmentBizContext result = resolver.resolve("ENTERPRISE", "ENT-001");

        assertThat(result.bizType()).isEqualTo("ENTERPRISE");
        assertThat(result.bizId()).isEqualTo("ENT-001");
        assertThat(result.bizName()).isEqualTo("示例企业");
        assertThat(result.longitude()).isNull();
        assertThat(result.latitude()).isNull();
        ArgumentCaptor<GisEnterpriseBo> captor = ArgumentCaptor.forClass(GisEnterpriseBo.class);
        verify(enterpriseService).queryList(captor.capture());
        assertThat(captor.getValue().getEnterpriseCode()).isEqualTo("ENT-001");
    }

    /**
     * 校验带业务编码的附件对象在编码未命中时可按主键解析。
     */
    @Test
    void resolveCodeBasedBusinessesByPrimaryKeyWhenCodeDoesNotExist() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseName("主键企业");
        when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
        when(enterpriseService.queryById(1001L)).thenReturn(enterprise);

        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallName("主键排口");
        when(outfallService.queryList(any(GisOutfallBo.class))).thenReturn(List.of());
        when(outfallService.queryById(1002L)).thenReturn(outfall);

        GisEmergencyPoolVo pool = new GisEmergencyPoolVo();
        pool.setPoolName("主键应急池");
        when(emergencyPoolService.queryList(any(GisEmergencyPoolBo.class))).thenReturn(List.of());
        when(emergencyPoolService.queryById(1003L)).thenReturn(pool);

        GisRiverVo river = new GisRiverVo();
        river.setRiverName("主键河道");
        when(riverService.queryList(any(GisRiverBo.class))).thenReturn(List.of());
        when(riverService.queryById(1004L)).thenReturn(river);

        GisHydraulicFacilityVo facility = new GisHydraulicFacilityVo();
        facility.setFacilityName("主键水利设施");
        when(hydraulicFacilityService.queryList(any(GisHydraulicFacilityBo.class))).thenReturn(List.of());
        when(hydraulicFacilityService.queryById(1005L)).thenReturn(facility);

        GisPipelineVo pipeline = new GisPipelineVo();
        pipeline.setPipelineName("主键管网");
        when(pipelineService.queryList(any(GisPipelineBo.class))).thenReturn(List.of());
        when(pipelineService.queryById(1006L)).thenReturn(pipeline);

        GisPipelineNodeVo node = new GisPipelineNodeVo();
        node.setPipelineNodeName("主键节点");
        when(pipelineNodeService.queryList(any(GisPipelineNodeBo.class))).thenReturn(List.of());
        when(pipelineNodeService.queryById(1007L)).thenReturn(node);

        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceName("主键设备");
        when(monitorDeviceService.queryList(any(GisMonitorDeviceBo.class))).thenReturn(List.of());
        when(monitorDeviceService.queryById(1008L)).thenReturn(device);

        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerName("主键标注");
        marker.setLongitude(120.11);
        marker.setLatitude(30.22);
        when(markerService.queryList(any(GisMarkerBo.class))).thenReturn(List.of());
        when(markerService.queryById(1009L)).thenReturn(marker);

        assertThat(resolver.resolve("ENTERPRISE", "1001").bizName()).isEqualTo("主键企业");
        assertThat(resolver.resolve("OUTFALL", "1002").bizName()).isEqualTo("主键排口");
        assertThat(resolver.resolve("EMERGENCY_POOL", "1003").bizName()).isEqualTo("主键应急池");
        assertThat(resolver.resolve("RIVER", "1004").bizName()).isEqualTo("主键河道");
        assertThat(resolver.resolve("HYDRAULIC_FACILITY", "1005").bizName()).isEqualTo("主键水利设施");
        assertThat(resolver.resolve("PIPELINE", "1006").bizName()).isEqualTo("主键管网");
        assertThat(resolver.resolve("PIPELINE_NODE", "1007").bizName()).isEqualTo("主键节点");
        assertThat(resolver.resolve("MONITOR_DEVICE", "1008").bizName()).isEqualTo("主键设备");
        GisAttachmentBizContext markerContext = resolver.resolve("MARKER", "0001009");
        assertThat(markerContext.bizId()).isEqualTo("0001009");
        assertThat(markerContext.bizName()).isEqualTo("主键标注");
        assertThat(markerContext.longitude()).isEqualTo(120.11);
        assertThat(markerContext.latitude()).isEqualTo(30.22);
    }

    /**
     * 校验纯数字业务编码优先于同值主键解析。
     */
    @Test
    void resolvePrefersNumericBusinessCodeOverPrimaryKey() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseCode("1001");
        enterprise.setEnterpriseName("数字编码企业");
        when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of(enterprise));

        GisAttachmentBizContext result = resolver.resolve("ENTERPRISE", "1001");

        assertThat(result.bizId()).isEqualTo("1001");
        assertThat(result.bizName()).isEqualTo("数字编码企业");
        verify(enterpriseService, never()).queryById(any());
    }

    /**
     * 校验标注附件沿用标注可见范围查询。
     */
    @Test
    void resolveMarkerKeepsVisibilityScopeCheck() {
        GisMarkerVo marker = new GisMarkerVo();
        marker.setMarkerCode("MARKER-001");
        marker.setMarkerName("现场标注");
        marker.setLongitude(120.11);
        marker.setLatitude(30.22);
        when(markerService.queryList(any(GisMarkerBo.class))).thenReturn(List.of(marker));

        GisAttachmentBizContext result = resolver.resolve("MARKER", "MARKER-001");

        assertThat(result.bizType()).isEqualTo("MARKER");
        assertThat(result.bizId()).isEqualTo("MARKER-001");
        assertThat(result.bizName()).isEqualTo("现场标注");
        assertThat(result.longitude()).isEqualTo(120.11);
        assertThat(result.latitude()).isEqualTo(30.22);
        ArgumentCaptor<GisMarkerBo> captor = ArgumentCaptor.forClass(GisMarkerBo.class);
        verify(markerService).queryList(captor.capture());
        assertThat(captor.getValue().getMarkerCode()).isEqualTo("MARKER-001");
    }

    /**
     * 校验运维记录附件按记录ID解析。
     */
    @Test
    void resolveOperationRecordByRecordId() {
        GisOperationRecordVo record = new GisOperationRecordVo();
        record.setRecordId(2001L);
        record.setOperationContent("清淤巡检");
        when(operationRecordService.queryById(2001L)).thenReturn(record);

        GisAttachmentBizContext result = resolver.resolve("OPERATION_RECORD", "2001");

        assertThat(result.bizType()).isEqualTo("OPERATION_RECORD");
        assertThat(result.bizId()).isEqualTo("2001");
        assertThat(result.bizName()).isEqualTo("清淤巡检");
        assertThat(result.longitude()).isNull();
        assertThat(result.latitude()).isNull();
        verify(operationRecordService).queryById(2001L);
    }

    @Test
    void resolveInspectionRecordByRecordId() {
        GisInspectionRecordVo record = new GisInspectionRecordVo();
        record.setInspectionId(3001L);
        record.setBizType("PIPELINE");
        record.setBizId(1001L);
        when(inspectionRecordService.queryById(3001L)).thenReturn(record);

        GisAttachmentBizContext result = resolver.resolve("INSPECTION_RECORD", "3001");

        assertThat(result.bizType()).isEqualTo("INSPECTION_RECORD");
        assertThat(result.bizId()).isEqualTo("3001");
        assertThat(result.bizName()).isEqualTo("检测记录");
        verify(inspectionRecordService).queryById(3001L);
    }

    /**
     * 校验主键兜底支持长整型上界，并拒绝溢出值。
     */
    @Test
    void resolvePrimaryKeyHandlesLongBoundary() {
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseName("长整型上界企业");
        when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
        when(enterpriseService.queryById(Long.MAX_VALUE)).thenReturn(enterprise);

        GisAttachmentBizContext result = resolver.resolve("ENTERPRISE", Long.toString(Long.MAX_VALUE));

        assertThat(result.bizName()).isEqualTo("长整型上界企业");
        assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "9223372036854775808"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象不存在或无权访问");
        verify(enterpriseService).queryById(Long.MAX_VALUE);
        verify(enterpriseService, times(2)).queryList(any(GisEnterpriseBo.class));
        verifyNoMoreInteractions(enterpriseService);
    }

    /**
     * 校验运维记录继续保持仅按主键解析的失败语义。
     */
    @Test
    void resolveOperationRecordKeepsPrimaryKeyErrorSemantics() {
        assertThatThrownBy(() -> resolver.resolve("OPERATION_RECORD", "REC-1"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务标识不正确");

        when(operationRecordService.queryById(2002L)).thenReturn(null);
        assertThatThrownBy(() -> resolver.resolve("OPERATION_RECORD", "2002"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象不存在或无权访问");
        verify(operationRecordService).queryById(2002L);
    }

    /**
     * 校验非法类型和无权访问对象被拒绝。
     */
    @Test
    void resolveRejectsUnsupportedOrInvisibleBusiness() {
        assertThatThrownBy(() -> resolver.resolve("UNKNOWN", "1"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("附件业务类型不正确");

        assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", " "))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务标识不能为空");

        when(enterpriseService.queryList(any(GisEnterpriseBo.class))).thenReturn(List.of());
        assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "ENT-404"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象不存在或无权访问");
        verify(enterpriseService, never()).queryById(any());

        when(enterpriseService.queryById(404L)).thenReturn(null);
        assertThatThrownBy(() -> resolver.resolve("ENTERPRISE", "404"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("业务对象不存在或无权访问");
        verify(enterpriseService).queryById(404L);
    }
}
