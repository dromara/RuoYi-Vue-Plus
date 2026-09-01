package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.api.DeptService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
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
    private BusinessCodeService businessCodeService;

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisHydraulicFacilityMapper hydraulicFacilityMapper;

    @Autowired
    private GisRiverServiceImpl service;

    @BeforeEach
    void resetMock() {
        org.dromara.gis.GisTestMyBatisPlusUtils.initTableInfo(GisRiver.class);
        reset(riverMapper, outfallMapper, hydraulicFacilityMapper, businessCodeService);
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

    @Test
    void importShpRiversSkipsExistingNamesAndGeneratesCodes() {
        GisRiver existingRiver = new GisRiver();
        existingRiver.setRiverName("土桥河");
        GisRiver freshRiver = new GisRiver();
        freshRiver.setRiverName("撇洪河");

        when(riverMapper.selectList(any())).thenReturn(List.of(existingRiver));
        when(businessCodeService.generateCode(any(), any())).thenReturn("RV20260001");
        when(riverMapper.insertBatch(anyList(), anyInt())).thenReturn(true);

        int imported;
        try (MockedStatic<LoginHelper> login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getDeptId).thenReturn(1001L);
            login.when(LoginHelper::getDeptCategory).thenReturn("region");

            imported = service.importShpRivers(List.of(existingRiver, freshRiver));
        }

        assertThat(imported).isEqualTo(1);
        @SuppressWarnings("unchecked")
        var captured = org.mockito.ArgumentCaptor.forClass((Class<List<GisRiver>>) (Class<?>) List.class);
        verify(riverMapper).insertBatch(captured.capture(), anyInt());
        List<GisRiver> inserted = captured.getValue();
        assertThat(inserted).extracting(GisRiver::getRiverName).containsExactly("撇洪河");
        assertThat(inserted.get(0).getDeptId()).isEqualTo(1001L);
        assertThat(inserted.get(0).getStatus()).isEqualTo(SystemConstants.NORMAL);
        assertThat(inserted.get(0).getRiverCode()).isEqualTo("RV20260001");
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
        DeptService deptService() {
            return mock(DeptService.class);
        }

        @Bean
        GisParkDeptResolver gisParkDeptResolver(DeptService deptService) {
            return new GisParkDeptResolver(deptService);
        }

        @Bean
        GisRiverServiceImpl gisRiverService(
            GisRiverMapper riverMapper,
            GisOutfallMapper outfallMapper,
            GisHydraulicFacilityMapper hydraulicFacilityMapper,
            BusinessCodeService businessCodeService,
            GisParkDeptResolver parkDeptResolver
        ) {
            return new GisRiverServiceImpl(riverMapper, outfallMapper, hydraulicFacilityMapper, businessCodeService,
                parkDeptResolver);
        }
    }
}
