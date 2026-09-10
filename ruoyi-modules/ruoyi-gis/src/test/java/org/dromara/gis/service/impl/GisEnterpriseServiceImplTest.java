package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapper;
import org.dromara.gis.domain.bo.GisEnterpriseBoToGisEnterpriseMapperImpl;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapper;
import org.dromara.gis.domain.vo.GisEnterpriseVoToGisEnterpriseMapperImpl;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.dromara.gis.mapper.GisTopologyEdgeMapper;
import org.dromara.gis.service.GisAuditLogService;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS排水户信息服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisEnterpriseServiceImplTest.TestConfig.class)
public class GisEnterpriseServiceImplTest {

    @Autowired
    private GisEnterpriseMapper enterpriseMapper;

    @Autowired
    private GisOutfallMapper outfallMapper;

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisEnterpriseArchiveMapper archiveMapper;

    @Autowired
    private GisDeviceBindMapper deviceBindMapper;

    @Autowired
    private BusinessCodeService businessCodeService;

    @Autowired
    private GisEnterpriseServiceImpl service;

    @BeforeEach
    public void resetMock() {
        reset(enterpriseMapper, outfallMapper, emergencyPoolMapper, archiveMapper, deviceBindMapper, businessCodeService);
    }

    @Test
    public void insertByBoRejectsDuplicateEnterpriseCode() {
        GisEnterpriseBo bo = buildBo();
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户编号已存在");

        verify(enterpriseMapper, never()).insert(any(GisEnterprise.class));
    }

    @Test
    public void insertByBoRejectsLongitudeWithoutLatitude() {
        GisEnterpriseBo bo = buildBo();
        bo.setLatitude(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经纬度必须同时填写");

        verify(enterpriseMapper, never()).insert(any(GisEnterprise.class));
    }

    @Test
    public void insertByBoDoesNotSynchronizeSpatialFeatureInPhaseOne() {
        GisEnterpriseBo bo = buildBo();
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenAnswer(invocation -> {
            GisEnterprise enterprise = invocation.getArgument(0);
            enterprise.setEnterpriseId(1L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
    }

    @Test
    public void insertByBoGeneratesEnterpriseCodeWhenBlank() {
        GisEnterpriseBo bo = buildBo();
        bo.setEnterpriseCode(null);
        when(businessCodeService.generateCode("enterprise", Map.of())).thenReturn("ENT-20260624-0001");
        when(enterpriseMapper.existsByEnterpriseCode("ENT-20260624-0001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).insert(captor.capture());
        assertThat(captor.getValue().getEnterpriseCode()).isEqualTo("ENT-20260624-0001");
        assertThat(captor.getValue().getEnterpriseType()).isEqualTo("COMPANY");
    }

    @Test
    public void insertByBoGeneratesEnterpriseCodeWhenSubmittedCodeMatchesPreview() {
        GisEnterpriseBo bo = buildBo();
        bo.setEnterpriseCode("NO-20260625-000001");
        when(businessCodeService.previewCode("enterprise", Map.of())).thenReturn("NO-20260625-000001");
        when(businessCodeService.generateCode("enterprise", Map.of())).thenReturn("NO-20260625-000001");
        when(enterpriseMapper.existsByEnterpriseCode("NO-20260625-000001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(businessCodeService).generateCode("enterprise", Map.of());
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).insert(captor.capture());
        assertThat(captor.getValue().getEnterpriseCode()).isEqualTo("NO-20260625-000001");
    }

    @Test
    public void insertByBoSkipsGeneratedEnterpriseCodeWhenSequenceLagsBehindExistingData() {
        GisEnterpriseBo bo = buildBo();
        bo.setEnterpriseCode("NO-20260625-000001");
        when(businessCodeService.previewCode("enterprise", Map.of())).thenReturn("NO-20260625-000001");
        when(businessCodeService.generateCode("enterprise", Map.of()))
            .thenReturn("NO-20260625-000001", "NO-20260625-000002");
        when(enterpriseMapper.existsByEnterpriseCode("NO-20260625-000001", null)).thenReturn(true);
        when(enterpriseMapper.existsByEnterpriseCode("NO-20260625-000002", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(businessCodeService, times(2)).generateCode("enterprise", Map.of());
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).insert(captor.capture());
        assertThat(captor.getValue().getEnterpriseCode()).isEqualTo("NO-20260625-000002");
    }

    @Test
    public void insertByBoAllowsNullEnterpriseCodeWhenRuleMissing() {
        GisEnterpriseBo bo = buildBo();
        bo.setEnterpriseCode(null);
        when(businessCodeService.generateCode("enterprise", Map.of())).thenReturn(null);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).insert(captor.capture());
        assertThat(captor.getValue().getEnterpriseCode()).isNull();
        verify(enterpriseMapper, never()).existsByEnterpriseCode(any(), any());
    }

    @Test
    public void importByBoUpdatesExistingEnterpriseByTrimmedName() {
        GisEnterpriseBo bo = buildBo();
        bo.setEnterpriseName("  南京测试排水户  ");
        GisEnterprise existing = new GisEnterprise();
        existing.setEnterpriseId(9L);
        existing.setEnterpriseName("南京测试排水户");
        when(enterpriseMapper.selectByEnterpriseName("南京测试排水户")).thenReturn(existing);
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.importByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).updateById(captor.capture());
        assertThat(captor.getValue().getEnterpriseId()).isEqualTo(9L);
        assertThat(captor.getValue().getEnterpriseName()).isEqualTo("南京测试排水户");
        verify(enterpriseMapper, never()).insert(any(GisEnterprise.class));
    }

    @Test
    public void importByBoInsertsWhenEnterpriseNameDoesNotExist() {
        GisEnterpriseBo bo = buildBo();
        when(enterpriseMapper.selectByEnterpriseName("南京测试排水户")).thenReturn(null);
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.importByBo(bo);

        assertThat(result).isTrue();
        verify(enterpriseMapper).insert(any(GisEnterprise.class));
        verify(enterpriseMapper, never()).updateById(any(GisEnterprise.class));
    }

    @Test
    public void importByBoUpdatesTheLaterRowForDuplicateName() {
        GisEnterpriseBo first = buildBo();
        GisEnterpriseBo second = buildBo();
        second.setAddress("第二行地址");
        GisEnterprise created = new GisEnterprise();
        created.setEnterpriseId(12L);
        when(enterpriseMapper.selectByEnterpriseName("南京测试排水户"))
            .thenReturn(null, created);
        when(enterpriseMapper.existsByEnterpriseCode("ENT-001", null)).thenReturn(false);
        when(enterpriseMapper.existsByCreditCode("91320100MA001", null)).thenReturn(false);
        when(enterpriseMapper.insert(any(GisEnterprise.class))).thenAnswer(invocation -> {
            GisEnterprise entity = invocation.getArgument(0);
            entity.setEnterpriseId(12L);
            return 1;
        });
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);

        assertThat(service.importByBo(first)).isTrue();
        assertThat(service.importByBo(second)).isTrue();

        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).updateById(captor.capture());
        assertThat(captor.getValue().getEnterpriseId()).isEqualTo(12L);
        assertThat(captor.getValue().getAddress()).isEqualTo("第二行地址");
    }

    @Test
    public void deleteWithValidByIdsRejectsAssociatedEnterprise() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        when(enterpriseMapper.selectByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsEmergencyPoolAssociatedEnterprise() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        when(enterpriseMapper.selectByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsArchiveAssociatedEnterprise() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        when(enterpriseMapper.selectByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRejectsDeviceBindAssociatedEnterprise() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        when(enterpriseMapper.selectByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(deviceBindMapper.countEnabledByTarget("ENTERPRISE", 1L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(1L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("排水户存在关联数据，不允许删除");

        verify(enterpriseMapper, never()).deleteByIds(any());
    }

    @Test
    public void deleteWithValidByIdsRecyclesEnterpriseCodeAfterDelete() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(deviceBindMapper.countEnabledByTarget("ENTERPRISE", 1L)).thenReturn(0L);
        when(enterpriseMapper.selectByIds(List.of(1L))).thenReturn(List.of(enterprise));
        when(enterpriseMapper.deleteByIds(List.of(1L))).thenReturn(1);

        Boolean result = service.deleteWithValidByIds(List.of(1L), true);

        assertThat(result).isTrue();
        verify(businessCodeService).recycleCode("enterprise", "ENT-001");
    }

    @Test
    public void deleteWithValidByIdsDeletesOnlyPermissionVisibleEnterpriseIds() {
        GisEnterprise enterprise = new GisEnterprise();
        enterprise.setEnterpriseId(1L);
        enterprise.setEnterpriseCode("ENT-001");
        when(outfallMapper.countByEnterpriseTarget(1L)).thenReturn(0L);
        when(emergencyPoolMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(archiveMapper.countByEnterpriseId(1L)).thenReturn(0L);
        when(deviceBindMapper.countEnabledByTarget("ENTERPRISE", 1L)).thenReturn(0L);
        when(enterpriseMapper.selectByIds(List.of(1L, 2L))).thenReturn(List.of(enterprise));
        when(enterpriseMapper.deleteByIds(List.of(1L))).thenReturn(1);

        Boolean result = service.deleteWithValidByIds(List.of(1L, 2L), true);

        assertThat(result).isTrue();
        verify(enterpriseMapper).deleteByIds(List.of(1L));
        verify(enterpriseMapper, never()).deleteByIds(List.of(2L));
        verify(businessCodeService).recycleCode("enterprise", "ENT-001");
        verify(businessCodeService, never()).recycleCode("enterprise", "ENT-002");
    }

    @Test
    public void updateStatusUsesUpdateByIdToApplyDataPermission() {
        when(enterpriseMapper.updateById(any(GisEnterprise.class))).thenReturn(1);

        Boolean result = service.updateStatus(1L, "1");

        assertThat(result).isTrue();
        ArgumentCaptor<GisEnterprise> captor = ArgumentCaptor.forClass(GisEnterprise.class);
        verify(enterpriseMapper).updateById(captor.capture());
        assertThat(captor.getValue().getEnterpriseId()).isEqualTo(1L);
        assertThat(captor.getValue().getStatus()).isEqualTo("1");
    }

    private GisEnterpriseBo buildBo() {
        GisEnterpriseBo bo = new GisEnterpriseBo();
        bo.setDeptId(10L);
        bo.setEnterpriseCode("ENT-001");
        bo.setEnterpriseName("南京测试排水户");
        bo.setCreditCode("91320100MA001");
        bo.setIndustry("化工");
        bo.setDeptId(1761000000000000101L);
        bo.setAddress("南京市江北新区测试路1号");
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setCoordinateSystem("GCJ02");
        bo.setBoundaryJson("{\"type\":\"Polygon\",\"coordinates\":[]}");
        bo.setStatus("0");
        bo.setRemark("测试排水户");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisEnterpriseMapper enterpriseMapper() {
            return mock(GisEnterpriseMapper.class);
        }

        @Bean
        GisOutfallMapper outfallMapper() {
            return mock(GisOutfallMapper.class);
        }

        @Bean
        GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        @Bean
        GisEnterpriseArchiveMapper archiveMapper() {
            return mock(GisEnterpriseArchiveMapper.class);
        }

        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisEnterpriseServiceImpl gisEnterpriseService(
            GisEnterpriseMapper enterpriseMapper,
            GisOutfallMapper outfallMapper,
            GisEmergencyPoolMapper emergencyPoolMapper,
            GisEnterpriseArchiveMapper archiveMapper,
            GisDeviceBindMapper deviceBindMapper,
            BusinessCodeService businessCodeService,
            GisAuditLogService auditLogService
        ) {
            return new GisEnterpriseServiceImpl(
                enterpriseMapper,
                outfallMapper,
                emergencyPoolMapper,
                archiveMapper,
                deviceBindMapper,
                mock(GisRiverMapper.class),
                mock(GisMonitorDeviceMapper.class),
                mock(GisTopologyEdgeMapper.class),
                mock(GisParkDeptResolver.class),
                businessCodeService,
                auditLogService,
                JsonMapper.builder().build()
            );
        }

        @Bean
        GisAuditLogService gisAuditLogService() {
            return mock(GisAuditLogService.class);
        }

        @Bean
        GisEnterpriseBoToGisEnterpriseMapper gisEnterpriseBoToGisEnterpriseMapper() {
            return new GisEnterpriseBoToGisEnterpriseMapperImpl();
        }

        @Bean
        GisEnterpriseVoToGisEnterpriseMapper gisEnterpriseVoToGisEnterpriseMapper() {
            return new GisEnterpriseVoToGisEnterpriseMapperImpl();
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
