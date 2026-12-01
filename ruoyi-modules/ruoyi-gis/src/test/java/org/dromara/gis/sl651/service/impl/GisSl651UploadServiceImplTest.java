package org.dromara.gis.sl651.service.impl;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.dromara.gis.config.GisSl651Properties;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisAttachmentService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.sl651.netty.GisSl651FrameDecoder;
import org.dromara.gis.sl651.protocol.GisSl651Crc;
import org.dromara.gis.sl651.protocol.GisSl651Frame;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolCodec;
import org.dromara.gis.sl651.service.GisSl651AccessConfigResolver;
import org.dromara.gis.sl651.service.GisSl651HandleResult;
import org.dromara.gis.sl651.service.GisSl651ImageSessionManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * SL651设备上传业务闭环测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651UploadServiceImplTest {

    private static final String TIMING_HEX =
        "7E7E0100000000010000320035020016230719134029F1F1000000000148F0F0"
            + "2307191340392300001234371B005678272B000000556660300000000077883812120003294D";

    private final GisSl651AccessConfigResolver accessConfigResolver = mock(GisSl651AccessConfigResolver.class);

    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);

    private final GisDeviceMetricConfigCacheService metricConfigCacheService = mock(GisDeviceMetricConfigCacheService.class);

    private final GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);

    private final IGisMonitorDataWriteService monitorDataWriteService = mock(IGisMonitorDataWriteService.class);

    private final IGisAttachmentService attachmentService = mock(IGisAttachmentService.class);

    private GisSl651UploadServiceImpl service;

    /**
     * 初始化默认成功依赖。
     */
    @BeforeEach
    void setUp() {
        GisSl651Properties properties = new GisSl651Properties();
        service = new GisSl651UploadServiceImpl(new GisSl651ProtocolCodec(), accessConfigResolver,
            new GisSl651ImageSessionManager(properties), monitorDeviceMapper, metricConfigCacheService,
            rawDataMapper, monitorDataWriteService, attachmentService);
        when(accessConfigResolver.resolveConfig()).thenReturn(accessConfig());
        doNothing().when(accessConfigResolver).authenticate(any(), any());
        when(monitorDeviceMapper.selectByDeviceCode("0000000001")).thenReturn(device());
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(200L);
            return 1;
        }).when(rawDataMapper).insert(any(GisDeviceRawData.class));
    }

    @Test
    void shouldWriteTimingMetricsAndReturnTimingAck() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(any()))
            .thenReturn(GisCacheListValue.of(List.of(metric("3923", "waterLevel", "m"))));

        GisSl651HandleResult result = service.handle(decode(TIMING_HEX));

        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService).write(captor.capture());
        assertThat(captor.getValue().getMetricCode()).isEqualTo("waterLevel");
        assertThat(captor.getValue().getMetricValue()).isEqualTo("1.234");
        assertThat(captor.getValue().getSourceType()).isEqualTo("SL651");
        assertThat(captor.getValue().getRawDataId()).isEqualTo(200L);
        assertThat(result.response()).hasSize(25);
        assertThat(GisSl651Crc.toHex(result.response())).startsWith("7E7E0000000001010000328008020016");
    }

    @Test
    void shouldRejectUnknownDeviceAndSaveFailedRaw() {
        when(monitorDeviceMapper.selectByDeviceCode("0000000001")).thenReturn(null);

        GisSl651HandleResult result = service.handle(decode(TIMING_HEX));

        assertThat(result.response()).isNull();
        verify(monitorDataWriteService, never()).write(any());
        verify(rawDataMapper).insert(any(GisDeviceRawData.class));
    }

    @Test
    void shouldAssembleImageAndSaveAttachmentOnce() {
        when(attachmentService.uploadBytes(anyString(), anyString(), anyString(), anyString(), anyString(),
            anyString(), any(byte[].class))).thenReturn(null);
        byte[] firstPayload = new byte[512];
        firstPayload[0] = (byte) 0xFF;
        firstPayload[1] = (byte) 0xD8;
        byte[] secondPayload = new byte[340];
        secondPayload[338] = (byte) 0xFF;
        secondPayload[339] = (byte) 0xD9;
        byte[] first = buildImageFrame(1, 2, 79, firstPayload, false);
        byte[] second = buildImageFrame(2, 2, 0, secondPayload, true);

        GisSl651HandleResult firstResult = service.handle(decode(GisSl651Crc.toHex(first)));
        GisSl651HandleResult secondResult = service.handle(decode(GisSl651Crc.toHex(second)));

        assertThat(firstResult.response()).hasSize(28);
        assertThat(secondResult.response()).hasSize(28);
        ArgumentCaptor<byte[]> imageCaptor = ArgumentCaptor.forClass(byte[].class);
        verify(attachmentService).uploadBytes(eq("MONITOR_DEVICE"), eq("10"), eq("SITE_IMAGE"), anyString(),
            anyString(), eq("image/jpeg"), imageCaptor.capture());
        assertThat(imageCaptor.getValue()).hasSize(852);
        assertThat(imageCaptor.getValue()[0]).isEqualTo((byte) 0xFF);
        assertThat(imageCaptor.getValue()[1]).isEqualTo((byte) 0xD8);
        verify(rawDataMapper).insert(any(GisDeviceRawData.class));
    }

    /**
     * 解码测试帧。
     *
     * @param hex 帧十六进制
     * @return 帧对象
     */
    private GisSl651Frame decode(String hex) {
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        channel.writeInbound(Unpooled.wrappedBuffer(GisSl651Crc.fromHex(hex)));
        GisSl651Frame frame = channel.readInbound();
        channel.finishAndReleaseAll();
        return frame;
    }

    /**
     * 构造图片报测试帧。
     *
     * @param packetNo 分包号
     * @param totalPackets 总包数
     * @param sequence 流水号
     * @param payload 图片分片
     * @param last 是否末包
     * @return 帧字节
     */
    private byte[] buildImageFrame(int packetNo, int totalPackets, int sequence, byte[] payload, boolean last) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        int count = ((totalPackets & 0x0FFF) << 12) | (packetNo & 0x0FFF);
        data.write((count >>> 16) & 0xFF);
        data.write((count >>> 8) & 0xFF);
        data.write(count & 0xFF);
        if (packetNo == 1) {
            writeShort(data, sequence);
            data.writeBytes(org.dromara.gis.sl651.protocol.GisSl651Bcd.encodeDateTime(
                LocalDateTime.of(2023, 7, 19, 17, 35, 28), 6));
            data.write(0xF1);
            data.write(0xF1);
            data.writeBytes(GisSl651Crc.fromHex("0000000001"));
            data.write(0x48);
            data.write(0xF0);
            data.write(0xF0);
            data.writeBytes(org.dromara.gis.sl651.protocol.GisSl651Bcd.encodeDateTime(
                LocalDateTime.of(2023, 7, 19, 17, 35), 5));
            data.write(0xF3);
            data.write(0xF3);
        }
        data.writeBytes(payload);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(0x7E);
        output.write(0x7E);
        output.write(1);
        output.writeBytes(GisSl651Crc.fromHex("0000000001"));
        output.writeBytes(GisSl651Crc.fromHex("0000"));
        output.write(0x36);
        writeShort(output, data.size());
        output.write(0x16);
        output.writeBytes(data.toByteArray());
        output.write(last ? 0x03 : 0x17);
        int crc = GisSl651Crc.calculate(output.toByteArray(), 0, output.size());
        output.write((crc >>> 8) & 0xFF);
        output.write(crc & 0xFF);
        return output.toByteArray();
    }

    /**
     * 写入无符号 short。
     *
     * @param output 输出流
     * @param value 值
     */
    private void writeShort(ByteArrayOutputStream output, int value) {
        output.write((value >>> 8) & 0xFF);
        output.write(value & 0xFF);
    }

    /**
     * 构造测试设备。
     *
     * @return 设备
     */
    private GisMonitorDeviceVo device() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("0000000001");
        device.setDeviceBrand("测试品牌");
        device.setDeviceModel("RM-LS-400XC");
        device.setStatus("0");
        device.setProtocolType("SL651");
        return device;
    }

    /**
     * 构造测试接入配置。
     *
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo accessConfig() {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(100L);
        config.setAuthType("NONE");
        return config;
    }

    /**
     * 构造测试指标配置。
     *
     * @param sourceField 来源字段
     * @param code 指标编码
     * @param unit 单位
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo metric(String sourceField, String code, String unit) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricConfigId(301L);
        metric.setMetricCode(code);
        metric.setMetricName(code);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        return metric;
    }
}
