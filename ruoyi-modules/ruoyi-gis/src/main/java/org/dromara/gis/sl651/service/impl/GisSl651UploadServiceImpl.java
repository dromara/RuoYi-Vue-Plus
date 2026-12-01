package org.dromara.gis.sl651.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisAttachmentService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricSourceFieldIndex;
import org.dromara.gis.service.support.GisReportLogPolicySupport;
import org.dromara.gis.sl651.protocol.GisSl651Constants;
import org.dromara.gis.sl651.protocol.GisSl651Crc;
import org.dromara.gis.sl651.protocol.GisSl651Frame;
import org.dromara.gis.sl651.protocol.GisSl651ImagePacket;
import org.dromara.gis.sl651.protocol.GisSl651MetricValue;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolCodec;
import org.dromara.gis.sl651.protocol.GisSl651ProtocolException;
import org.dromara.gis.sl651.protocol.GisSl651TimingMessage;
import org.dromara.gis.sl651.service.GisSl651AccessConfigResolver;
import org.dromara.gis.sl651.service.GisSl651HandleResult;
import org.dromara.gis.sl651.service.GisSl651ImageSessionManager;
import org.dromara.gis.sl651.service.IGisSl651UploadService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SL651设备上传业务服务实现。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisSl651UploadServiceImpl implements IGisSl651UploadService {

    private static final String PROTOCOL_TYPE = "SL651";

    private static final String ATTACHMENT_BIZ_TYPE = "MONITOR_DEVICE";

    private static final String ATTACHMENT_TYPE = "SITE_IMAGE";

    private static final int ERROR_MESSAGE_MAX_LENGTH = 2000;

    private static final DateTimeFormatter IMAGE_FILE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final GisSl651ProtocolCodec protocolCodec;

    private final GisSl651AccessConfigResolver accessConfigResolver;

    private final GisSl651ImageSessionManager imageSessionManager;

    private final GisMonitorDeviceMapper monitorDeviceMapper;

    private final GisDeviceMetricConfigCacheService metricConfigCacheService;

    private final GisDeviceRawDataMapper rawDataMapper;

    private final IGisMonitorDataWriteService monitorDataWriteService;

    private final IGisAttachmentService attachmentService;

    /**
     * 处理一帧SL651设备报文。
     *
     * @param frame 完整报文帧
     * @return 处理结果
     */
    @Override
    public GisSl651HandleResult handle(GisSl651Frame frame) {
        if (frame == null) {
            return new GisSl651HandleResult(null, false);
        }
        if (frame.functionCode() == GisSl651Constants.FUNCTION_TIMING) {
            return handleTiming(frame);
        }
        if (frame.functionCode() == GisSl651Constants.FUNCTION_IMAGE) {
            return handleImage(frame);
        }
        recordFrameFailure(GisSl651Crc.toHex(frame.rawBytes()),
            "不支持的SL651功能码:" + frame.functionCode(), frame.receiveTime());
        return new GisSl651HandleResult(null, false);
    }

    /**
     * 处理定时报。
     *
     * @param frame 原始帧
     * @return 处理结果
     */
    private GisSl651HandleResult handleTiming(GisSl651Frame frame) {
        GisSl651TimingMessage message;
        try {
            message = protocolCodec.decodeTiming(frame);
        } catch (GisSl651ProtocolException | IllegalArgumentException exception) {
            recordFrameFailure(GisSl651Crc.toHex(frame.rawBytes()), exception.getMessage(),
                frame.receiveTime());
            return new GisSl651HandleResult(null, false);
        }
        GisDeviceAccessConfigVo accessConfig;
        try {
            accessConfig = accessConfigResolver.resolveConfig();
        } catch (GisSl651ProtocolException exception) {
            recordFrameFailure(GisSl651Crc.toHex(frame.rawBytes()), exception.getMessage(),
                frame.receiveTime());
            return new GisSl651HandleResult(null, false);
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(message.stationAddress());
        if (device == null) {
            saveRaw(null, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), "SL651设备不存在");
            return new GisSl651HandleResult(null, false);
        }
        if (!"0".equals(device.getStatus()) || !PROTOCOL_TYPE.equalsIgnoreCase(device.getProtocolType())) {
            saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(),
                "SL651设备已停用或协议不匹配");
            return new GisSl651HandleResult(null, false);
        }
        try {
            accessConfigResolver.authenticate(accessConfig, message.password());
        } catch (GisSl651ProtocolException exception) {
            saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), exception.getMessage());
            return new GisSl651HandleResult(null, false);
        }
        GisDeviceRawData raw = saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.SUCCESS.getCode(), null);
        writeTimingMetrics(message, device, frame, raw);
        return new GisSl651HandleResult(protocolCodec.encodeTimingAck(message, LocalDateTime.now()), false);
    }

    /**
     * 处理图片报分包。
     *
     * @param frame 原始帧
     * @return 处理结果
     */
    private GisSl651HandleResult handleImage(GisSl651Frame frame) {
        GisSl651ImagePacket packet;
        try {
            packet = protocolCodec.decodeImage(frame);
        } catch (GisSl651ProtocolException | IllegalArgumentException exception) {
            recordFrameFailure(GisSl651Crc.toHex(frame.rawBytes()), exception.getMessage(),
                frame.receiveTime());
            return new GisSl651HandleResult(null, false);
        }
        GisDeviceAccessConfigVo accessConfig;
        try {
            accessConfig = accessConfigResolver.resolveConfig();
        } catch (GisSl651ProtocolException exception) {
            recordFrameFailure(GisSl651Crc.toHex(frame.rawBytes()), exception.getMessage(),
                frame.receiveTime());
            return new GisSl651HandleResult(null, false);
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(packet.stationAddress());
        if (device == null) {
            saveImageRaw(null, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(), "SL651设备不存在");
            return new GisSl651HandleResult(null, false);
        }
        if (!"0".equals(device.getStatus()) || !PROTOCOL_TYPE.equalsIgnoreCase(device.getProtocolType())) {
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(),
                "SL651设备已停用或协议不匹配");
            return new GisSl651HandleResult(null, false);
        }
        try {
            accessConfigResolver.authenticate(accessConfig, packet.password());
        } catch (GisSl651ProtocolException exception) {
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(),
                exception.getMessage());
            return new GisSl651HandleResult(null, false);
        }

        GisSl651ImageSessionManager.ImageAcceptResult accepted;
        try {
            accepted = imageSessionManager.accept(packet);
        } catch (GisSl651ProtocolException exception) {
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(),
                exception.getMessage());
            return new GisSl651HandleResult(null, false);
        }
        if (accepted.imageData() != null) {
            handleCompleteImage(device, accessConfig, packet, accepted);
        }
        return new GisSl651HandleResult(protocolCodec.encodeImageAck(packet, accepted.sequence(), LocalDateTime.now()),
            false);
    }

    /**
     * 处理完整图片并保存到设备附件。
     *
     * @param device       设备
     * @param accessConfig 接入配置
     * @param packet       末包
     * @param accepted     图片会话结果
     */
    private void handleCompleteImage(GisMonitorDeviceVo device, GisDeviceAccessConfigVo accessConfig,
                                     GisSl651ImagePacket packet,
                                     GisSl651ImageSessionManager.ImageAcceptResult accepted) {
        byte[] imageData = accepted.imageData();
        if (!isJpeg(imageData)) {
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(),
                "SL651图片数据不是合法JPEG");
            return;
        }
        try {
            attachmentService.uploadBytes(ATTACHMENT_BIZ_TYPE, String.valueOf(device.getDeviceId()),
                ATTACHMENT_TYPE, "SL651图片报自动保存", buildImageFileName(device, accepted), "image/jpeg", imageData);
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.SUCCESS.getCode(), null);
        } catch (RuntimeException exception) {
            log.warn("SL651图片保存失败 deviceCode={}, exception={}, message={}", device.getDeviceCode(),
                exception.getClass().getSimpleName(), exception.getMessage());
            saveImageRaw(device, accessConfig, packet, GisRawDataParseStatusEnum.FAILED.getCode(),
                "SL651图片保存失败");
        }
    }

    /**
     * 构造图片文件名。
     *
     * @param device   设备
     * @param accepted 图片会话结果
     * @return 文件名
     */
    private String buildImageFileName(GisMonitorDeviceVo device,
                                      GisSl651ImageSessionManager.ImageAcceptResult accepted) {
        LocalDateTime time = accepted.sendTime() == null ? LocalDateTime.now() : accepted.sendTime();
        return "SL651_" + device.getDeviceCode() + "_" + IMAGE_FILE_TIME_FORMATTER.format(time) + ".jpg";
    }

    /**
     * 判断图片是否为JPEG。
     *
     * @param data 图片字节
     * @return true表示JPEG
     */
    private boolean isJpeg(byte[] data) {
        if (data == null || data.length < 4
            || (data[0] & 0xFF) != 0xFF || (data[1] & 0xFF) != 0xD8) {
            return false;
        }
        int start = Math.max(0, data.length - 64);
        for (int i = start; i < data.length - 1; i++) {
            if ((data[i] & 0xFF) == 0xFF && (data[i + 1] & 0xFF) == 0xD9) {
                return true;
            }
        }
        return false;
    }

    /**
     * 逐指标写入统一监测数据链路并更新raw最终状态。
     *
     * @param message 定时报消息
     * @param device  监测设备
     * @param frame   原始帧
     * @param raw     原始数据记录
     */
    private void writeTimingMetrics(GisSl651TimingMessage message, GisMonitorDeviceVo device,
                                    GisSl651Frame frame, GisDeviceRawData raw) {
        GisCacheListValue<GisDeviceMetricConfigVo> cached =
            metricConfigCacheService.selectEnabledByDeviceBrandModel(device);
        List<GisDeviceMetricConfigVo> configured = cached == null ? List.of() : cached.getItems();
        Map<String, GisDeviceMetricConfigVo> bySourceField =
            GisMetricSourceFieldIndex.build(configured, sourceField -> sourceField.toLowerCase(Locale.ROOT));

        int successCount = 0;
        List<String> notices = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (GisSl651MetricValue value : message.metrics()) {
            GisDeviceMetricConfigVo metric = bySourceField.get(value.identifier().toLowerCase(Locale.ROOT));
            if (metric == null) {
                notices.add("未配置SL651标识符:" + value.identifier());
                continue;
            }
            try {
                monitorDataWriteService.write(buildWriteBo(message, device, metric, value, frame,
                    raw == null ? null : raw.getRawDataId()));
                successCount++;
            } catch (ServiceException exception) {
                failures.add(value.identifier() + ":写入失败");
            } catch (RuntimeException exception) {
                failures.add(value.identifier() + ":写入异常");
            }
        }
        if (message.metrics().isEmpty()) {
            failures.add("未解析到可写入SL651指标");
        }
        if (raw == null || failures.isEmpty() && notices.isEmpty()) {
            return;
        }
        List<String> messages = new ArrayList<>(failures);
        messages.addAll(notices);
        if (failures.isEmpty()) {
            raw.setParseStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
        } else {
            raw.setParseStatus(successCount > 0
                ? GisRawDataParseStatusEnum.PARTIAL_SUCCESS.getCode()
                : GisRawDataParseStatusEnum.FAILED.getCode());
        }
        raw.setErrorMessage(truncate(String.join("；", messages)));
        rawDataMapper.updateById(raw);
    }

    /**
     * 构造统一监测写入对象。
     *
     * @param message 定时报消息
     * @param device  监测设备
     * @param metric  指标配置
     * @param value   协议指标值
     * @param frame   原始帧
     * @param rawDataId 原始数据ID
     * @return 写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(GisSl651TimingMessage message, GisMonitorDeviceVo device,
                                               GisDeviceMetricConfigVo metric, GisSl651MetricValue value,
                                               GisSl651Frame frame, Long rawDataId) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricConfigId(metric.getMetricConfigId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(value.value());
        bo.setMetricUnit(StringUtils.isNotBlank(metric.getUnit()) ? metric.getUnit() : value.unit());
        bo.setCollectTime(message.observeTime() == null ? message.sendTime() : message.observeTime());
        bo.setSourceType(GisMonitorDataSourceTypeEnum.SL651.getCode());
        bo.setRawDataId(rawDataId);
        bo.setRawContent(GisSl651Crc.toHex(frame.rawBytes()));
        bo.setRemark("SL651定时报，流水号=" + message.sequence());
        return bo;
    }

    /**
     * 保存定时报原始记录。
     *
     * @param device       设备
     * @param accessConfig 接入配置
     * @param frame        原始帧
     * @param status       解析状态
     * @param errorMessage 错误信息
     * @return 原始记录
     */
    private GisDeviceRawData saveRaw(GisMonitorDeviceVo device, GisDeviceAccessConfigVo accessConfig,
                                     GisSl651Frame frame, String status, String errorMessage) {
        if (!GisReportLogPolicySupport.shouldRecord(device, accessConfig)) {
            return null;
        }
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(device == null ? null : device.getDeviceId());
        raw.setAccessConfigId(accessConfig == null ? null : accessConfig.getConfigId());
        raw.setProtocolType(PROTOCOL_TYPE);
        raw.setRawContent(GisSl651Crc.toHex(frame.rawBytes()));
        raw.setReceiveTime(frame.receiveTime() == null ? LocalDateTime.now() : frame.receiveTime());
        raw.setParseStatus(status);
        raw.setErrorMessage(truncate(errorMessage));
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 保存图片报摘要记录，避免把完整图片分片写入文本字段。
     *
     * @param device       设备
     * @param accessConfig 接入配置
     * @param packet       图片分包
     * @param status       解析状态
     * @param errorMessage 错误信息
     * @return 原始记录
     */
    private GisDeviceRawData saveImageRaw(GisMonitorDeviceVo device, GisDeviceAccessConfigVo accessConfig,
                                          GisSl651ImagePacket packet, String status, String errorMessage) {
        if (!GisReportLogPolicySupport.shouldRecord(device, accessConfig)) {
            return null;
        }
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(device == null ? null : device.getDeviceId());
        raw.setAccessConfigId(accessConfig == null ? null : accessConfig.getConfigId());
        raw.setProtocolType(PROTOCOL_TYPE);
        raw.setRawContent("SL651图片报 总包=" + packet.totalPackets() + " 分包=" + packet.packetNo()
            + " 分片字节=" + packet.data().length);
        raw.setReceiveTime(LocalDateTime.now());
        raw.setParseStatus(status);
        raw.setErrorMessage(truncate(errorMessage));
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 记录网络层无法解码的失败帧。
     *
     * @param rawContent  原始报文十六进制内容
     * @param errorMessage 错误信息
     * @param receiveTime 接收时间
     */
    @Override
    public void recordFrameFailure(String rawContent, String errorMessage, LocalDateTime receiveTime) {
        if (StringUtils.isBlank(rawContent)) {
            return;
        }
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setProtocolType(PROTOCOL_TYPE);
        raw.setRawContent(rawContent);
        raw.setReceiveTime(receiveTime == null ? LocalDateTime.now() : receiveTime);
        raw.setParseStatus(GisRawDataParseStatusEnum.FAILED.getCode());
        raw.setErrorMessage(truncate(errorMessage));
        rawDataMapper.insert(raw);
    }

    /**
     * 截断错误信息。
     *
     * @param errorMessage 错误信息
     * @return 截断后的错误信息
     */
    private String truncate(String errorMessage) {
        return StringUtils.substring(errorMessage, 0, ERROR_MESSAGE_MAX_LENGTH);
    }
}
