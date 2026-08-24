package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS河道服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisRiverServiceImplTest.TestConfig.class)
class GisRiverServiceImplTest {

    @Autowired
    private GisRiverMapper riverMapper;

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisHydraulicFacilityMapper hydraulicFacilityMapper;

    @Autowired
    private GisRiverServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(riverMapper, outfallMapper, hydraulicFacilityMapper);
    }

    @Test
    void deleteWithValidByIdsRejectsOutfallAssociatedRiver() {
        GisRiver river = new GisRiver();
        river.setRiverId(2L);
        when(riverMapper.selectByIds(List.of(2L))).thenReturn(List.of(river));
        when(outfallMapper.countByTarget("RIVER", 2L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(2L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("河道存在关联数据，不允许删除");

        verify(riverMapper, never()).deleteByIds(any());
    }

    @Test
    void deleteWithValidByIdsRejectsFacilityAssociatedRiver() {
        GisRiver river = new GisRiver();
        river.setRiverId(2L);
        when(riverMapper.selectByIds(List.of(2L))).thenReturn(List.of(river));
        when(outfallMapper.countByTarget("RIVER", 2L)).thenReturn(0L);
        when(hydraulicFacilityMapper.countByRiverId(2L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(2L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("河道存在关联数据，不允许删除");

        verify(riverMapper, never()).deleteByIds(any());
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisRiverMapper riverMapper() {
            return mock(GisRiverMapper.class);
        }

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisHydraulicFacilityMapper hydraulicFacilityMapper() {
            return mock(GisHydraulicFacilityMapper.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisRiverServiceImpl gisRiverService(
            GisRiverMapper riverMapper,
            GisOutfallMapper outfallMapper,
            GisHydraulicFacilityMapper hydraulicFacilityMapper,
            BusinessCodeService businessCodeService
        ) {
            return new GisRiverServiceImpl(riverMapper, outfallMapper, hydraulicFacilityMapper, businessCodeService);
        }
    }
}
