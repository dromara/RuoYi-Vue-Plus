package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceBoToGisMonitorDeviceMapper;
import org.dromara.gis.domain.bo.GisMonitorDeviceBoToGisMonitorDeviceMapperImpl;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVoToGisMonitorDeviceMapper;
import org.dromara.gis.domain.vo.GisMonitorDeviceVoToGisMonitorDeviceMapperImpl;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.dromara.system.api.BusinessCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentCaptor.forClass;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * GIS监测设备服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMonitorDeviceServiceImplTest.TestConfig.class)
class GisMonitorDeviceServiceImplTest {

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisDeviceBindMapper deviceBindMapper;

    @Autowired
    private GisDeviceAccessConfigMapper accessConfigMapper;

    @Autowired
    private GisMonitorDeviceServiceImpl service;

    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceBind.class);
        reset(monitorDeviceMapper, deviceBindMapper, accessConfigMapper);
    }

    @Test
    void insertByBoRejectsDuplicateDeviceCode() {
        GisMonitorDeviceBo bo = buildBo();
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备编号已存在");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoRejectsInvalidDeviceType() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceType("UNKNOWN");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备类型不合法");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoAcceptsMultipleDeviceTypes() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceType("FLOW,WATER_QUALITY");
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoAcceptsMicroWaterQualityDeviceType() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceType("MICRO_WATER_QUALITY");
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoAcceptsMicroWaterQualityWithAnotherDeviceType() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceType("MICRO_WATER_QUALITY,WATER_QUALITY");
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoRejectsMissingBrand() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceBrand(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备品牌不能为空");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoRejectsMissingModel() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceModel(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备型号不能为空");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoPersistsDefaultAccessConfigId() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setAccessConfigId(300L);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        var deviceCaptor = forClass(GisMonitorDevice.class);
        verify(monitorDeviceMapper).insert(deviceCaptor.capture());
        assertThat(deviceCaptor.getValue().getAccessConfigId()).isEqualTo(300L);
    }

    @Test
    void insertByBoRejectsLongitudeWithoutLatitude() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setLatitude(null);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("经纬度必须同时填写");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
    }

    @Test
    void insertByBoWritesIdAfterInsert() {
        GisMonitorDeviceBo bo = buildBo();
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenAnswer(invocation -> {
            GisMonitorDevice device = invocation.getArgument(0);
            device.setDeviceId(21L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getDeviceId()).isEqualTo(21L);
    }

    @Test
    void queryByIdReturnsAllEnabledBindsAsBindTargets() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(21L);
        device.setAccessConfigId(300L);
        GisDeviceBindVo outfall = buildBindVo(21L, "OUTFALL", 31L, "一号排口", "OUT-001");
        GisDeviceBindVo river = buildBindVo(21L, "RIVER", 32L, "测试河道", "RIV-001");
        GisDeviceAccessConfigVo accessConfig = new GisDeviceAccessConfigVo();
        accessConfig.setConfigId(300L);
        accessConfig.setConfigName("默认MQTT接入");
        when(monitorDeviceMapper.selectVoById(21L)).thenReturn(device);
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of(outfall, river));
        when(accessConfigMapper.selectVoByIds(List.of(300L))).thenReturn(List.of(accessConfig));

        GisMonitorDeviceVo result = service.queryById(21L);

        assertThat(result.getBindTargets())
            .extracting("targetType", "targetId", "targetName", "targetCode")
            .containsExactly(
                org.assertj.core.groups.Tuple.tuple("OUTFALL", 31L, "一号排口", "OUT-001"),
                org.assertj.core.groups.Tuple.tuple("RIVER", 32L, "测试河道", "RIV-001"));
        assertThat(result.getAccessConfigName()).isEqualTo("默认MQTT接入");
        @SuppressWarnings("unchecked")
        var wrapperCaptor = forClass(LambdaQueryWrapper.class);
        verify(deviceBindMapper).selectVoList(wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getSqlSegment()).contains("bind_status");
    }

    @Test
    void queryByIdReturnsEmptyBindTargetsWithoutEnabledBind() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(21L);
        when(monitorDeviceMapper.selectVoById(21L)).thenReturn(device);
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of());

        GisMonitorDeviceVo result = service.queryById(21L);

        assertThat(result.getBindTargets()).isNotNull().isEmpty();
    }

    @Test
    void queryByIdDoesNotLeakOtherDeviceBinds() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(21L);
        GisDeviceBindVo other = buildBindVo(22L, "OUTFALL", 31L, "一号排口", "OUT-001");
        when(monitorDeviceMapper.selectVoById(21L)).thenReturn(device);
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of(other));

        GisMonitorDeviceVo result = service.queryById(21L);

        assertThat(result.getBindTargets()).isEmpty();
    }

    @Test
    void insertByBoDoesNotTouchDeviceBind() {
        GisMonitorDeviceBo bo = buildBo();
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        verifyNoInteractions(deviceBindMapper);
    }

    @Test
    void updateByBoDoesNotTouchDeviceBind() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        verifyNoInteractions(deviceBindMapper);
    }

    @Test
    void updateByBoRejectsChangedDeviceCode() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        bo.setDeviceCode("DEV-002");
        GisMonitorDevice existing = new GisMonitorDevice();
        existing.setDeviceId(21L);
        existing.setDeviceCode("DEV-001");
        when(monitorDeviceMapper.selectById(21L)).thenReturn(existing);

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备编号创建后不允许修改");

        verify(monitorDeviceMapper, never()).updateById(any(GisMonitorDevice.class));
    }

    @Test
    void updateByBoPreservesDeviceCodeWhenBlankValueIsSubmitted() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        bo.setDeviceCode("");
        GisMonitorDevice existing = new GisMonitorDevice();
        existing.setDeviceId(21L);
        existing.setDeviceCode("DEV-001");
        when(monitorDeviceMapper.selectById(21L)).thenReturn(existing);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);

        assertThat(service.updateByBo(bo)).isTrue();

        var deviceCaptor = forClass(GisMonitorDevice.class);
        verify(monitorDeviceMapper).updateById(deviceCaptor.capture());
        assertThat(deviceCaptor.getValue().getDeviceCode()).isEqualTo("DEV-001");
    }

    @Test
    void deleteWithValidByIdsRejectsDeviceWithEnabledBind() {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(21L);
        when(monitorDeviceMapper.selectByIds(List.of(21L))).thenReturn(List.of(device));
        when(deviceBindMapper.countEnabledByDeviceId(21L)).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of(21L), true))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备存在有效绑定，不允许删除");

        verify(monitorDeviceMapper, never()).deleteByIds(any());
    }

    @Test
    void refreshAllHealthStatusMarksDeviceOfflineOnlyAfterSixtyMinutesWithoutData() {
        LocalDateTime now = LocalDateTime.now();
        GisMonitorDevice recent = new GisMonitorDevice();
        recent.setDeviceId(21L);
        recent.setHealthStatus("OFFLINE");
        recent.setLastCollectTime(now.minusMinutes(59));
        GisMonitorDevice expired = new GisMonitorDevice();
        expired.setDeviceId(22L);
        expired.setHealthStatus("ONLINE");
        expired.setLastCollectTime(now.minusMinutes(61));
        when(monitorDeviceMapper.selectAllForHealthStatusRefresh()).thenReturn(List.of(recent, expired));
        when(monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(21L, "ONLINE")).thenReturn(1);
        when(monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(22L, "OFFLINE")).thenReturn(1);

        int changedCount = service.refreshAllHealthStatus();

        assertThat(changedCount).isEqualTo(2);
        verify(monitorDeviceMapper).updateHealthStatusByIdWithoutDataPermission(21L, "ONLINE");
        verify(monitorDeviceMapper).updateHealthStatusByIdWithoutDataPermission(22L, "OFFLINE");
    }

    @Test
    void devicePageOrdersOnlineStationsFirstAndUnknownStatusLast() {
        when(monitorDeviceMapper.selectVoPage(any(), any())).thenReturn(new Page<>(1, 10));
        PageQuery pageQuery = new PageQuery();
        pageQuery.setPageNum(1);
        pageQuery.setPageSize(10);

        service.queryPageList(new GisMonitorDeviceBo(), pageQuery);

        var wrapperCaptor = forClass(LambdaQueryWrapper.class);
        verify(monitorDeviceMapper).selectVoPage(any(), wrapperCaptor.capture());
        LambdaQueryWrapper<GisMonitorDevice> wrapper = wrapperCaptor.getValue();
        assertThat(wrapper.getSqlSegment())
            .as("健康状态应「在线优先」，且不能依赖 FIELD()（空值会排到最前）")
            .contains("case health_status")
            .contains("when 'ONLINE' then 1")
            .contains("when 'OFFLINE' then 2")
            .contains("else 5 end asc")
            .contains("device_id asc")
            .doesNotContain("field(");
    }

    private GisDeviceBindVo buildBindVo(Long deviceId, String targetType, Long targetId, String targetName,
                                        String targetCode) {
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setDeviceId(deviceId);
        bind.setTargetType(targetType);
        bind.setTargetId(targetId);
        bind.setTargetName(targetName);
        bind.setTargetCode(targetCode);
        return bind;
    }

    private GisMonitorDeviceBo buildBo() {        GisMonitorDeviceBo bo = new GisMonitorDeviceBo();
        bo.setDeptId(10L);
        bo.setDeviceCode("DEV-001");
        bo.setDeviceName("测试流量仪");
        bo.setDeviceType("FLOW");
        bo.setDeviceBrand("测试品牌");
        bo.setDeviceModel("FM-100");
        bo.setProtocolType("MQTT");
        bo.setDeptId(1761000000000000101L);
        bo.setLongitude(118.796877D);
        bo.setLatitude(32.060255D);
        bo.setInstallDate(LocalDate.of(2026, 6, 16));
        bo.setOperationUnit("测试运维单位");
        bo.setHealthStatus("ONLINE");
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        @Bean
        GisDeviceAccessConfigMapper accessConfigMapper() {
            return mock(GisDeviceAccessConfigMapper.class);
        }

        @Bean
        GisMonitorDeviceServiceImpl gisMonitorDeviceService(GisMonitorDeviceMapper monitorDeviceMapper,
                                                            GisDeviceBindMapper deviceBindMapper,
                                                            GisDeviceAccessConfigMapper accessConfigMapper,
                                                            BusinessCodeService businessCodeService) {
            return new GisMonitorDeviceServiceImpl(
                monitorDeviceMapper,
                deviceBindMapper,
                accessConfigMapper,
                businessCodeService,
                mock(org.dromara.gis.mapper.GisDeviceStatusLogMapper.class),
                mock(GisRelationResponseAssembler.class),
                mock(IGisDeviceStatusWarningEvaluateService.class),
                mock(org.dromara.gis.mapper.GisTopologyEdgeMapper.class),
                mock(org.dromara.gis.mapper.GisEnterpriseMapper.class),
                mock(org.dromara.gis.service.IGisVideoDeviceStatusService.class)
            );
        }

        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        @Bean
        GisMonitorDeviceBoToGisMonitorDeviceMapper gisMonitorDeviceBoToGisMonitorDeviceMapper() {
            return new GisMonitorDeviceBoToGisMonitorDeviceMapperImpl();
        }

        @Bean
        GisMonitorDeviceVoToGisMonitorDeviceMapper gisMonitorDeviceVoToGisMonitorDeviceMapper() {
            return new GisMonitorDeviceVoToGisMonitorDeviceMapperImpl();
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
