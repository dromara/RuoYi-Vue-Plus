package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisInspectionRecord;
import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.domain.vo.GisMapFeatureDetailVo;
import org.dromara.gis.mapper.GisInspectionRecordMapper;
import org.dromara.gis.service.IGisMapService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS检测记录Service测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisInspectionRecordServiceImplTest.TestConfig.class)
class GisInspectionRecordServiceImplTest {

    @jakarta.annotation.Resource
    private GisInspectionRecordMapper mapper;

    @jakarta.annotation.Resource
    private IGisMapService mapService;

    @jakarta.annotation.Resource
    private GisInspectionRecordServiceImpl service;

    @BeforeEach
    void resetMocks() {
        reset(mapper, mapService);
    }

    @Test
    void insertRejectsDuplicateObjectRecord() {
        when(mapService.queryFeatureDetail(any())).thenReturn(featureDetail());
        when(mapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.insertByBo(nodeBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("该对象已存在检测记录，请修改原记录");
    }

    @Test
    void insertClearsPipelineOnlyFieldsForNodeRecord() {
        when(mapService.queryFeatureDetail(any())).thenReturn(featureDetail());
        when(mapper.selectCount(any())).thenReturn(0L);
        when(mapper.insert(any(GisInspectionRecord.class))).thenAnswer(invocation -> {
            GisInspectionRecord entity = invocation.getArgument(0);
            assertThat(entity.getNodeDefectTypes()).isEqualTo("LEAK,DETACH");
            assertThat(entity.getStructuralDefectNames()).isNull();
            assertThat(entity.getFunctionalDefectNames()).isNull();
            return 1;
        });

        assertThat(service.insertByBo(nodeBo())).isTrue();
        verify(mapper).insert(any(GisInspectionRecord.class));
    }

    @Test
    void updateRejectsChangingAssociatedObject() {
        GisInspectionRecord current = new GisInspectionRecord();
        current.setInspectionId(10L);
        current.setBizType("PIPELINE");
        current.setBizId(100L);
        when(mapper.selectById(10L)).thenReturn(current);

        GisInspectionRecordBo bo = nodeBo();
        bo.setInspectionId(10L);
        bo.setBizType("PIPELINE_NODE");

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("检测记录关联对象不允许修改");
    }

    private GisInspectionRecordBo nodeBo() {
        GisInspectionRecordBo bo = new GisInspectionRecordBo();
        bo.setBizType("PIPELINE_NODE");
        bo.setBizId(1L);
        bo.setNodeDefectTypes("LEAK,DETACH");
        bo.setStructuralDefectNames("CRACK");
        bo.setFunctionalDefectNames("BLOCK");
        return bo;
    }

    private GisMapFeatureDetailVo featureDetail() {
        GisMapFeatureDetailVo vo = new GisMapFeatureDetailVo();
        vo.setBizType("PIPELINE_NODE");
        vo.setBizId(1L);
        return vo;
    }

    @Configuration
    static class TestConfig {
        @Bean
        GisInspectionRecordMapper mapper() {
            return mock(GisInspectionRecordMapper.class);
        }

        @Bean
        IGisMapService mapService() {
            return mock(IGisMapService.class);
        }

        @Bean
        GisInspectionRecordServiceImpl service(GisInspectionRecordMapper mapper, IGisMapService mapService) {
            return new GisInspectionRecordServiceImpl(mapper, mapService);
        }

        @Bean
        io.github.linpeilie.Converter converter() {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }
    }
}
