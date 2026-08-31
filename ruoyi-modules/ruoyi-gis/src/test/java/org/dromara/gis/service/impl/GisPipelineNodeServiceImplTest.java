package org.dromara.gis.service.impl;

import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.GisPipelineNodeBoToGisPipelineNodeMapper;
import org.dromara.gis.domain.bo.GisPipelineNodeBoToGisPipelineNodeMapperImpl;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVoToGisPipelineNodeMapper;
import org.dromara.gis.domain.vo.GisPipelineNodeVoToGisPipelineNodeMapperImpl;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.api.DeptService;
import org.dromara.system.api.domain.DeptDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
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
    private DeptService deptService;

    @Autowired
    private GisPipelineNodeServiceImpl service;

    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisPipelineNode.class);
        reset(pipelineNodeMapper, pipelineMapper, relationResponseAssembler, deptService);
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

    @Test
    void importExcelRowsSplitsExistingAndNewNodesByNodeCode() {
        GisPipelineNode existing = new GisPipelineNode();
        existing.setNodeId(88L);
        existing.setNodeCode("PN-001");
        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of(existing));
        when(pipelineNodeMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(pipelineNodeMapper.updateBatchById(anyCollection(), anyInt())).thenReturn(true);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(List.of(
                pipelineNodeExcelBo("PN-001"),
                pipelineNodeExcelBo("PN-002")
            ));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipelineNode>> updateCaptor = ArgumentCaptor.forClass(Collection.class);
        ArgumentCaptor<Collection<GisPipelineNode>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineNodeMapper).updateBatchById(updateCaptor.capture(), eq(500));
        verify(pipelineNodeMapper).insertBatch(insertCaptor.capture(), eq(500));
        verify(pipelineNodeMapper, never()).updateById(any(GisPipelineNode.class));
        verify(pipelineNodeMapper, never()).insert(any(GisPipelineNode.class));
        GisPipelineNode updated = updateCaptor.getValue().iterator().next();
        assertThat(updated.getNodeId()).isEqualTo(88L);
        assertThat(updated.getNodeCode()).isEqualTo("PN-001");
        assertThat(updated.getPipelineNodeName()).isEqualTo("检查井");
        assertThat(updated.getDeptId()).isEqualTo(2001L);
        assertThat(updated.getStatus()).isEqualTo("0");
        assertThat(updated.getCreateBy()).isNull();
        assertThat(updated.getCreateDept()).isNull();
        assertThat(updated.getCreateTime()).isNull();
        assertThat(updated.getUpdateBy()).isNull();
        assertThat(updated.getUpdateTime()).isNull();
        assertThat(updated.getDelFlag()).isNull();
        GisPipelineNode inserted = insertCaptor.getValue().iterator().next();
        assertThat(inserted.getNodeCode()).isEqualTo("PN-002");
        assertThat(inserted.getDeptId()).isEqualTo(2001L);
        assertThat(inserted.getStatus()).isEqualTo("0");
        assertThat(inserted.getCreateBy()).isNull();
        assertThat(inserted.getCreateDept()).isNull();
        assertThat(inserted.getCreateTime()).isNull();
        assertThat(inserted.getUpdateBy()).isNull();
        assertThat(inserted.getUpdateTime()).isNull();
        assertThat(inserted.getDelFlag()).isNull();
    }

    @Test
    void importExcelRowsProcessesLargeRowsInPartitions() {
        List<PipelineNodeExcelBo> rows = new java.util.ArrayList<>();
        for (int i = 0; i < 501; i++) {
            rows.add(pipelineNodeExcelBo("PN-" + i));
        }
        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            Boolean result = service.importExcelRows(rows);

            assertThat(result).isTrue();
        }

        verify(pipelineNodeMapper, times(2)).selectList(any());
        verify(pipelineNodeMapper, times(2)).insertBatch(anyCollection(), eq(500));
        verify(pipelineNodeMapper, never()).updateBatchById(anyCollection(), anyInt());
    }

    @Test
    void importExcelRowsUsesNearestRegionAncestorAsParkDeptId() {
        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);
        when(deptService.selectDeptDtoById(3003L)).thenReturn(dept(3003L, 2001L, "enterprise"));
        when(deptService.selectDeptDtoById(2001L)).thenReturn(dept(2001L, 1000L, "region"));

        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(3003L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("enterprise");

            Boolean result = service.importExcelRows(List.of(pipelineNodeExcelBo("PN-REGION")));

            assertThat(result).isTrue();
        }

        ArgumentCaptor<Collection<GisPipelineNode>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineNodeMapper).insertBatch(insertCaptor.capture(), eq(500));
        assertThat(insertCaptor.getValue().iterator().next().getDeptId()).isEqualTo(2001L);
    }

    @Test
    void importShpNodesSkipsExistingCodesAndFillsDeptAndStatus() {
        GisPipelineNode existing = new GisPipelineNode();
        existing.setNodeId(1L);
        existing.setNodeCode("WS501556");

        GisPipelineNode fresh = new GisPipelineNode();
        fresh.setNodeCode("WS501557");

        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of(existing));
        when(pipelineNodeMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        int imported;
        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            imported = service.importShpNodes(List.of(existing, fresh));
        }

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<Collection<GisPipelineNode>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineNodeMapper).insertBatch(insertCaptor.capture(), eq(500));
        List<GisPipelineNode> inserted = List.copyOf(insertCaptor.getValue());
        assertThat(inserted).extracting(GisPipelineNode::getNodeCode).containsExactly("WS501557");
        assertThat(inserted.get(0).getDeptId()).isEqualTo(2001L);
        assertThat(inserted.get(0).getStatus()).isEqualTo(SystemConstants.NORMAL);
    }

    @Test
    void importShpNodesDeduplicatesBatchCodes() {
        GisPipelineNode first = new GisPipelineNode();
        first.setNodeCode("WS501557");
        GisPipelineNode duplicate = new GisPipelineNode();
        duplicate.setNodeCode("WS501557");

        when(pipelineNodeMapper.selectList(any())).thenReturn(List.of());
        when(pipelineNodeMapper.insertBatch(anyCollection(), anyInt())).thenReturn(true);

        int imported;
        try (MockedStatic<LoginHelper> loginHelper = mockStatic(LoginHelper.class)) {
            loginHelper.when(LoginHelper::getDeptId).thenReturn(2001L);
            loginHelper.when(LoginHelper::getDeptCategory).thenReturn("region");

            imported = service.importShpNodes(List.of(first, duplicate));
        }

        assertThat(imported).isEqualTo(1);
        ArgumentCaptor<Collection<GisPipelineNode>> insertCaptor = ArgumentCaptor.forClass(Collection.class);
        verify(pipelineNodeMapper).insertBatch(insertCaptor.capture(), eq(500));
        GisPipelineNode inserted = insertCaptor.getValue().iterator().next();
        assertThat(inserted).isSameAs(first);
        assertThat(inserted.getNodeCode()).isEqualTo("WS501557");
    }

    @Test
    void importShpNodesReturnsZeroForEmptyList() {
        assertThat(service.importShpNodes(List.of())).isZero();
        verify(pipelineNodeMapper, never()).insertBatch(anyCollection(), anyInt());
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

    private PipelineNodeExcelBo pipelineNodeExcelBo() {
        return pipelineNodeExcelBo("PN-001");
    }

    private PipelineNodeExcelBo pipelineNodeExcelBo(String pointNo) {
        PipelineNodeExcelBo bo = new PipelineNodeExcelBo();
        bo.setPointNo(pointNo);
        bo.setAnnex("检查井");
        bo.setType("INSPECTION_WELL");
        bo.setX(118.796877D);
        bo.setY(32.060255D);
        bo.setWellDepth(3.5D);
        bo.setCoverSize(700D);
        bo.setGroundElevation(12.3D);
        return bo;
    }

    private DeptDTO dept(Long deptId, Long parentId, String deptCategory) {
        DeptDTO vo = new DeptDTO();
        vo.setDeptId(deptId);
        vo.setParentId(parentId);
        vo.setDeptCategory(deptCategory);
        return vo;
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
        DeptService deptService() {
            return mock(DeptService.class);
        }

        @Bean
        GisPipelineNodeServiceImpl gisPipelineNodeService(GisPipelineNodeMapper pipelineNodeMapper,
                                                          GisPipelineMapper pipelineMapper,
                                                          GisRelationResponseAssembler relationResponseAssembler,
                                                          BusinessCodeService businessCodeService,
                                                          GisParkDeptResolver parkDeptResolver,
                                                          IGisInspectionRecordService inspectionRecordService) {
            return new GisPipelineNodeServiceImpl(pipelineNodeMapper, pipelineMapper, relationResponseAssembler,
                businessCodeService, parkDeptResolver, inspectionRecordService);
        }

        @Bean
        IGisInspectionRecordService inspectionRecordService() {
            return mock(IGisInspectionRecordService.class);
        }

        @Bean
        GisParkDeptResolver gisParkDeptResolver(DeptService deptService) {
            return new GisParkDeptResolver(deptService);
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
