package org.dromara.gis.service.impl;

import org.dromara.common.core.constant.SystemConstants;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS管网基础信息服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineServiceImplTest.TestConfig.class)
class GisPipelineServiceImplTest {

    @Autowired
    private GisPipelineMapper pipelineMapper;

    @Autowired
    private GisParkDeptResolver parkDeptResolver;

    @Autowired
    private GisPipelineServiceImpl service;

    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisPipeline.class);
        reset(pipelineMapper, parkDeptResolver);
    }

    @Test
    void importShpPipelinesSkipsExistingCodesAndFillsDeptAndStatus() {
        GisPipeline existing = new GisPipeline();
        existing.setPipelineId(1L);
        existing.setPipelineCode("WS501556_WS501557");

        GisPipeline fresh = new GisPipeline();
        fresh.setPipelineCode("WS501557_WS501558");

        when(parkDeptResolver.resolveCurrentParkDeptId()).thenReturn(2001L);
        when(pipelineMapper.selectList(any())).thenReturn(List.of(existing));
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        int imported = service.importShpPipelines(List.of(existing, fresh));

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        List<GisPipeline> inserted = List.copyOf(insertCaptor.getValue());
        assertThat(inserted).extracting(GisPipeline::getPipelineCode).containsExactly("WS501557_WS501558");
        assertThat(inserted.get(0).getDeptId()).isEqualTo(2001L);
        assertThat(inserted.get(0).getStatus()).isEqualTo(SystemConstants.NORMAL);
    }

    @Test
    void importShpPipelinesDeduplicatesBatchCodes() {
        GisPipeline first = new GisPipeline();
        first.setPipelineCode("WS501557_WS501558");
        GisPipeline duplicate = new GisPipeline();
        duplicate.setPipelineCode("WS501557_WS501558");

        when(parkDeptResolver.resolveCurrentParkDeptId()).thenReturn(2001L);
        when(pipelineMapper.selectList(any())).thenReturn(List.of());
        when(pipelineMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        int imported = service.importShpPipelines(List.of(first, duplicate));

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<Collection<GisPipeline>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineMapper).insertBatch(insertCaptor.capture(), eq(500));
        GisPipeline inserted = insertCaptor.getValue().iterator().next();
        assertThat(inserted).isSameAs(first);
        assertThat(inserted.getPipelineCode()).isEqualTo("WS501557_WS501558");
    }

    @Test
    void importShpPipelinesReturnsZeroForEmptyList() {
        assertThat(service.importShpPipelines(List.of())).isZero();
        verify(pipelineMapper, never()).insertBatch(anyCollection(), anyInt());
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        IGisInspectionRecordService inspectionRecordService() {
            return mock(IGisInspectionRecordService.class);
        }

        @Bean
        GisParkDeptResolver parkDeptResolver() {
            return mock(GisParkDeptResolver.class);
        }

        @Bean
        GisPipelineServiceImpl gisPipelineService(GisPipelineMapper pipelineMapper,
                                                  GisPipelineNodeMapper pipelineNodeMapper,
                                                  BusinessCodeService businessCodeService,
                                                  IGisInspectionRecordService inspectionRecordService,
                                                  GisParkDeptResolver parkDeptResolver) {
            return new GisPipelineServiceImpl(pipelineMapper, pipelineNodeMapper, businessCodeService,
                inspectionRecordService, parkDeptResolver);
        }
    }
}
