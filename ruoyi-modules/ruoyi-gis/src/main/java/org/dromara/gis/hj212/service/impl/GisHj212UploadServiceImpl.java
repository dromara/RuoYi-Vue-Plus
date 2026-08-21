package org.dromara.gis.hj212.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.hj212.protocol.GisHj212Constants;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.protocol.GisHj212Message;
import org.dromara.gis.hj212.protocol.GisHj212MetricValue;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolCodec;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolException;
import org.dromara.gis.hj212.service.GisHj212AccessConfigResolver;
import org.dromara.gis.hj212.service.GisHj212HandleResult;
import org.dromara.gis.hj212.service.IGisHj212UploadService;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisReportLogPolicySupport;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * HJ212设备上传业务服务实现。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisHj212UploadServiceImpl implements IGisHj212UploadService {

    private static final String PROTOCOL_TYPE = "HJ212";

    private static final int ERROR_MESSAGE_MAX_LENGTH = 2000;

    private static final List<String> SUPPORTED_COMMANDS = List.of(
        GisHj212Constants.CN_REALTIME,
        GisHj212Constants.CN_MINUTE,
        GisHj212Constants.CN_HOUR,
        GisHj212Constants.CN_DAY
    );

    private final GisHj212ProtocolCodec protocolCodec;
    private final GisHj212AccessConfigResolver accessConfigResolver;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;

    /**
     * 处理一帧HJ212设备报文。
     *
     * @param frame 完整报文帧
     * @return 处理结果
     */
    @Override
    public GisHj212HandleResult handle(GisHj212Frame frame) {
        GisHj212Message message;
        try {
            message = protocolCodec.decode(frame);
        } catch (GisHj212ProtocolException exception) {
            recordFrameFailure(frame == null ? null : frame.rawContent(), exception.getMessage(),
                frame == null ? LocalDateTime.now() : frame.receiveTime());
            return resultForProtocolFailure(exception);
        }

        GisDeviceAccessConfigVo accessConfig;
        try {
            accessConfig = accessConfigResolver.resolveConfig();
        } catch (GisHj212ProtocolException exception) {
            recordFrameFailure(frame.rawContent(), exception.getMessage(), frame.receiveTime());
            return response(message, exception.getResultCode(), exception.isCloseConnection());
        }

        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(message.mn());
        if (device == null) {
            saveRaw(null, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), "HJ212设备不存在");
            return response(message, 4, false);
        }
        if (!"0".equals(device.getStatus()) || !PROTOCOL_TYPE.equalsIgnoreCase(device.getProtocolType())) {
            saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), "HJ212设备已停用或协议不匹配");
            return response(message, 2, false);
        }

        try {
            accessConfigResolver.authenticate(accessConfig, message.pw());
        } catch (GisHj212ProtocolException exception) {
            saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), exception.getMessage());
            return response(message, exception.getResultCode(), exception.isCloseConnection());
        }

        if (!SUPPORTED_COMMANDS.contains(message.cn())) {
            saveRaw(device, accessConfig, frame, GisRawDataParseStatusEnum.FAILED.getCode(), "HJ212命令不支持");
            return response(message, 8, false);
        }

        GisDeviceRawData raw = saveRaw(device, accessConfig, frame,
            GisRawDataParseStatusEnum.SUCCESS.getCode(), null);
        writeMetrics(message, device, frame, raw);
        return response(message, 1, false);
    }

    /**
     * 记录网络层无法解码的失败帧。
     *
     * @param rawContent 原始报文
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
     * 逐指标写入统一监测数据链路并更新raw最终状态。
     *
     * @param message 协议消息
     * @param device 监测设备
     * @param frame 原始帧
     * @param raw 原始数据记录
     */
    private void writeMetrics(GisHj212Message message, GisMonitorDeviceVo device, GisHj212Frame frame,
                              GisDeviceRawData raw) {
        GisCacheListValue<GisDeviceMetricConfigVo> cached =
            metricConfigCacheService.selectEnabledByDeviceBrandModel(device);
        List<GisDeviceMetricConfigVo> configured = cached == null ? List.of() : cached.getItems();
        Map<String, GisDeviceMetricConfigVo> bySourceField = configured.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getSourceField()))
            .collect(Collectors.toMap(
                metric -> metric.getSourceField().toLowerCase(Locale.ROOT),
                Function.identity(),
                (first, ignored) -> first,
                LinkedHashMap::new
            ));

        int successCount = 0;
        List<String> notices = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        for (GisHj212MetricValue value : message.metrics()) {
            GisDeviceMetricConfigVo metric = bySourceField.get(value.pollutantCode().toLowerCase(Locale.ROOT));
            if (metric == null) {
                notices.add("未配置污染物编码:" + value.pollutantCode());
                continue;
            }
            try {
                monitorDataWriteService.write(buildWriteBo(message, device, metric, value, frame,
                    raw == null ? null : raw.getRawDataId()));
                successCount++;
            } catch (ServiceException exception) {
                failures.add(value.pollutantCode() + ":写入失败");
            } catch (RuntimeException exception) {
                failures.add(value.pollutantCode() + ":写入异常");
            }
        }
        if (message.metrics().isEmpty()) {
            failures.add("未解析到可写入污染物指标");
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
     * @param message 协议消息
     * @param device 监测设备
     * @param metric 指标配置
     * @param value 协议指标值
     * @param frame 原始帧
     * @param rawDataId 原始数据ID
     * @return 写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(GisHj212Message message, GisMonitorDeviceVo device,
                                                GisDeviceMetricConfigVo metric, GisHj212MetricValue value,
                                                GisHj212Frame frame, Long rawDataId) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricConfigId(metric.getMetricConfigId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(value.value());
        bo.setMetricUnit(metric.getUnit());
        bo.setCollectTime(message.collectTime());
        bo.setSourceType(GisMonitorDataSourceTypeEnum.HJ212.getCode());
        bo.setRawDataId(rawDataId);
        bo.setRawContent(frame.rawContent());
        bo.setRemark("HJ212上传，QN=" + message.qn() + "，CN=" + message.cn() + "，ST=" + message.st());
        return bo;
    }

    /**
     * 保存一条原始报文记录。
     *
     * @param device 监测设备
     * @param accessConfig 接入配置
     * @param frame 原始帧
     * @param status 解析状态
     * @param errorMessage 错误信息
     * @return 原始报文记录
     */
    private GisDeviceRawData saveRaw(GisMonitorDeviceVo device, GisDeviceAccessConfigVo accessConfig,
                                     GisHj212Frame frame, String status, String errorMessage) {
        if (!GisReportLogPolicySupport.shouldRecord(device, accessConfig)) {
            return null;
        }
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(device == null ? null : device.getDeviceId());
        raw.setAccessConfigId(accessConfig == null ? null : accessConfig.getConfigId());
        raw.setProtocolType(PROTOCOL_TYPE);
        raw.setRawContent(frame.rawContent());
        raw.setReceiveTime(frame.receiveTime() == null ? LocalDateTime.now() : frame.receiveTime());
        raw.setParseStatus(status);
        raw.setErrorMessage(truncate(errorMessage));
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 构造协议异常处理结果。
     *
     * @param exception 协议异常
     * @return 处理结果
     */
    private GisHj212HandleResult resultForProtocolFailure(GisHj212ProtocolException exception) {
        if (StringUtils.isBlank(exception.getQn()) || StringUtils.isBlank(exception.getMn())) {
            return new GisHj212HandleResult(null, exception.isCloseConnection());
        }
        GisHj212Message request = new GisHj212Message(
            exception.getQn(), null, null, exception.getPw(), exception.getMn(), "1", null, null, List.of());
        return response(request, exception.getResultCode(), exception.isCloseConnection());
    }

    /**
     * 按请求应答标志构造处理结果。
     *
     * @param request 请求消息
     * @param qnRtn 请求返回码
     * @param closeConnection 是否关闭连接
     * @return 处理结果
     */
    private GisHj212HandleResult response(GisHj212Message request, int qnRtn, boolean closeConnection) {
        String response = request.requiresResponse() ? protocolCodec.encodeRequestResponse(request, qnRtn) : null;
        return new GisHj212HandleResult(response, closeConnection);
    }

    /**
     * 截断原始数据错误信息。
     *
     * @param errorMessage 错误信息
     * @return 截断后的错误信息
     */
    private String truncate(String errorMessage) {
        return StringUtils.substring(errorMessage, 0, ERROR_MESSAGE_MAX_LENGTH);
    }
}
