package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 监测数据按设备类型过滤的测试。
 *
 * <p>水质监测专题页需要「只看水质设备」的视角，而 {@code device_type} 是逗号分隔的多值列，
 * 不能直接等值比较。这里守住两件事：过滤条件真的进入了 SQL（不是声明了字段却没生效），
 * 以及「条件没有匹配设备」时返回空结果而不是把过滤悄悄丢掉返回全量数据。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMonitorDataDeviceTypeQueryTest {

    private static final String WATER_QUALITY = "WATER_QUALITY";

    private GisMonitorDataLatestMapper latestMapper;

    private GisDeviceMetricConfigMapper metricConfigMapper;

    private GisMonitorDeviceMapper monitorDeviceMapper;

    private GisEnterpriseMapper enterpriseMapper;

    private GisTdengineMonitorDataHistoryStore tdengineStore;

    private GisWaterQualityThresholdMapper thresholdMapper;

    private GisMonitorDataLatestServiceImpl latestService;

    private GisMonitorDataHistoryServiceImpl historyService;

    /**
     * 初始化测试依赖。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisMonitorDataLatest.class);
        GisTestMyBatisPlusUtils.initTableInfo(GisDeviceMetricConfig.class);
        latestMapper = mock(GisMonitorDataLatestMapper.class);
        metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        enterpriseMapper = mock(GisEnterpriseMapper.class);
        tdengineStore = mock(GisTdengineMonitorDataHistoryStore.class);
        thresholdMapper = mock(GisWaterQualityThresholdMapper.class);
        latestService = new GisMonitorDataLatestServiceImpl(
            latestMapper, metricConfigMapper, monitorDeviceMapper, enterpriseMapper, tdengineStore);
        historyService = new GisMonitorDataHistoryServiceImpl(monitorDeviceMapper, enterpriseMapper, tdengineStore, thresholdMapper);
        reset(latestMapper, metricConfigMapper, monitorDeviceMapper, enterpriseMapper, tdengineStore);
    }

    /**
     * 最新数据查询按设备类型过滤，且用 find_in_set 匹配逗号分隔的多值列。
     */
    @Test
    void latestQueryAppliesDeviceTypeFilter() {
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setDeviceType(WATER_QUALITY);
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        latestService.queryList(bo);

        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = capturedLatestWrapper();
        assertThat(wrapper.getSqlSegment())
            .as("必须真的进 SQL，否则页面上会静默显示全部设备的数据")
            .contains("find_in_set")
            .contains("gis_monitor_device");
        assertThat(wrapper.getParamNameValuePairs().values())
            .as("设备类型必须以绑定参数传入，不能拼进 SQL 字符串")
            .contains(String.valueOf(WATER_QUALITY));
    }

    /**
     * 未指定设备类型时不产生任何额外条件。
     */
    @Test
    void latestQueryOmitsDeviceTypeFilterWhenBlank() {
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        latestService.queryList(bo);
        assertThat(capturedLatestWrapper().getSqlSegment()).doesNotContain("find_in_set");

        bo.setDeviceType("   ");
        latestService.queryList(bo);
        assertThat(capturedLatestWrapper().getSqlSegment())
            .as("空白值按未指定处理，不得产生恒假条件")
            .doesNotContain("find_in_set");
    }

    /**
     * 设备类型与设备ID可以叠加，两者都出现在同一个查询里。
     */
    @Test
    void latestQueryCombinesDeviceTypeWithDeviceId() {
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setDeviceId(201L);
        bo.setDeviceType(WATER_QUALITY);
        when(latestMapper.selectVoList(any())).thenReturn(List.of());

        latestService.queryList(bo);

        LambdaQueryWrapper<GisMonitorDataLatest> wrapper = capturedLatestWrapper();
        assertThat(wrapper.getSqlSegment()).contains("device_id =").contains("find_in_set");
        assertThat(wrapper.getParamNameValuePairs().values())
            .as("设备类型与设备ID都必须以绑定参数传入")
            .contains(WATER_QUALITY, 201L);
    }

    /**
     * 历史查询按设备类型在主库解析出设备编号，再带到 TDengine 查询。
     *
     * <p>历史数据在 TDengine，无法与主库的 {@code gis_monitor_device} 关联查询，
     * 因此这一步解析是必需的中间环节。</p>
     */
    @Test
    void historyQueryResolvesDeviceTypeToDeviceCodes() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceType(WATER_QUALITY);
        when(monitorDeviceMapper.selectDeviceCodesByDeviceType(WATER_QUALITY))
            .thenReturn(List.of("341124001", "341124022"));
        when(tdengineStore.queryHistory(bo, List.of("341124001", "341124022"), 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(bo, List.of("341124001", "341124022"))).thenReturn(0L);

        historyService.queryPageList(bo, new PageQuery(10, 1));

        verify(tdengineStore).queryHistory(bo, List.of("341124001", "341124022"), 0, 10);
        verify(tdengineStore).countHistory(bo, List.of("341124001", "341124022"));
    }

    /**
     * 设备类型解析出的编号会去重并剔除空值。
     */
    @Test
    void historyQueryNormalizesResolvedDeviceCodes() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceType(WATER_QUALITY);
        when(monitorDeviceMapper.selectDeviceCodesByDeviceType(WATER_QUALITY))
            .thenReturn(Arrays.asList("A", "A", " ", null, "B"));
        when(tdengineStore.queryHistory(bo, List.of("A", "B"), 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(bo, List.of("A", "B"))).thenReturn(0L);

        historyService.queryPageList(bo, new PageQuery(10, 1));

        verify(tdengineStore).queryHistory(bo, List.of("A", "B"), 0, 10);
    }

    /**
     * 设备类型下没有任何设备时必须返回空结果。
     *
     * <p>这是本测试类最要紧的一条：空列表若被当成「不限制设备」，
     * 页面会返回全量历史数据，看起来只是「筛选没生效」，实际是把别的设备的数据也放了出来。</p>
     */
    @Test
    void historyQueryFailsClosedWhenDeviceTypeMatchesNoDevice() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceType("NOT_EXIST_TYPE");
        when(monitorDeviceMapper.selectDeviceCodesByDeviceType("NOT_EXIST_TYPE")).thenReturn(List.of());

        assertThat(historyService.queryPageList(bo, new PageQuery(10, 1)).getRows()).isEmpty();
        assertThat(historyService.queryList(bo)).isEmpty();
        verify(tdengineStore, never()).queryHistory(any(), any(), anyInt(), any());
        verify(tdengineStore, never()).countHistory(any(), any());
    }

    /**
     * 设备类型为空时不限制设备，也不去解析设备编号。
     */
    @Test
    void historyQueryWithoutDeviceTypeLeavesDeviceUnrestricted() {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        when(tdengineStore.queryHistory(bo, null, 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(bo, null)).thenReturn(0L);

        historyService.queryPageList(bo, new PageQuery(10, 1));

        verify(tdengineStore).queryHistory(bo, null, 0, 10);
        verifyNoInteractions(monitorDeviceMapper);
    }

    /**
     * 同时指定设备与设备类型时，类型不匹配则不返回任何数据。
     */
    @Test
    void historyQueryReturnsEmptyWhenDeviceDoesNotMatchDeviceType() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "AIR_QUALITY");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(10L);
        bo.setDeviceType(WATER_QUALITY);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);

        assertThat(historyService.queryPageList(bo, new PageQuery(10, 1)).getRows()).isEmpty();
        verify(tdengineStore, never()).queryHistory(any(), any(), anyInt(), any());
    }

    /**
     * 设备类型匹配逗号分隔多值中的任意一项即算命中。
     */
    @Test
    void historyQueryMatchesOneOfMultipleDeviceTypes() {
        GisMonitorDeviceVo device = device(10L, "DEV-010", "WATER_QUALITY,FLOW_METER");
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(10L);
        bo.setDeviceType(WATER_QUALITY);
        when(monitorDeviceMapper.selectVoById(10L)).thenReturn(device);
        when(tdengineStore.queryHistory(bo, List.of("DEV-010"), 0, 10)).thenReturn(List.of());
        when(tdengineStore.countHistory(bo, List.of("DEV-010"))).thenReturn(0L);

        historyService.queryPageList(bo, new PageQuery(10, 1));

        verify(tdengineStore).queryHistory(bo, List.of("DEV-010"), 0, 10);
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 取最新数据查询实际使用的条件包装器。
     *
     * @return 查询包装器
     */
    @SuppressWarnings("unchecked")
    private LambdaQueryWrapper<GisMonitorDataLatest> capturedLatestWrapper() {
        ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(latestMapper, org.mockito.Mockito.atLeastOnce()).selectVoList(captor.capture());
        return captor.getValue();
    }

    /**
     * 构建设备。
     *
     * @param deviceId   设备ID
     * @param deviceCode 设备编号
     * @param deviceType 设备类型
     * @return 设备
     */
    private GisMonitorDeviceVo device(Long deviceId, String deviceCode, String deviceType) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode(deviceCode);
        device.setDeviceType(deviceType);
        return device;
    }
}
