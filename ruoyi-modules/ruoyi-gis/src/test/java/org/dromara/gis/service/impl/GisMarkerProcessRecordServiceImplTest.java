package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMarkerProcessRecord;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.mapper.GisMarkerProcessRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS标注处理记录服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMarkerProcessRecordServiceImplTest.TestConfig.class)
class GisMarkerProcessRecordServiceImplTest {

    @jakarta.annotation.Resource
    private GisMarkerProcessRecordMapper recordMapper;

    @jakarta.annotation.Resource
    private GisMarkerProcessRecordServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(recordMapper);
    }

    @Test
    void insertByBoPersistsRecordWithoutMarkerServiceDependency() {
        when(recordMapper.insert(any(GisMarkerProcessRecord.class))).thenReturn(1);
        GisMarkerProcessRecordBo bo = buildBo();
        bo.setBeforeStatus("PENDING");
        bo.setProcessUserId(null);
        bo.setProcessTime(null);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getUserId).thenReturn(9001L);

            Boolean result = service.insertByBo(bo);

            assertThat(result).isTrue();
            ArgumentCaptor<GisMarkerProcessRecord> captor = ArgumentCaptor.forClass(GisMarkerProcessRecord.class);
            verify(recordMapper).insert(captor.capture());
            assertThat(captor.getValue().getMarkerId()).isEqualTo(1L);
            assertThat(captor.getValue().getBeforeStatus()).isEqualTo("PENDING");
            assertThat(captor.getValue().getAfterStatus()).isEqualTo("PROCESSING");
            assertThat(captor.getValue().getProcessUserId()).isEqualTo(9001L);
            assertThat(captor.getValue().getProcessTime()).isNotNull();
        }
    }

    @Test
    void insertByBoRejectsNullRecord() {
        assertThatThrownBy(() -> service.insertByBo(null))
            .isInstanceOf(ServiceException.class)
            .hasMessage("处理记录不能为空");

        verify(recordMapper, never()).insert(any(GisMarkerProcessRecord.class));
    }

    @Test
    void insertByBoRejectsMissingMarkerId() {
        GisMarkerProcessRecordBo bo = buildBo();
        bo.setMarkerId(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("标注点ID不能为空");
    }

    @Test
    void insertByBoRejectsMissingProcessContent() {
        GisMarkerProcessRecordBo bo = buildBo();
        bo.setProcessContent(" ");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("处理内容不能为空");
    }

    @Test
    void insertByBoRejectsInvalidAfterStatus() {
        GisMarkerProcessRecordBo bo = buildBo();
        bo.setAfterStatus("BAD");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("处理后状态不正确");
    }

    private GisMarkerProcessRecordBo buildBo() {
        GisMarkerProcessRecordBo bo = new GisMarkerProcessRecordBo();
        bo.setMarkerId(1L);
        bo.setProcessUserId(100L);
        bo.setProcessTime(LocalDateTime.of(2026, 6, 22, 11, 0));
        bo.setProcessContent("已派发处理");
        bo.setProcessResult("转处理中");
        bo.setAfterStatus("PROCESSING");
        bo.setRemark("现场核查");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMarkerProcessRecordMapper recordMapper() {
            return mock(GisMarkerProcessRecordMapper.class);
        }

        @Bean
        GisMarkerProcessRecordServiceImpl gisMarkerProcessRecordService(GisMarkerProcessRecordMapper recordMapper) {
            return new GisMarkerProcessRecordServiceImpl(recordMapper);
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
