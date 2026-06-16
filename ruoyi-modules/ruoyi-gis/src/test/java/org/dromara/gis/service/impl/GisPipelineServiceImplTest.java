package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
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
 * GIS管网服务测试。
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
    private GisPipelineNodeMapper pipelineNodeMapper;

    @Autowired
    private GisPipelineServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(pipelineMapper, pipelineNodeMapper);
    }

    @Test
    void deleteWithValidByIdsRejectsNodeAssociatedPipeline() {
        when(pipelineNodeMapper.countByPipelineId(3L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(3L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("管网存在关联数据，不允许删除");

        verify(pipelineMapper, never()).deleteByIds(any());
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
        GisPipelineServiceImpl gisPipelineService(
            GisPipelineMapper pipelineMapper,
            GisPipelineNodeMapper pipelineNodeMapper
        ) {
            return new GisPipelineServiceImpl(pipelineMapper, pipelineNodeMapper);
        }
    }
}
