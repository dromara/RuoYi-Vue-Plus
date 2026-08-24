package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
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
    void queryByIdReturnsCurrentEnabledBindFields() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(21L);
        device.setAccessConfigId(300L);
        GisDeviceBindVo bind = new GisDeviceBindVo();
        bind.setBindId(9L);
        bind.setDeviceId(21L);
        bind.setTargetType("OUTFALL");
        bind.setTargetId(32L);
        bind.setTargetName("一号排口");
        GisDeviceAccessConfigVo accessConfig = new GisDeviceAccessConfigVo();
        accessConfig.setConfigId(300L);
        accessConfig.setConfigName("默认MQTT接入");
        when(monitorDeviceMapper.selectVoById(21L)).thenReturn(device);
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of(bind));
        when(accessConfigMapper.selectVoByIds(List.of(300L))).thenReturn(List.of(accessConfig));

        GisMonitorDeviceVo result = service.queryById(21L);

        assertThat(result.getCurrentBindId()).isEqualTo(9L);
        assertThat(result.getBindTargetType()).isEqualTo("OUTFALL");
        assertThat(result.getBindTargetId()).isEqualTo(32L);
        assertThat(result.getBindTargetName()).isEqualTo("一号排口");
        assertThat(result.getAccessConfigName()).isEqualTo("默认MQTT接入");
    }

    @Test
    void insertByBoCreatesEnabledBindWhenOptionalBindProvided() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setBindTargetType("OUTFALL");
        bo.setBindTargetId(32L);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", null)).thenReturn(false);
        when(monitorDeviceMapper.insert(any(GisMonitorDevice.class))).thenAnswer(invocation -> {
            GisMonitorDevice device = invocation.getArgument(0);
            device.setDeviceId(21L);
            return 1;
        });
        when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of());
        when(deviceBindMapper.insert(any(GisDeviceBind.class))).thenReturn(1);

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        var bindCaptor = forClass(GisDeviceBind.class);
        verify(deviceBindMapper).insert(bindCaptor.capture());
        GisDeviceBind bind = bindCaptor.getValue();
        assertThat(bind.getDeviceId()).isEqualTo(21L);
        assertThat(bind.getTargetType()).isEqualTo("OUTFALL");
        assertThat(bind.getTargetId()).isEqualTo(32L);
        assertThat(bind.getBindStatus()).isEqualTo("0");
        assertThat(bind.getBindTime()).isNotNull();
    }

    @Test
    void insertByBoRejectsIncompleteOptionalBind() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setBindTargetType("OUTFALL");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("绑定对象类型和绑定对象ID必须同时填写");

        verify(monitorDeviceMapper, never()).insert(any(GisMonitorDevice.class));
        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
    }

    @Test
    void updateByBoDoesNotChangeBindWhenOptionalBindMissing() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        verify(deviceBindMapper, never()).selectEnabledByDeviceId(21L);
        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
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
    void updateByBoUpdatesExistingBindInsteadOfReplacingIt() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        bo.setBindTargetType("RIVER");
        bo.setBindTargetId(32L);
        GisDeviceBindVo current = new GisDeviceBindVo();
        current.setBindId(9L);
        current.setDeviceId(21L);
        current.setTargetType("OUTFALL");
        current.setTargetId(31L);
        current.setBindStatus("0");
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
        when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of(current));
        when(deviceBindMapper.updateById(any(GisDeviceBind.class))).thenReturn(1);
        when(deviceBindMapper.insert(any(GisDeviceBind.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        var bindCaptor = forClass(GisDeviceBind.class);
        verify(deviceBindMapper).updateById(bindCaptor.capture());
        GisDeviceBind updated = bindCaptor.getValue();
        assertThat(updated.getBindId()).isEqualTo(9L);
        assertThat(updated.getTargetType()).isEqualTo("RIVER");
        assertThat(updated.getTargetId()).isEqualTo(32L);
        assertThat(updated.getBindStatus()).isEqualTo("0");
        assertThat(updated.getBindTime()).isNotNull();
        assertThat(updated.getUnbindTime()).isNull();
        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
    }

    @Test
    void updateByBoCreatesEnabledBindWhenCurrentBindMissing() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        bo.setBindTargetType("RIVER");
        bo.setBindTargetId(32L);
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
        when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of());
        when(deviceBindMapper.insert(any(GisDeviceBind.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        var bindCaptor = forClass(GisDeviceBind.class);
        verify(deviceBindMapper).insert(bindCaptor.capture());
        GisDeviceBind inserted = bindCaptor.getValue();
        assertThat(inserted.getDeviceId()).isEqualTo(21L);
        assertThat(inserted.getTargetType()).isEqualTo("RIVER");
        assertThat(inserted.getTargetId()).isEqualTo(32L);
        assertThat(inserted.getBindStatus()).isEqualTo("0");
        assertThat(inserted.getBindTime()).isNotNull();
        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
    }

    @Test
    void updateByBoKeepsExistingBindWhenTargetUnchanged() {
        GisMonitorDeviceBo bo = buildBo();
        bo.setDeviceId(21L);
        bo.setBindTargetType("OUTFALL");
        bo.setBindTargetId(31L);
        GisDeviceBindVo current = new GisDeviceBindVo();
        current.setBindId(9L);
        current.setDeviceId(21L);
        current.setTargetType("OUTFALL");
        current.setTargetId(31L);
        current.setBindStatus("0");
        when(monitorDeviceMapper.existsByDeviceCode("DEV-001", 21L)).thenReturn(false);
        when(monitorDeviceMapper.updateById(any(GisMonitorDevice.class))).thenReturn(1);
        when(deviceBindMapper.selectEnabledByDeviceId(21L)).thenReturn(List.of(current));

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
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

    private GisMonitorDeviceBo buildBo() {
        GisMonitorDeviceBo bo = new GisMonitorDeviceBo();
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
                mock(IGisDeviceStatusWarningEvaluateService.class)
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
