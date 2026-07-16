package org.dromara.gis.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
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

    private IGisPipelineOperationRecordService pipelineOperationRecordService;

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
        pipelineOperationRecordService = mock(IGisPipelineOperationRecordService.class);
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
            pipelineOperationRecordService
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
        GisPipelineOperationRecordVo record = new GisPipelineOperationRecordVo();
        record.setRecordId(2001L);
        record.setOperationContent("清淤巡检");
        when(pipelineOperationRecordService.queryById(2001L)).thenReturn(record);

        GisAttachmentBizContext result = resolver.resolve("OPERATION_RECORD", "2001");

        assertThat(result.bizType()).isEqualTo("OPERATION_RECORD");
        assertThat(result.bizId()).isEqualTo("2001");
        assertThat(result.bizName()).isEqualTo("清淤巡检");
        assertThat(result.longitude()).isNull();
        assertThat(result.latitude()).isNull();
        verify(pipelineOperationRecordService).queryById(2001L);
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
    }
}
