package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceBind;
import org.dromara.gis.domain.bo.GisDeviceBindBo;
import org.dromara.gis.domain.bo.GisDeviceBindBoToGisDeviceBindMapper;
import org.dromara.gis.domain.bo.GisDeviceBindBoToGisDeviceBindMapperImpl;
import org.dromara.gis.domain.vo.GisDeviceBindVo;
import org.dromara.gis.domain.vo.GisDeviceBindVoToGisDeviceBindMapper;
import org.dromara.gis.domain.vo.GisDeviceBindVoToGisDeviceBindMapperImpl;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备绑定服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceBindServiceImplTest.TestConfig.class)
class GisDeviceBindServiceImplTest {

    @Autowired
    private GisDeviceBindMapper deviceBindMapper;

    @Autowired
    private GisRelationResponseAssembler relationResponseAssembler;

    @Autowired
    private GisDeviceBindServiceImpl service;

    @BeforeEach
    void resetMock() {
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceBind.class);
        reset(deviceBindMapper, relationResponseAssembler);
    }

    @Test
    void selectEnabledByDeviceIdOrdersCurrentBindByTimeAndIdDescending() {
        GisDeviceBindMapper mapper = mock(GisDeviceBindMapper.class, CALLS_REAL_METHODS);
        doReturn(List.of()).when(mapper).selectVoList(any());

        mapper.selectEnabledByDeviceId(21L);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<GisDeviceBind>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(mapper).selectVoList(captor.capture());
        String sqlSegment = captor.getValue().getSqlSegment();
        assertThat(sqlSegment).contains("ORDER BY bind_time DESC,bind_id DESC");
    }

    @Test
    void insertByBoRejectsDuplicateEnabledBind() {
        GisDeviceBindBo bo = buildBo();
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备与业务点位已存在有效绑定");

        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
    }

    @Test
    void insertByBoRejectsInvalidTargetType() {
        GisDeviceBindBo bo = buildBo();
        bo.setTargetType("UNKNOWN");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("绑定对象类型不合法");

        verify(deviceBindMapper, never()).insert(any(GisDeviceBind.class));
    }

    @Test
    void insertByBoDefaultsBindStatusAndBindTime() {
        GisDeviceBindBo bo = buildBo();
        bo.setBindStatus(null);
        bo.setBindTime(null);
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, null)).thenReturn(false);
        when(deviceBindMapper.insert(any(GisDeviceBind.class))).thenAnswer(invocation -> {
            GisDeviceBind bind = invocation.getArgument(0);
            bind.setBindId(31L);
            return 1;
        });

        Boolean result = service.insertByBo(bo);

        assertThat(result).isTrue();
        assertThat(bo.getBindId()).isEqualTo(31L);
        ArgumentCaptor<GisDeviceBind> captor = ArgumentCaptor.forClass(GisDeviceBind.class);
        verify(deviceBindMapper).insert(captor.capture());
        assertThat(captor.getValue().getBindStatus()).isEqualTo("0");
        assertThat(captor.getValue().getBindTime()).isNotNull();
    }

    @Test
    void updateStatusSetsUnbindTimeWhenStatusChangesToUnbound() {
        GisDeviceBind bind = buildEntity();
        when(deviceBindMapper.selectById(31L)).thenReturn(bind);
        when(deviceBindMapper.update(any(), any())).thenReturn(1);

        Boolean result = service.updateStatus(31L, "1");

        assertThat(result).isTrue();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<GisDeviceBind>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(deviceBindMapper).update(any(), captor.capture());
        LambdaUpdateWrapper<GisDeviceBind> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSet()).contains("bind_status").contains("unbind_time");
        assertThat(wrapper.getSqlSegment()).contains("bind_id");
        assertThat(wrapper.getParamNameValuePairs().values())
            .anySatisfy(value -> assertThat(value).isInstanceOf(LocalDateTime.class));
    }

    @Test
    void updateStatusClearsUnbindTimeWhenStatusChangesToEnabled() {
        GisDeviceBind bind = buildEntity();
        bind.setBindStatus("1");
        bind.setUnbindTime(LocalDateTime.of(2026, 6, 17, 10, 0));
        when(deviceBindMapper.selectById(31L)).thenReturn(bind);
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, 31L)).thenReturn(false);
        when(deviceBindMapper.update(any(), any())).thenReturn(1);

        Boolean result = service.updateStatus(31L, "0");

        assertThat(result).isTrue();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaUpdateWrapper<GisDeviceBind>> captor = ArgumentCaptor.forClass(LambdaUpdateWrapper.class);
        verify(deviceBindMapper).update(any(), captor.capture());
        LambdaUpdateWrapper<GisDeviceBind> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSet()).contains("bind_status").contains("unbind_time");
        assertThat(wrapper.getSqlSegment()).contains("bind_id");
        assertThat(wrapper.getParamNameValuePairs()).containsValue(null);
    }

    @Test
    void updateStatusRejectsDuplicateWhenStatusChangesToEnabled() {
        GisDeviceBind bind = buildEntity();
        bind.setBindStatus("1");
        bind.setUnbindTime(LocalDateTime.of(2026, 6, 17, 10, 0));
        when(deviceBindMapper.selectById(31L)).thenReturn(bind);
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, 31L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateStatus(31L, "0"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备与业务点位已存在有效绑定");

        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
        verify(deviceBindMapper, never()).update(any(), any());
    }

    @Test
    void updateByBoUpdatesExistingRecord() {
        GisDeviceBindBo bo = buildBo();
        bo.setBindId(31L);
        bo.setRemark("修改后的备注");
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, 31L)).thenReturn(false);
        when(deviceBindMapper.updateById(any(GisDeviceBind.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisDeviceBind> captor = ArgumentCaptor.forClass(GisDeviceBind.class);
        verify(deviceBindMapper).updateById(captor.capture());
        assertThat(captor.getValue().getBindId()).isEqualTo(31L);
        assertThat(captor.getValue().getRemark()).isEqualTo("修改后的备注");
    }

    @Test
    void updateByBoRejectsDuplicateEnabledBind() {
        GisDeviceBindBo bo = buildBo();
        bo.setBindId(31L);
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, 31L)).thenReturn(true);

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备与业务点位已存在有效绑定");

        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
    }

    @Test
    void updateByBoRejectsBlankBindStatus() {
        GisDeviceBindBo bo = buildBo();
        bo.setBindId(31L);
        bo.setBindStatus(null);

        assertThatThrownBy(() -> service.updateByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("绑定状态不能为空");

        verify(deviceBindMapper, never()).updateById(any(GisDeviceBind.class));
    }

    @Test
    void updateByBoKeepsNullBindTimeUnchanged() {
        GisDeviceBindBo bo = buildBo();
        bo.setBindId(31L);
        bo.setBindTime(null);
        when(deviceBindMapper.existsEnabledBind(21L, "OUTFALL", 11L, 31L)).thenReturn(false);
        when(deviceBindMapper.updateById(any(GisDeviceBind.class))).thenReturn(1);

        Boolean result = service.updateByBo(bo);

        assertThat(result).isTrue();
        ArgumentCaptor<GisDeviceBind> captor = ArgumentCaptor.forClass(GisDeviceBind.class);
        verify(deviceBindMapper).updateById(captor.capture());
        assertThat(captor.getValue().getBindTime()).isNull();
    }

    @Test
    void deleteWithValidByIdsRejectsEmptyIds() {
        assertThatThrownBy(() -> service.deleteWithValidByIds(List.of()))
            .isInstanceOf(ServiceException.class)
            .hasMessage("绑定ID不能为空");

        verify(deviceBindMapper, never()).deleteBatchIds(any());
    }

    @Test
    void deleteWithValidByIdsDeletesRecords() {
        when(deviceBindMapper.deleteBatchIds(List.of(31L, 32L))).thenReturn(2);

        Boolean result = service.deleteWithValidByIds(List.of(31L, 32L));

        assertThat(result).isTrue();
        verify(deviceBindMapper).deleteBatchIds(List.of(31L, 32L));
    }

    @Test
    void queryListSupportsDeviceIdsAndTargetIdsWhenSingleIdsAreEmpty() {
        GisDeviceBindBo bo = new GisDeviceBindBo();
        bo.setDeviceIds(List.of(21L, 22L));
        bo.setTargetType("OUTFALL");
        bo.setTargetIds(List.of(11L, 12L));

        service.queryList(bo);

        verify(deviceBindMapper).selectVoList(any());
    }

    @Test
    void queryListEnrichesRelationObjects() {
        GisDeviceBindVo vo = new GisDeviceBindVo();
        when(deviceBindMapper.selectVoList(any())).thenReturn(List.of(vo));

        List<GisDeviceBindVo> result = service.queryList(new GisDeviceBindBo());

        assertThat(result).containsExactly(vo);
        verify(relationResponseAssembler).enrichDeviceBinds(result);
    }

    private GisDeviceBindBo buildBo() {
        GisDeviceBindBo bo = new GisDeviceBindBo();
        bo.setDeviceId(21L);
        bo.setTargetType("OUTFALL");
        bo.setTargetId(11L);
        bo.setBindStatus("0");
        bo.setBindTime(LocalDateTime.of(2026, 6, 16, 10, 0));
        bo.setRemark("测试绑定");
        return bo;
    }

    private GisDeviceBind buildEntity() {
        GisDeviceBind bind = new GisDeviceBind();
        bind.setBindId(31L);
        bind.setDeviceId(21L);
        bind.setTargetType("OUTFALL");
        bind.setTargetId(11L);
        bind.setBindStatus("0");
        bind.setBindTime(LocalDateTime.of(2026, 6, 16, 10, 0));
        bind.setRemark("测试绑定");
        return bind;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisDeviceBindMapper deviceBindMapper() {
            return mock(GisDeviceBindMapper.class);
        }

        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }

        @Bean
        GisDeviceBindServiceImpl gisDeviceBindService(GisDeviceBindMapper deviceBindMapper,
                                                      GisRelationResponseAssembler relationResponseAssembler) {
            return new GisDeviceBindServiceImpl(deviceBindMapper, relationResponseAssembler);
        }

        @Bean
        GisDeviceBindBoToGisDeviceBindMapper gisDeviceBindBoToGisDeviceBindMapper() {
            return new GisDeviceBindBoToGisDeviceBindMapperImpl();
        }

        @Bean
        GisDeviceBindVoToGisDeviceBindMapper gisDeviceBindVoToGisDeviceBindMapper() {
            return new GisDeviceBindVoToGisDeviceBindMapperImpl();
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
