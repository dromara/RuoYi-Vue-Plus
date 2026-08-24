package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisDeviceRawDataBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceRawDataVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备原始数据查询服务测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisDeviceRawDataServiceImplTest {

    private GisDeviceRawDataMapper rawDataMapper;
    private GisMonitorDeviceMapper monitorDeviceMapper;
    private GisDeviceAccessConfigMapper accessConfigMapper;
    private GisDeviceRawDataServiceImpl service;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceRawData.class);
        rawDataMapper = mock(GisDeviceRawDataMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        service = new GisDeviceRawDataServiceImpl(rawDataMapper, monitorDeviceMapper, accessConfigMapper);
    }

    /**
     * 原始数据分页查询支持设备、配置、协议、状态、错误信息和接收时间范围过滤。
     */
    @Test
    void rawDataQueryFiltersByDeviceConfigStatusErrorAndReceiveTimeRange() {
        LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 8, 0);
        LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 10, 0);
        GisDeviceRawDataBo bo = new GisDeviceRawDataBo();
        bo.setDeviceId(10L);
        bo.setAccessConfigId(20L);
        bo.setProtocolType("HTTP");
        bo.setParseStatus("FAILED");
        bo.setErrorMessage("JSON");
        bo.getParams().put("beginTime", beginTime);
        bo.getParams().put("endTime", endTime);
        when(rawDataMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

        service.queryPageList(bo, new PageQuery());

        ArgumentCaptor<LambdaQueryWrapper<GisDeviceRawData>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(rawDataMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisDeviceRawData> wrapper = captor.getValue();
        String sqlSegment = wrapper.getSqlSegment();
        Map<String, Object> params = wrapper.getParamNameValuePairs();
        assertThat(sqlSegment).contains("device_id", "access_config_id", "protocol_type", "parse_status", "error_message", "receive_time");
        assertThat(params).containsValue(10L).containsValue(20L).containsValue("HTTP").containsValue("FAILED")
            .containsValue("%JSON%").containsValue(beginTime).containsValue(endTime);
    }

    /**
     * 原始数据分页响应补齐设备对象，无法识别设备的异常记录保持设备对象为空。
     */
    @Test
    void rawDataPageFillsDeviceObjectWhenDeviceIdExists() {
        GisDeviceRawDataVo identified = raw(1L, 11L, 21L);
        GisDeviceRawDataVo unidentified = raw(2L, null);
        Page<GisDeviceRawDataVo> page = new Page<>();
        page.setRecords(List.of(identified, unidentified));
        page.setTotal(2);
        when(rawDataMapper.selectVoPage(any(), any())).thenReturn(page);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(11L);
        device.setDeviceCode("DEV-011");
        device.setDeviceName("一号设备");
        device.setDeviceType("PUMP");
        device.setHealthStatus("NORMAL");
        device.setLastCollectTime(LocalDateTime.of(2026, 7, 21, 9, 30));
        device.setDeptId(99L);
        device.setLongitude(120.1D);
        when(monitorDeviceMapper.selectVoByIds(List.of(11L))).thenReturn(List.of(device));

        Collection<GisDeviceRawDataVo> rows = service.queryPageList(new GisDeviceRawDataBo(), new PageQuery()).getRows();

        assertThat(rows).hasSize(2);
        assertThat(rows).first().satisfies(item -> {
            assertThat(item.getDevice()).isInstanceOf(GisMonitorDeviceBriefVo.class);
            assertThat(item.getDevice().getDeviceCode()).isEqualTo("DEV-011");
            assertThat(item.getDevice().getDeviceName()).isEqualTo("一号设备");
            assertThat(item.getDevice().getDeviceType()).isEqualTo("PUMP");
            assertThat(item.getDevice().getHealthStatus()).isEqualTo("NORMAL");
            assertThat(item.getDevice().getLastCollectTime()).isEqualTo(device.getLastCollectTime());
            assertThat(item.getDevice()).isNotSameAs(device);
        });
        assertThat(rows).last().satisfies(item -> assertThat(item.getDevice()).isNull());
    }

    /**
     * 原始数据详情响应只补齐接入配置名称，不返回完整配置对象。
     */
    @Test
    void rawDataDetailFillsAccessConfigNameWhenAccessConfigIdExists() {
        GisDeviceRawDataVo raw = raw(1L, 11L, 21L);
        when(rawDataMapper.selectVoById(1L)).thenReturn(raw);
        GisDeviceAccessConfigVo accessConfig = new GisDeviceAccessConfigVo();
        accessConfig.setConfigId(21L);
        accessConfig.setConfigName("通用HTTP JSON");
        when(accessConfigMapper.selectVoByIds(List.of(21L))).thenReturn(List.of(accessConfig));

        GisDeviceRawDataVo result = service.queryById(1L);

        assertThat(result.getAccessConfigName()).isEqualTo("通用HTTP JSON");
    }

    /**
     * 按设备删除使用设备ID过滤，并且无匹配记录时仍保持幂等成功。
     */
    @Test
    void deleteByDeviceIdFiltersDeviceAndIsIdempotent() {
        when(rawDataMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(0);

        Boolean result = service.deleteByDeviceId(11L);

        ArgumentCaptor<LambdaQueryWrapper<GisDeviceRawData>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(rawDataMapper).delete(captor.capture());
        assertThat(result).isTrue();
        assertThat(captor.getValue().getSqlSegment()).contains("device_id");
        assertThat(captor.getValue().getParamNameValuePairs()).containsValue(11L);
    }

    /**
     * 按接入配置删除使用配置ID过滤，并且无匹配记录时仍保持幂等成功。
     */
    @Test
    void deleteByAccessConfigIdFiltersConfigAndIsIdempotent() {
        when(rawDataMapper.delete(any(LambdaQueryWrapper.class))).thenReturn(0);

        Boolean result = service.deleteByAccessConfigId(21L);

        ArgumentCaptor<LambdaQueryWrapper<GisDeviceRawData>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(rawDataMapper).delete(captor.capture());
        assertThat(result).isTrue();
        assertThat(captor.getValue().getSqlSegment()).contains("access_config_id");
        assertThat(captor.getValue().getParamNameValuePairs()).containsValue(21L);
    }

    /**
     * 构造原始数据响应对象。
     *
     * @param rawDataId 原始数据ID
     * @param deviceId 设备ID
     * @return 原始数据响应对象
     */
    private GisDeviceRawDataVo raw(Long rawDataId, Long deviceId) {
        return raw(rawDataId, deviceId, null);
    }

    /**
     * 构造原始数据响应对象。
     *
     * @param rawDataId 原始数据ID
     * @param deviceId 设备ID
     * @param accessConfigId 接入配置ID
     * @return 原始数据响应对象
     */
    private GisDeviceRawDataVo raw(Long rawDataId, Long deviceId, Long accessConfigId) {
        GisDeviceRawDataVo raw = new GisDeviceRawDataVo();
        raw.setRawDataId(rawDataId);
        raw.setDeviceId(deviceId);
        raw.setAccessConfigId(accessConfigId);
        raw.setProtocolType("HTTP");
        raw.setParseStatus("FAILED");
        return raw;
    }
}
