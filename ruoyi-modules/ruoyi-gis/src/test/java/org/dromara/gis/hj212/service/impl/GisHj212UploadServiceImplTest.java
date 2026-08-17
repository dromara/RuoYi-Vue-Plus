package org.dromara.gis.hj212.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.hj212.protocol.GisHj212Crc;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolCodec;
import org.dromara.gis.hj212.service.GisHj212AccessConfigResolver;
import org.dromara.gis.hj212.service.GisHj212HandleResult;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * HJ212设备上传业务闭环测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212UploadServiceImplTest {

    private static final LocalDateTime RECEIVE_TIME = LocalDateTime.of(2026, 8, 17, 12, 30);

    private final GisHj212AccessConfigResolver accessConfigResolver = mock(GisHj212AccessConfigResolver.class);
    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisDeviceMetricConfigCacheService metricConfigCacheService = mock(GisDeviceMetricConfigCacheService.class);
    private final GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
    private final IGisMonitorDataWriteService monitorDataWriteService = mock(IGisMonitorDataWriteService.class);

    private GisHj212UploadServiceImpl service;

    /**
     * 初始化默认成功依赖。
     */
    @BeforeEach
    void setUp() {
        service = new GisHj212UploadServiceImpl(
            new GisHj212ProtocolCodec(), accessConfigResolver, monitorDeviceMapper,
            metricConfigCacheService, rawDataMapper, monitorDataWriteService);
        when(accessConfigResolver.resolveConfig()).thenReturn(accessConfig());
        doNothing().when(accessConfigResolver).authenticate(ArgumentMatchers.any(), ArgumentMatchers.any());
        when(monitorDeviceMapper.selectByDeviceCode("HJ212-001")).thenReturn(device("0", "HJ212"));
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(200L);
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
    }

    /**
     * 实时报文只保存一条raw并让多个指标共享原始数据ID。
     */
    @Test
    void writesRealtimeMetricsWithOneSharedRawRecord() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(
                metric(301L, "PH", "pH", "w01018", null),
                metric(302L, "COD", "化学需氧量", "W21003", "mg/L")
            )));

        GisHj212HandleResult result = service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23,w01018-Flag=N;w21003-Rtd=1.25,w21003-Flag=N")));

        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(monitorDataWriteService, times(2)).write(captor.capture());
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getSourceType).containsOnly("HJ212");
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getRawDataId).containsOnly(200L);
        assertThat(captor.getAllValues()).extracting(GisMonitorDataWriteBo::getCollectTime)
            .containsOnly(LocalDateTime.of(2026, 8, 17, 12, 29, 30));
        assertThat(result.response()).contains("QnRtn=1");
    }

    /**
     * 分钟、小时和日统计命令只写入Avg。
     *
     * @param cn 命令编码
     */
    @ParameterizedTest
    @CsvSource({"2051", "2061", "2031"})
    void writesAverageMetricsForStatisticCommands(String cn) {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(metric(301L, "PH", "pH", "w01018", null))));

        service.handle(frame(uploadData(cn,
            "DataTime=20260817122930;w01018-Rtd=9.99,w01018-Avg=7.50,w01018-Flag=N")));

        verify(monitorDataWriteService).write(ArgumentMatchers.<GisMonitorDataWriteBo>argThat(
            bo -> "7.50".equals(bo.getMetricValue())));
    }

    /**
     * 未知、禁用或协议不匹配设备拒绝写入监测数据。
     *
     * @param device 设备
     * @param qnRtn 应答码
     */
    @ParameterizedTest
    @MethodSource("invalidDevices")
    void rejectsUnknownDisabledOrNonHj212DeviceWithoutWritingMonitorData(GisMonitorDeviceVo device, int qnRtn) {
        when(monitorDeviceMapper.selectByDeviceCode("HJ212-001")).thenReturn(device);

        GisHj212HandleResult result = service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23")));

        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(
            raw -> "FAILED".equals(raw.getParseStatus())));
        assertThat(result.response()).contains("QnRtn=" + qnRtn);
    }

    /**
     * 密码错误返回认证失败且不泄露密码。
     */
    @Test
    void rejectsWrongPwAndReturnsQnRtn3() {
        doThrow(new org.dromara.gis.hj212.protocol.GisHj212ProtocolException(3, "HJ212设备认证失败"))
            .when(accessConfigResolver).authenticate(ArgumentMatchers.any(), ArgumentMatchers.eq("654321"));

        GisHj212HandleResult result = service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23").replace("PW=123456", "PW=654321")));

        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "FAILED".equals(raw.getParseStatus())
                && Long.valueOf(100L).equals(raw.getAccessConfigId())
                && !raw.getErrorMessage().contains("123456")
                && !raw.getErrorMessage().contains("654321")));
        assertThat(result.response()).contains("QnRtn=3");
    }

    /**
     * 接入配置不可用时先拒绝请求，不查询设备。
     */
    @Test
    void rejectsMissingAccessConfigBeforeDeviceLookup() {
        when(accessConfigResolver.resolveConfig())
            .thenThrow(new org.dromara.gis.hj212.protocol.GisHj212ProtocolException(2, "HJ212接入配置不存在或已停用"));

        GisHj212HandleResult result = service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23")));

        verify(monitorDeviceMapper, never()).selectByDeviceCode(ArgumentMatchers.any());
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(
            raw -> "FAILED".equals(raw.getParseStatus())));
        assertThat(result.response()).contains("QnRtn=2");
    }

    /**
     * 不支持的命令返回结果码8。
     */
    @Test
    void returnsQnRtn8ForUnsupportedCommand() {
        GisHj212HandleResult result = service.handle(frame(uploadData("3020", "DataTime=20260817122930")));

        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        assertThat(result.response()).contains("QnRtn=8");
    }

    /**
     * 单指标失败时其他指标继续写入并将raw标记为部分成功。
     */
    @Test
    void marksRawPartialSuccessWhenOneMetricFails() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(
                metric(301L, "PH", "pH", "w01018", null),
                metric(302L, "COD", "化学需氧量", "w21003", "mg/L")
            )));
        doThrow(new ServiceException("模拟指标失败")).doReturn(null)
            .when(monitorDataWriteService).write(ArgumentMatchers.any());

        service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23;w21003-Rtd=1.25")));

        verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "PARTIAL_SUCCESS".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("w01018")
                && !raw.getErrorMessage().contains("模拟指标失败")));
    }

    /**
     * 全部污染物未配置映射时上报仍成功并保留平台配置提示。
     */
    @Test
    void keepsRawSuccessfulWithNoticeWhenNoPollutantMappingExists() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(metric(301L, "PH", "pH", "w00000", null))));

        GisHj212HandleResult result = service.handle(
            frame(uploadData("2011", "DataTime=20260817122930;w01018-Rtd=7.23")));

        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "SUCCESS".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("未配置污染物编码")
                && raw.getErrorMessage().contains("w01018")));
        assertThat(result.response()).contains("QnRtn=1");
    }

    /**
     * 部分污染物未配置映射时只写入已配置指标且raw保持成功。
     */
    @Test
    void keepsRawSuccessfulWithNoticeWhenSomePollutantsAreUnconfigured() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(metric(301L, "PH", "pH", "w01018", null))));

        GisHj212HandleResult result = service.handle(frame(uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23;w21003-Rtd=1.25")));

        verify(monitorDataWriteService).write(ArgumentMatchers.<GisMonitorDataWriteBo>argThat(
            bo -> "PH".equals(bo.getMetricCode()) && "7.23".equals(bo.getMetricValue())));
        verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "SUCCESS".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("未配置污染物编码:w21003")
                && !raw.getErrorMessage().contains("写入失败")
                && !raw.getErrorMessage().contains("写入异常")));
        assertThat(result.response()).contains("QnRtn=1");
    }

    /**
     * 实时报文未解析出Rtd指标时仍将raw标记为失败。
     */
    @Test
    void keepsRawFailedWhenNoRealtimeMetricCanBeParsed() {
        GisHj212HandleResult result = service.handle(
            frame(uploadData("2011", "DataTime=20260817122930")));

        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        verify(rawDataMapper).updateById(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "FAILED".equals(raw.getParseStatus())
                && raw.getErrorMessage().contains("未解析到可写入污染物指标")));
        assertThat(result.response()).contains("QnRtn=1");
    }

    /**
     * 重复QN仍保留两条raw并重复尝试历史写入。
     */
    @Test
    void preservesDuplicateQnAsTwoRawAndHistoryWriteAttempts() {
        AtomicLong ids = new AtomicLong(200L);
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(ids.getAndIncrement());
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(ArgumentMatchers.any()))
            .thenReturn(GisCacheListValue.of(List.of(metric(301L, "PH", "pH", "w01018", null))));
        GisHj212Frame frame = frame(uploadData("2011", "DataTime=20260817122930;w01018-Rtd=7.23"));

        service.handle(frame);
        service.handle(frame);

        verify(rawDataMapper, times(2)).insert(ArgumentMatchers.<GisDeviceRawData>any());
        verify(monitorDataWriteService, times(2)).write(ArgumentMatchers.any());
    }

    /**
     * CRC错误保存原始帧并返回结果码9。
     */
    @Test
    void crcFailureStoresFailedRawWithoutMonitorWrite() {
        GisHj212Frame valid = frame(uploadData("2011", "DataTime=20260817122930;w01018-Rtd=7.23"));
        String raw = valid.rawContent().substring(0, valid.rawContent().length() - 6) + "0000\r\n";
        GisHj212Frame invalid = new GisHj212Frame(raw, valid.dataSegment(), "0000", RECEIVE_TIME);

        GisHj212HandleResult result = service.handle(invalid);

        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(stored ->
            raw.equals(stored.getRawContent()) && "FAILED".equals(stored.getParseStatus())));
        verify(monitorDataWriteService, never()).write(ArgumentMatchers.any());
        assertThat(result.response()).contains("QnRtn=9");
    }

    /**
     * 构造无效设备测试参数。
     *
     * @return 测试参数
     */
    private static Stream<Arguments> invalidDevices() {
        return Stream.of(
            Arguments.of(null, 4),
            Arguments.of(device("1", "HJ212"), 2),
            Arguments.of(device("0", "HTTP"), 2)
        );
    }

    /**
     * 构造测试设备。
     *
     * @param status 状态
     * @param protocolType 协议类型
     * @return 设备
     */
    private static GisMonitorDeviceVo device(String status, String protocolType) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("HJ212-001");
        device.setDeviceBrand("测试品牌");
        device.setDeviceModel("HJ-100");
        device.setStatus(status);
        device.setProtocolType(protocolType);
        return device;
    }

    /**
     * 构造测试接入配置。
     *
     * @return 接入配置
     */
    private static GisDeviceAccessConfigVo accessConfig() {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(100L);
        config.setAuthType("NONE");
        return config;
    }

    /**
     * 构造测试指标配置。
     *
     * @param id 配置ID
     * @param code 指标编码
     * @param name 指标名称
     * @param sourceField 来源字段
     * @param unit 单位
     * @return 指标配置
     */
    private static GisDeviceMetricConfigVo metric(Long id, String code, String name, String sourceField, String unit) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricConfigId(id);
        metric.setMetricCode(code);
        metric.setMetricName(name);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        return metric;
    }

    /**
     * 构造HJ212上传数据段。
     *
     * @param cn 命令编码
     * @param cpContent CP内容
     * @return 数据段
     */
    private static String uploadData(String cn, String cpContent) {
        return "QN=20260817123000000;ST=32;CN=" + cn
            + ";PW=123456;MN=HJ212-001;Flag=5;CP=&&" + cpContent + "&&";
    }

    /**
     * 构造完整HJ212测试帧。
     *
     * @param dataSegment 数据段
     * @return 完整帧
     */
    private static GisHj212Frame frame(String dataSegment) {
        int length = dataSegment.getBytes(StandardCharsets.US_ASCII).length;
        String crc = GisHj212Crc.calculateHex(dataSegment);
        String raw = "##" + String.format("%04d", length) + dataSegment + crc + "\r\n";
        return new GisHj212Frame(raw, dataSegment, crc, RECEIVE_TIME);
    }
}
