package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS管网运维记录服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineOperationRecordServiceImplTest.TestConfig.class)
class GisPipelineOperationRecordServiceImplTest {

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordMapper recordMapper;

    @jakarta.annotation.Resource
    private IGisPipelineService pipelineService;

    @jakarta.annotation.Resource
    private GisPipelineOperationRecordServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(recordMapper, pipelineService);
    }

    @Test
    void insertByBoPersistsRecordWithPipelineIdAndDefaultOperationTime() {
        when(pipelineService.queryById(1L)).thenReturn(pipelineVo());
        when(recordMapper.insert(any(GisPipelineOperationRecord.class))).thenReturn(1);
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationTime(null);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisPipelineOperationRecord> captor = ArgumentCaptor.forClass(GisPipelineOperationRecord.class);
        verify(recordMapper).insert(captor.capture());
        assertThat(captor.getValue().getPipelineId()).isEqualTo(1L);
        assertThat(captor.getValue().getOperationContent()).isEqualTo("清淤巡检");
        assertThat(captor.getValue().getOperationTime()).isNotNull();
    }

    @Test
    void insertByBoRejectsMissingContent() {
        GisPipelineOperationRecordBo bo = buildBo();
        bo.setOperationContent(" ");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("运维内容不能为空");
        verify(recordMapper, never()).insert(any(GisPipelineOperationRecord.class));
    }

    @Test
    void insertByBoRejectsMissingPipeline() {
        when(pipelineService.queryById(1L)).thenReturn(null);
        GisPipelineOperationRecordBo bo = buildBo();

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("管网不存在或无权访问");
    }

    private GisPipelineOperationRecordBo buildBo() {
        GisPipelineOperationRecordBo bo = new GisPipelineOperationRecordBo();
        bo.setPipelineId(1L);
        bo.setOperationTime(LocalDateTime.of(2026, 7, 14, 10, 0));
        bo.setOperationContent("清淤巡检");
        bo.setOperationUnit("运维一队");
        bo.setPrincipal("张三");
        bo.setSiteImageOssIds("1001,1002");
        return bo;
    }

    private GisPipelineVo pipelineVo() {
        GisPipelineVo vo = new GisPipelineVo();
        vo.setPipelineId(1L);
        vo.setPipelineName("雨水管网");
        return vo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineOperationRecordMapper recordMapper() {
            return mock(GisPipelineOperationRecordMapper.class);
        }

        @Bean
        IGisPipelineService pipelineService() {
            return mock(IGisPipelineService.class);
        }

        @Bean
        GisPipelineOperationRecordServiceImpl service(GisPipelineOperationRecordMapper recordMapper,
                                                      IGisPipelineService pipelineService) {
            return new GisPipelineOperationRecordServiceImpl(recordMapper, pipelineService);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
