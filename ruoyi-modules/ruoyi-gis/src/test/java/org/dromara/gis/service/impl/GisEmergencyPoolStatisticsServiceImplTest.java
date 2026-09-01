package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisEmergencyPoolItemVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolOwnerTypeStatisticsVo;
import org.dromara.gis.domain.vo.GisEmergencyPoolStatisticsVo;
import org.dromara.gis.enums.GisEmergencyPoolOwnerTypeEnum;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.service.IGisStatisticsService;
import org.dromara.system.api.DeptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 应急池统计口径测试。
 * 按归属类型分别统计公共应急池与排水户应急池的数量、总容量与可用容量。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEmergencyPoolStatisticsServiceImplTest.TestConfig.class)
class GisEmergencyPoolStatisticsServiceImplTest {

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private IGisStatisticsService service;

    @BeforeEach
    void resetMock() {
        reset(emergencyPoolMapper);
    }

    /**
     * 公共与排水户应急池分别返回数量与容量合计。
     */
    @Test
    void emergencyPoolStatisticsSeparatesPublicAndEnterprise() {
        when(emergencyPoolMapper.selectOwnerTypeStatistics()).thenReturn(List.of(
            ownerTypeRow(GisEmergencyPoolOwnerTypeEnum.PUBLIC.getCode(), 5L, 1200D, 800D),
            ownerTypeRow(GisEmergencyPoolOwnerTypeEnum.ENTERPRISE.getCode(), 12L, 5000D, 3200D)));

        GisEmergencyPoolStatisticsVo vo = service.emergencyPoolStatistics();

        assertThat(vo.getPublicPoolTotal()).isEqualTo(5L);
        assertThat(vo.getPublicTotalCapacity()).isEqualTo(1200D);
        assertThat(vo.getPublicAvailableCapacity()).isEqualTo(800D);
        assertThat(vo.getEnterprisePoolTotal()).isEqualTo(12L);
        assertThat(vo.getEnterpriseTotalCapacity()).isEqualTo(5000D);
        assertThat(vo.getEnterpriseAvailableCapacity()).isEqualTo(3200D);
        verify(emergencyPoolMapper).selectOwnerTypeStatistics();
    }

    /**
     * 无应急池数据时各项统计均为 0。
     */
    @Test
    void emergencyPoolStatisticsReturnsZeroWhenNoData() {
        when(emergencyPoolMapper.selectOwnerTypeStatistics()).thenReturn(List.of());

        GisEmergencyPoolStatisticsVo vo = service.emergencyPoolStatistics();

        assertThat(vo.getPublicPoolTotal()).isZero();
        assertThat(vo.getPublicTotalCapacity()).isZero();
        assertThat(vo.getPublicAvailableCapacity()).isZero();
        assertThat(vo.getEnterprisePoolTotal()).isZero();
        assertThat(vo.getEnterpriseTotalCapacity()).isZero();
        assertThat(vo.getEnterpriseAvailableCapacity()).isZero();
    }

    /**
     * 容量合计为空时按 0 兜底。
     */
    @Test
    void emergencyPoolStatisticsDefaultsNullCapacityToZero() {
        when(emergencyPoolMapper.selectOwnerTypeStatistics()).thenReturn(List.of(
            ownerTypeRow(GisEmergencyPoolOwnerTypeEnum.PUBLIC.getCode(), 2L, null, null)));

        GisEmergencyPoolStatisticsVo vo = service.emergencyPoolStatistics();

        assertThat(vo.getPublicPoolTotal()).isEqualTo(2L);
        assertThat(vo.getPublicTotalCapacity()).isZero();
        assertThat(vo.getPublicAvailableCapacity()).isZero();
    }

    /**
     * 返回每个应急池的名称、归属类型与容量明细，用于折线图渲染。
     */
    @Test
    void emergencyPoolStatisticsReturnsPoolNameAndCapacityList() {
        when(emergencyPoolMapper.selectPoolCapacityList()).thenReturn(List.of(
            poolItem("南湖公共池", GisEmergencyPoolOwnerTypeEnum.PUBLIC.getCode(), 500D, 300D),
            poolItem("某企业应急池", GisEmergencyPoolOwnerTypeEnum.ENTERPRISE.getCode(), 200D, 150D)));

        GisEmergencyPoolStatisticsVo vo = service.emergencyPoolStatistics();

        assertThat(vo.getPools()).hasSize(2);
        assertThat(vo.getPools().get(0).getPoolName()).isEqualTo("南湖公共池");
        assertThat(vo.getPools().get(0).getOwnerType()).isEqualTo(GisEmergencyPoolOwnerTypeEnum.PUBLIC.getCode());
        assertThat(vo.getPools().get(0).getTotalCapacity()).isEqualTo(500D);
        assertThat(vo.getPools().get(0).getAvailableCapacity()).isEqualTo(300D);
        assertThat(vo.getPools().get(1).getPoolName()).isEqualTo("某企业应急池");
        assertThat(vo.getPools().get(1).getOwnerType()).isEqualTo(GisEmergencyPoolOwnerTypeEnum.ENTERPRISE.getCode());
        assertThat(vo.getPools().get(1).getTotalCapacity()).isEqualTo(200D);
        assertThat(vo.getPools().get(1).getAvailableCapacity()).isEqualTo(150D);
        verify(emergencyPoolMapper).selectPoolCapacityList();
    }

    /**
     * 无应急池数据时明细列表为空。
     */
    @Test
    void emergencyPoolStatisticsReturnsEmptyPoolListWhenNoData() {
        when(emergencyPoolMapper.selectPoolCapacityList()).thenReturn(List.of());

        GisEmergencyPoolStatisticsVo vo = service.emergencyPoolStatistics();

        assertThat(vo.getPools()).isEmpty();
    }

    /**
     * 构造归属类型统计行。
     *
     * @param ownerType         归属类型编码
     * @param poolTotal         应急池数量
     * @param totalCapacity     总容量合计
     * @param availableCapacity 可用容量合计
     * @return 归属类型统计行
     */
    private static GisEmergencyPoolOwnerTypeStatisticsVo ownerTypeRow(String ownerType, Long poolTotal,
                                                                      Double totalCapacity, Double availableCapacity) {
        GisEmergencyPoolOwnerTypeStatisticsVo row = new GisEmergencyPoolOwnerTypeStatisticsVo();
        row.setOwnerType(ownerType);
        row.setPoolTotal(poolTotal);
        row.setTotalCapacity(totalCapacity);
        row.setAvailableCapacity(availableCapacity);
        return row;
    }

    /**
     * 构造应急池明细行。
     *
     * @param poolName          应急池名称
     * @param ownerType         归属类型编码
     * @param totalCapacity     总容量
     * @param availableCapacity 可用容量
     * @return 应急池明细行
     */
    private static GisEmergencyPoolItemVo poolItem(String poolName, String ownerType, Double totalCapacity,
                                                   Double availableCapacity) {
        GisEmergencyPoolItemVo item = new GisEmergencyPoolItemVo();
        item.setPoolName(poolName);
        item.setOwnerType(ownerType);
        item.setTotalCapacity(totalCapacity);
        item.setAvailableCapacity(availableCapacity);
        return item;
    }

    /**
     * 测试配置，注入 Mapper 模拟对象。
     */
    @Configuration
    static class TestConfig {

        @Bean
        public GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        public GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        public GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        public GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        @Bean
        public GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        public GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
        }

        @Bean
        public GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        public GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        @Bean
        public DeptService deptService() {
            return mock(DeptService.class);
        }

        @Bean
        public GisStatisticsServiceImpl statisticsService() {
            return new GisStatisticsServiceImpl(enterpriseMapper(), pipelineMapper(), outfallMapper(),
                riverMapper(), pipelineNodeMapper(), hydraulicFacilityMapper(), monitorDeviceMapper(),
                emergencyPoolMapper(), deptService());
        }
    }
}
