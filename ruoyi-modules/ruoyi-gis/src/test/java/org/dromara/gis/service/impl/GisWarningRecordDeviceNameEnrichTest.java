package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestMyBatisPlusUtils;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRecordVo;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWarningProcessRecordMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.IGisWarningRecordService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 预警记录设备名称回填行为测试。
 *
 * <p>守住一件事：<b>列表/详情里展示的设备名称，真的是按 {@code deviceId} 从设备表取回来的</b>。</p>
 *
 * <p>为什么需要它：{@code deviceName} 不是 {@code gis_warning_record} 的表字段，由 Service 在
 * 查询之后二次回填。这条链路坏了（忘了调回填、改了字段映射、设备查询被打断）不会有任何异常——
 * 页面只是「设备名称」整列空白，而既有测试里的 {@code GisMonitorDeviceMapper} 是
 * {@code mock} 出来的、默认返回空列表，因此这条链路此前从未被真正执行过。
 * 静态契约测试（查 SQL 片段、查前端文本）同样发现不了，必须做行为断言。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningRecordDeviceNameEnrichTest {

    /** 预警记录 Mapper。 */
    private GisWarningRecordMapper recordMapper;

    /** 处置记录 Mapper：本测试不涉及处置链路，传 mock 占位。 */
    private GisWarningProcessRecordMapper processRecordMapper;

    /** 监测设备 Mapper：设备名称的取数入口。 */
    private GisMonitorDeviceMapper monitorDeviceMapper;

    /** 被测服务。 */
    private IGisWarningRecordService service;

    /**
     * 初始化被测对象。
     */
    @BeforeEach
    void setUp() {
        GisTestMyBatisPlusUtils.initTableInfo(GisWarningRecord.class);
        recordMapper = mock(GisWarningRecordMapper.class);
        processRecordMapper = mock(GisWarningProcessRecordMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        service = new GisWarningRecordServiceImpl(recordMapper, processRecordMapper, monitorDeviceMapper);
    }

    /**
     * 分页列表按设备ID回填设备名称。
     */
    @Test
    void queryPageListFillsDeviceNameByDeviceId() {
        Page<GisWarningRecordVo> page = new Page<>(1, 10);
        page.setRecords(new ArrayList<>(List.of(record(1L, 101L), record(2L, 102L))));
        page.setTotal(2);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any()))
            .thenReturn(List.of(device(101L, "一号水质监测仪"), device(102L, "二号水质监测仪")));

        PageResult<GisWarningRecordVo> result = service.queryPageList(new GisWarningRecordBo(), new PageQuery());

        assertThat(result.getRows())
            .extracting(GisWarningRecordVo::getDeviceName)
            .containsExactly("一号水质监测仪", "二号水质监测仪");
        // 需求是「列表显示设备名称」：回填后仍必须保留 deviceId，详情与联动还要用
        assertThat(result.getRows())
            .extracting(GisWarningRecordVo::getDeviceId)
            .containsExactly(101L, 102L);
    }

    /**
     * 不分页列表同样回填设备名称。
     */
    @Test
    void queryListFillsDeviceNameByDeviceId() {
        when(recordMapper.selectVoList(any())).thenReturn(new ArrayList<>(List.of(record(1L, 101L))));
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device(101L, "一号水质监测仪")));

        List<GisWarningRecordVo> records = service.queryList(new GisWarningRecordBo());

        assertThat(records).extracting(GisWarningRecordVo::getDeviceName).containsExactly("一号水质监测仪");
    }

    /**
     * 详情按设备ID回填设备名称。
     */
    @Test
    void queryByIdFillsDeviceNameByDeviceId() {
        when(recordMapper.selectVoById(1L)).thenReturn(record(1L, 101L));
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device(101L, "一号水质监测仪")));

        GisWarningRecordVo vo = service.queryById(1L);

        assertThat(vo).isNotNull();
        assertThat(vo.getDeviceName()).isEqualTo("一号水质监测仪");
    }

    /**
     * 多条记录命中同一设备时只查一次设备表并按设备ID去重。
     */
    @Test
    void repeatedDeviceIdQueriesDeviceTableOnce() {
        Page<GisWarningRecordVo> page = new Page<>(1, 10);
        page.setRecords(new ArrayList<>(List.of(record(1L, 101L), record(2L, 101L), record(3L, 101L))));
        page.setTotal(3);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device(101L, "一号水质监测仪")));

        service.queryPageList(new GisWarningRecordBo(), new PageQuery());

        verify(monitorDeviceMapper, times(1)).selectVoByIds(any());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Collection<Long>> captor = ArgumentCaptor.forClass(Collection.class);
        verify(monitorDeviceMapper).selectVoByIds(captor.capture());
        assertThat(captor.getValue()).containsExactly(101L);
    }

    /**
     * 记录没有设备ID时不查设备表，也不回填出脏名称。
     */
    @Test
    void missingDeviceIdSkipsDeviceQuery() {
        Page<GisWarningRecordVo> page = new Page<>(1, 10);
        page.setRecords(new ArrayList<>(List.of(record(1L, null))));
        page.setTotal(1);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(page);

        PageResult<GisWarningRecordVo> result = service.queryPageList(new GisWarningRecordBo(), new PageQuery());

        verify(monitorDeviceMapper, never()).selectVoByIds(any());
        assertThat(result.getRows()).extracting(GisWarningRecordVo::getDeviceName).containsOnlyNulls();
    }

    /**
     * 设备已删除或不在可见范围内时，名称留空但不影响预警记录本身返回。
     */
    @Test
    void unknownDeviceLeavesDeviceNameNull() {
        Page<GisWarningRecordVo> page = new Page<>(1, 10);
        page.setRecords(new ArrayList<>(List.of(record(1L, 999L))));
        page.setTotal(1);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of());

        PageResult<GisWarningRecordVo> result = service.queryPageList(new GisWarningRecordBo(), new PageQuery());

        assertThat(result.getRows()).hasSize(1);
        assertThat(result.getRows()).extracting(GisWarningRecordVo::getDeviceName).containsOnlyNulls();
    }

    /**
     * 设备名称为空时回填空串而不是 null，避免列表渲染出 null 字面量。
     */
    @Test
    void blankDeviceNameFallsBackToEmptyString() {
        Page<GisWarningRecordVo> page = new Page<>(1, 10);
        page.setRecords(new ArrayList<>(List.of(record(1L, 101L))));
        page.setTotal(1);
        when(recordMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(device(101L, null)));

        service.queryPageList(new GisWarningRecordBo(), new PageQuery());

        assertThat(page.getRecords()).extracting(GisWarningRecordVo::getDeviceName).containsExactly("");
    }

    /**
     * 设备ID作为等值查询条件真正传到 Mapper。
     *
     * <p>与契约测试的差别：契约测试只扫源码文本，这里断言运行期真正交给 Mapper 的查询条件，
     * 能拦住「条件写了但没装配进 wrapper」这类问题。</p>
     */
    @Test
    void deviceIdIsPassedToMapperAsEqualityCondition() {
        when(recordMapper.selectVoPage(any(), any())).thenReturn(new Page<>());
        GisWarningRecordBo bo = new GisWarningRecordBo();
        bo.setDeviceId(101L);

        service.queryPageList(bo, new PageQuery());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<LambdaQueryWrapper<GisWarningRecord>> captor =
            ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(recordMapper).selectVoPage(any(), captor.capture());
        LambdaQueryWrapper<GisWarningRecord> wrapper = captor.getValue();
        assertThat(wrapper.getSqlSegment()).contains("device_id");
        assertThat(wrapper.getParamNameValuePairs()).containsValue(101L);
    }

    /**
     * 构建预警记录视图对象。
     *
     * @param warningId 预警ID
     * @param deviceId 设备ID
     * @return 预警记录
     */
    private GisWarningRecordVo record(Long warningId, Long deviceId) {
        GisWarningRecordVo vo = new GisWarningRecordVo();
        vo.setWarningId(warningId);
        vo.setDeviceId(deviceId);
        return vo;
    }

    /**
     * 构建监测设备视图对象。
     *
     * @param deviceId 设备ID
     * @param deviceName 设备名称
     * @return 监测设备
     */
    private GisMonitorDeviceVo device(Long deviceId, String deviceName) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceName(deviceName);
        return device;
    }
}
