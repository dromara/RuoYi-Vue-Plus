package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.bo.GisOutfallBoToGisOutfallMapper;
import org.dromara.gis.domain.bo.GisOutfallBoToGisOutfallMapperImpl;
import org.dromara.gis.domain.vo.GisOutfallVoToGisOutfallMapper;
import org.dromara.gis.domain.vo.GisOutfallVoToGisOutfallMapperImpl;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisOutfallTopologyResultMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS排口服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisOutfallServiceImplTest.TestConfig.class)
class GisOutfallServiceImplTest {

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisOutfallServiceImpl service;

    @BeforeAll
    static void initMyBatisPlusTableInfo() {
        GisTestMyBatisPlusUtils.initTableInfo(GisOutfall.class);
    }

    @BeforeEach
    void resetMock() {
        reset(outfallMapper, relationResponseAssembler);
    }

    @Test
    void insertByBoRejectsDuplicateOutfallCode() {
        GisOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口编号已存在");

        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void insertByBoRejectsInvalidOutfallType() {
        GisOutfallBo bo = buildBo();
        bo.setOutfallType("UNKNOWN");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排口类型不合法");

        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void insertByBoRejectsLongitudeWithoutLatitude() {
        GisOutfallBo bo = buildBo();
        bo.setLatitude(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经纬度必须同时填写");

        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void insertByBoRejectsBlankNodeCode() {
        GisOutfallBo bo = buildBo();
        bo.setOutfallNodeCode(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点编号不能为空");

        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void insertByBoRejectsDuplicateNodeCode() {
        GisOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(outfallMapper.existsByOutfallNodeCode("NODE-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点编号已存在");

        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void insertByBoAllowsUniqueNodeCode() {
        GisOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(outfallMapper.existsByOutfallNodeCode("NODE-001", null)).thenReturn(false);
        when(outfallMapper.insert(any(GisOutfall.class))).thenReturn(1);

        assertThat(service.insertByBo(bo)).isTrue();
        verify(outfallMapper).insert(any(GisOutfall.class));
    }

    @Test
    void updateByBoRejectsDuplicateNodeCode() {
        GisOutfallBo bo = buildBo();
        bo.setOutfallId(7L);
        when(outfallMapper.existsByOutfallNodeCode("NODE-001", 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点编号已存在");

        verify(outfallMapper, never()).updateById(any(GisOutfall.class));
    }

    @Test
    void insertByBoWritesIdAfterInsert() {
        GisOutfallBo bo = buildBo();
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(outfallMapper.insert(any(GisOutfall.class))).thenAnswer(invocation -> {
            GisOutfall outfall = invocation.getArgument(0);
            outfall.setOutfallId(11L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getOutfallId()).isEqualTo(11L);
    }

    @Test
    void importByBoUpdatesExistingOutfallByTrimmedCode() {
        GisOutfallBo bo = buildBo();
        bo.setOutfallCode("  OF-001  ");
        GisOutfall existing = new GisOutfall();
        existing.setOutfallId(9L);
        existing.setOutfallCode("OF-001");
        when(outfallMapper.selectByOutfallCode("OF-001")).thenReturn(existing);
        when(outfallMapper.updateById(any(GisOutfall.class))).thenReturn(1);

        Boolean result = service.importByBo(bo);

        assertThat(result).isTrue();
        var captor = forClass(GisOutfall.class);
        verify(outfallMapper).updateById(captor.capture());
        assertThat(captor.getValue().getOutfallId()).isEqualTo(9L);
        assertThat(captor.getValue().getOutfallCode()).isEqualTo("OF-001");
        verify(outfallMapper, never()).insert(any(GisOutfall.class));
    }

    @Test
    void importByBoInsertsWhenOutfallCodeDoesNotExist() {
        GisOutfallBo bo = buildBo();
        when(outfallMapper.selectByOutfallCode("OF-001")).thenReturn(null);
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(outfallMapper.insert(any(GisOutfall.class))).thenReturn(1);

        Boolean result = service.importByBo(bo);

        assertThat(result).isTrue();
        verify(outfallMapper).insert(any(GisOutfall.class));
        verify(outfallMapper, never()).updateById(any(GisOutfall.class));
    }

    @Test
    void importByBoUpdatesTheLaterRowForDuplicateCode() {
        GisOutfallBo first = buildBo();
        GisOutfallBo second = buildBo();
        second.setOutfallName("第二行排口");
        GisOutfall created = new GisOutfall();
        created.setOutfallId(12L);
        when(outfallMapper.selectByOutfallCode("OF-001"))
            .thenReturn(null, created);
        when(outfallMapper.existsByOutfallCode("OF-001", null)).thenReturn(false);
        when(outfallMapper.insert(any(GisOutfall.class))).thenAnswer(invocation -> {
            GisOutfall entity = invocation.getArgument(0);
            entity.setOutfallId(12L);
            return 1;
        });
        when(outfallMapper.updateById(any(GisOutfall.class))).thenReturn(1);

        assertThat(service.importByBo(first)).isTrue();
        assertThat(service.importByBo(second)).isTrue();

        var captor = forClass(GisOutfall.class);
        verify(outfallMapper).updateById(captor.capture());
        assertThat(captor.getValue().getOutfallId()).isEqualTo(12L);
        assertThat(captor.getValue().getOutfallName()).isEqualTo("第二行排口");
    }

    @Test
    void queryListSupportsTargetTypeAndMultipleTargetIds() {
        GisOutfallBo bo = new GisOutfallBo();
        bo.setTargetType("COMPANY");
        bo.setTargetIds(List.of(1L, 2L));

        service.queryList(bo);

        var wrapperCaptor = forClass(com.baomidou.mybatisplus.core.conditions.Wrapper.class);
        verify(outfallMapper).selectVoList(wrapperCaptor.capture());
        String sqlSegment = wrapperCaptor.getValue().getCustomSqlSegment();
        assertThat(sqlSegment).contains("target_type =");
        assertThat(sqlSegment).contains("target_id IN");
    }

    @Test
    void queryListSupportsNodeCodeFilter() {
        GisOutfallBo bo = new GisOutfallBo();
        bo.setOutfallNodeCode("NODE-001");

        service.queryList(bo);

        var wrapperCaptor = forClass(com.baomidou.mybatisplus.core.conditions.Wrapper.class);
        verify(outfallMapper).selectVoList(wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getCustomSqlSegment()).contains("outfall_node_code =");
    }

    @Test
    void queryListEnrichesRelationObjects() {
        GisOutfallVo vo = new GisOutfallVo();
        when(outfallMapper.selectVoList(any())).thenReturn(List.of(vo));

        List<GisOutfallVo> result = service.queryList(new GisOutfallBo());

        assertThat(result).containsExactly(vo);
        verify(relationResponseAssembler).enrichOutfalls(result);
    }

    private GisOutfallBo buildBo() {
        GisOutfallBo bo = new GisOutfallBo();
        bo.setDeptId(10L);
        bo.setOutfallCode("OF-001");
        bo.setOutfallName("测试排口");
        bo.setOutfallNodeCode("NODE-001");
        bo.setTargetType("COMPANY");
        bo.setTargetId(1L);
        bo.setDeptId(1761000000000000101L);
        bo.setOutfallType("RAIN");
        bo.setDischargeType("CONTINUOUS");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setPipeDiameter(800D);
        bo.setDesignDischarge(1200D);
        bo.setPermittedDischarge(1000D);
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
        }

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisOutfallTopologyResultMapper outfallTopologyResultMapper() {
            return mock(GisOutfallTopologyResultMapper.class);
        }

        @Bean
        GisOutfallTopologyAnalysisService topologyAnalysisService(GisOutfallMapper outfallMapper,
                                                                   GisPipelineMapper pipelineMapper,
                                                                   GisEnterpriseMapper enterpriseMapper,
                                                                   GisPipelineNodeMapper pipelineNodeMapper,
                                                                   GisRelationResponseAssembler relationResponseAssembler,
                                                                   GisOutfallTopologyResultMapper outfallTopologyResultMapper) {
            return new GisOutfallTopologyAnalysisService(outfallTopologyResultMapper, outfallMapper, pipelineMapper,
                enterpriseMapper, pipelineNodeMapper, relationResponseAssembler);
        }

        @Bean
        GisOutfallServiceImpl gisOutfallService(GisOutfallMapper outfallMapper,
                                                GisRelationResponseAssembler relationResponseAssembler,
                                                BusinessCodeService businessCodeService,
                                                GisOutfallTopologyAnalysisService topologyAnalysisService) {
            return new GisOutfallServiceImpl(outfallMapper, relationResponseAssembler, businessCodeService,
                topologyAnalysisService);
        }

        @Bean
        GisOutfallBoToGisOutfallMapper gisOutfallBoToGisOutfallMapper() {
            return new GisOutfallBoToGisOutfallMapperImpl();
        }

        @Bean
        GisOutfallVoToGisOutfallMapper gisOutfallVoToGisOutfallMapper() {
            return new GisOutfallVoToGisOutfallMapperImpl();
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
