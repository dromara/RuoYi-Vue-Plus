package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBoToGisPipelineNodeMapper;
import org.dromara.gis.domain.bo.GisPipelineNodeBoToGisPipelineNodeMapperImpl;
import org.dromara.gis.domain.vo.GisPipelineNodeVoToGisPipelineNodeMapper;
import org.dromara.gis.domain.vo.GisPipelineNodeVoToGisPipelineNodeMapperImpl;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.system.api.BusinessCodeService;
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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS排水节点服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisPipelineNodeServiceImplTest.TestConfig.class)
class GisPipelineNodeServiceImplTest {

    @Autowired
    private GisPipelineNodeMapper pipelineNodeMapper;

    @Autowired
    private GisPipelineMapper pipelineMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisPipelineNodeServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(pipelineNodeMapper, pipelineMapper, relationResponseAssembler);
    }

    @Test
    void insertByBoRejectsDuplicateNodeCode() {
        GisPipelineNodeBo bo = buildBo();
        when(pipelineNodeMapper.existsByNodeCode("PN-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点编号已存在");

        verify(pipelineNodeMapper, never()).insert(any(GisPipelineNode.class));
    }

    @Test
    void insertByBoRejectsInvalidNodeType() {
        GisPipelineNodeBo bo = buildBo();
        bo.setNodeType("UNKNOWN");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点类型不合法");

        verify(pipelineNodeMapper, never()).insert(any(GisPipelineNode.class));
    }

    @Test
    void insertByBoAcceptsPipelineEndpointNodeType() {
        GisPipelineNodeBo bo = buildBo();
        bo.setNodeType("PIPELINE_ENDPOINT");
        bo.setPipelineNodeName("一号管网起点");
        bo.setWellDepth(null);
        bo.setPipeDiameter(null);
        bo.setInletCount(null);
        bo.setOutletCount(null);
        when(pipelineNodeMapper.existsByNodeCode("PN-001", null)).thenReturn(false);
        when(pipelineNodeMapper.insert(any(GisPipelineNode.class))).thenAnswer(invocation -> {
            GisPipelineNode node = invocation.getArgument(0);
            node.setNodeId(15L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getNodeId()).isEqualTo(15L);
    }

    @Test
    void insertByBoRejectsNegativeInletCount() {
        GisPipelineNodeBo bo = buildBo();
        bo.setInletCount(-1);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("接入管数量不能为负数");

        verify(pipelineNodeMapper, never()).insert(any(GisPipelineNode.class));
    }

    @Test
    void insertByBoWritesIdAfterInsert() {
        GisPipelineNodeBo bo = buildBo();
        when(pipelineNodeMapper.existsByNodeCode("PN-001", null)).thenReturn(false);
        when(pipelineNodeMapper.insert(any(GisPipelineNode.class))).thenAnswer(invocation -> {
            GisPipelineNode node = invocation.getArgument(0);
            node.setNodeId(14L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getNodeId()).isEqualTo(14L);
    }

    @Test
    void queryListEnrichesRelationObjects() {
        GisPipelineNodeVo vo = new GisPipelineNodeVo();
        when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of(vo));

        List<GisPipelineNodeVo> result = service.queryList(new GisPipelineNodeBo());

        assertThat(result).containsExactly(vo);
        verify(relationResponseAssembler).enrichPipelineNodes(result);
    }

    @Test
    void deleteWithValidByIdsRejectsReferencedEndpointNode() {
        GisPipelineNode node = new GisPipelineNode();
        node.setNodeId(1L);
        node.setNodeCode("PN-001");
        when(pipelineNodeMapper.selectByIds(List.of(1L))).thenReturn(List.of(node));
        when(pipelineMapper.existsByEndpointNodeCode("PN-001")).thenReturn(true);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("节点已被管网引用，不允许删除");

        verify(pipelineNodeMapper, never()).deleteByIds(anyCollection());
    }

    private GisPipelineNodeBo buildBo() {
        GisPipelineNodeBo bo = new GisPipelineNodeBo();
        bo.setDeptId(10L);
        bo.setNodeCode("PN-001");
        bo.setPipelineNodeName("测试检查井");
        bo.setNodeType("INSPECTION_WELL");
        bo.setDeptId(1761000000000000101L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setWellDepth(3.5D);
        bo.setPipeDiameter(600D);
        bo.setInletCount(1);
        bo.setOutletCount(1);
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisPipelineNodeMapper pipelineNodeMapper() {
            return mock(GisPipelineNodeMapper.class);
        }

        @Bean
        GisPipelineMapper pipelineMapper() {
            return mock(GisPipelineMapper.class);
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
        GisPipelineNodeServiceImpl gisPipelineNodeService(GisPipelineNodeMapper pipelineNodeMapper,
                                                          GisPipelineMapper pipelineMapper,
                                                          GisRelationResponseAssembler relationResponseAssembler,
                                                          BusinessCodeService businessCodeService,
                                                          GisExcelImportService excelImportService) {
            return new GisPipelineNodeServiceImpl(pipelineNodeMapper, pipelineMapper, relationResponseAssembler, businessCodeService, excelImportService);
        }

        @Bean
        GisExcelImportService excelImportService() {
            return mock(GisExcelImportService.class);
        }

        @Bean
        GisPipelineNodeBoToGisPipelineNodeMapper gisPipelineNodeBoToGisPipelineNodeMapper() {
            return new GisPipelineNodeBoToGisPipelineNodeMapperImpl();
        }

        @Bean
        GisPipelineNodeVoToGisPipelineNodeMapper gisPipelineNodeVoToGisPipelineNodeMapper() {
            return new GisPipelineNodeVoToGisPipelineNodeMapperImpl();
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
