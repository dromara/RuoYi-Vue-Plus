package org.dromara.gis.service.support;

import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS监测设备业务归属解析测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorTargetResolveServiceTest {

    private final GisDeviceBindMapper deviceBindMapper = mock(GisDeviceBindMapper.class);
    private final GisEnterpriseMapper enterpriseMapper = mock(GisEnterpriseMapper.class);
    private final GisOutfallMapper outfallMapper = mock(GisOutfallMapper.class);
    private final GisEmergencyPoolMapper emergencyPoolMapper = mock(GisEmergencyPoolMapper.class);
    private final GisRiverMapper riverMapper = mock(GisRiverMapper.class);
    private final GisHydraulicFacilityMapper hydraulicFacilityMapper = mock(GisHydraulicFacilityMapper.class);
    private final GisPipelineMapper pipelineMapper = mock(GisPipelineMapper.class);
    private final GisPipelineNodeMapper pipelineNodeMapper = mock(GisPipelineNodeMapper.class);

    private final GisMonitorTargetResolveService service = new GisMonitorTargetResolveService(
        deviceBindMapper,
        enterpriseMapper,
        outfallMapper,
        emergencyPoolMapper,
        riverMapper,
        hydraulicFacilityMapper,
        pipelineMapper,
        pipelineNodeMapper
    );

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(deviceBindMapper, enterpriseMapper, outfallMapper, emergencyPoolMapper,
            riverMapper, hydraulicFacilityMapper, pipelineMapper, pipelineNodeMapper);
    }

    /**
     * 按设备ID解析排口绑定和所属企业。
     */
    @Test
    void resolveByDeviceIdReturnsOutfallTargetAndEnterprise() {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setTargetType("OUTFALL");
        bind.setTargetId(1001L);
        GisOutfallVo outfall = new GisOutfallVo();
        outfall.setOutfallId(1001L);
        outfall.setOutfallCode("1WS68");
        outfall.setOutfallName("片区5管井编号");
        outfall.setTargetType("ENTERPRISE");
        outfall.setTargetId(2001L);
        GisEnterpriseVo enterprise = new GisEnterpriseVo();
        enterprise.setEnterpriseId(2001L);
        enterprise.setEnterpriseName("和桥镇");

        when(deviceBindMapper.selectEnabledByDeviceId(10L)).thenReturn(List.of(bind));
        when(outfallMapper.selectVoById(1001L)).thenReturn(outfall);
        when(enterpriseMapper.selectVoById(2001L)).thenReturn(enterprise);

        GisMonitorTargetContext result = service.resolveByDeviceId(10L);

        assertThat(result.targetType()).isEqualTo("OUTFALL");
        assertThat(result.targetId()).isEqualTo(1001L);
        assertThat(result.targetCode()).isEqualTo("1WS68");
        assertThat(result.targetName()).isEqualTo("片区5管井编号");
        assertThat(result.enterpriseId()).isEqualTo(2001L);
        assertThat(result.enterpriseName()).isEqualTo("和桥镇");
    }
}
