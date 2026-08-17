package org.dromara.gis.hj212.protocol;

import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * HJ 212-2017协议编解码器。
 *
 * @author Liu Hao
 */
@Component
public class GisHj212ProtocolCodec {

    private static final String CP_PREFIX = "CP=&&";

    private static final String CP_SUFFIX = "&&";

    private static final DateTimeFormatter DATA_TIME_FORMATTER = DateTimeFormatter
        .ofPattern("uuuuMMddHHmmss")
        .withResolverStyle(ResolverStyle.STRICT);

    private static final Set<String> STATISTIC_COMMANDS = Set.of(
        GisHj212Constants.CN_MINUTE, GisHj212Constants.CN_HOUR, GisHj212Constants.CN_DAY);

    /**
     * 解码HJ212完整帧。
     *
     * @param frame 完整帧
     * @return 协议消息
     */
    public GisHj212Message decode(GisHj212Frame frame) {
        String dataSegment = frame.dataSegment();
        ParsedFields parsed = parseFields(dataSegment);
        validateRequiredFields(parsed);
        validateCrc(frame, parsed);
        validateFlag(parsed);

        if (GisHj212Constants.CN_REQUEST_RESPONSE.equals(parsed.cn())) {
            return parsed.toMessage(null, List.of());
        }
        if (!isUploadCommand(parsed.cn())) {
            return parsed.toMessage(null, List.of());
        }

        LocalDateTime collectTime = parseCollectTime(parsed);
        return parsed.toMessage(collectTime, parseMetrics(parsed.cn(), parsed.cp()));
    }

    /**
     * 编码请求应答帧。
     *
     * @param request 原请求消息
     * @param qnRtn 请求返回码
     * @return 完整应答帧
     */
    public String encodeRequestResponse(GisHj212Message request, int qnRtn) {
        String dataSegment = "QN=" + nullToEmpty(request.qn())
            + ";ST=91;CN=" + GisHj212Constants.CN_REQUEST_RESPONSE
            + ";PW=" + nullToEmpty(request.pw())
            + ";MN=" + nullToEmpty(request.mn())
            + ";Flag=0;CP=&&QN=" + nullToEmpty(request.qn())
            + ";QnRtn=" + qnRtn + "&&";
        int dataLength = dataSegment.getBytes(StandardCharsets.US_ASCII).length;
        if (dataLength > 9999) {
            throw new GisHj212ProtocolException(100, "应答数据段长度超过四位十进制范围");
        }
        return GisHj212Constants.FRAME_HEADER + String.format("%04d", dataLength) + dataSegment
            + GisHj212Crc.calculateHex(dataSegment) + GisHj212Constants.FRAME_TERMINATOR;
    }

    /**
     * 解析顶层字段和完整CP块。
     *
     * @param dataSegment 数据段
     * @return 解析字段
     */
    private ParsedFields parseFields(String dataSegment) {
        int cpStart = dataSegment.indexOf(CP_PREFIX);
        String prefix = cpStart >= 0 ? dataSegment.substring(0, cpStart) : dataSegment;
        Map<String, String> fields = parseKeyValues(prefix, ";");
        String cp = null;
        if (cpStart >= 0) {
            int cpEnd = dataSegment.lastIndexOf(CP_SUFFIX);
            if (cpEnd >= cpStart + CP_PREFIX.length()) {
                cp = dataSegment.substring(cpStart + CP_PREFIX.length(), cpEnd);
            }
        }
        return new ParsedFields(fields.get("QN"), fields.get("ST"), fields.get("CN"), fields.get("PW"),
            fields.get("MN"), fields.get("Flag"), cp);
    }

    /**
     * 校验必填字段。
     *
     * @param parsed 解析字段
     */
    private void validateRequiredFields(ParsedFields parsed) {
        if (StringUtils.isBlank(parsed.qn())) {
            throw parsed.exception(7, "HJ212报文缺少QN");
        }
        if (StringUtils.isBlank(parsed.st())) {
            throw parsed.exception(5, "HJ212报文缺少ST");
        }
        if (StringUtils.isBlank(parsed.cn())) {
            throw parsed.exception(8, "HJ212报文缺少CN");
        }
        if (StringUtils.isBlank(parsed.mn())) {
            throw parsed.exception(4, "HJ212报文缺少MN");
        }
        if (StringUtils.isBlank(parsed.flag())) {
            throw parsed.exception(6, "HJ212报文缺少Flag");
        }
        if (parsed.cp() == null) {
            throw parsed.exception(100, "HJ212报文缺少CP");
        }
    }

    /**
     * 校验数据段CRC。
     *
     * @param frame 完整帧
     * @param parsed 解析字段
     */
    private void validateCrc(GisHj212Frame frame, ParsedFields parsed) {
        String expected = GisHj212Crc.calculateHex(frame.dataSegment());
        if (StringUtils.isBlank(frame.crc()) || !expected.equalsIgnoreCase(frame.crc())) {
            throw parsed.exception(9, "HJ212报文CRC校验失败");
        }
    }

    /**
     * 校验Flag是十进制整数。
     *
     * @param parsed 解析字段
     */
    private void validateFlag(ParsedFields parsed) {
        try {
            Integer.parseInt(parsed.flag());
        } catch (NumberFormatException exception) {
            throw parsed.exception(6, "HJ212报文Flag不是十进制整数");
        }
    }

    /**
     * 解析严格格式的采集时间。
     *
     * @param parsed 解析字段
     * @return 采集时间
     */
    private LocalDateTime parseCollectTime(ParsedFields parsed) {
        Map<String, String> cpFields = parseKeyValues(parsed.cp(), ";");
        String dataTime = cpFields.get("DataTime");
        if (StringUtils.isBlank(dataTime)) {
            throw parsed.exception(100, "HJ212报文CP缺少DataTime");
        }
        try {
            return LocalDateTime.parse(dataTime, DATA_TIME_FORMATTER);
        } catch (DateTimeParseException exception) {
            throw parsed.exception(100, "HJ212报文DataTime格式错误");
        }
    }

    /**
     * 按命令类型解析有序指标列表。
     *
     * @param cn 命令编码
     * @param cp CP内容
     * @return 指标列表
     */
    private List<GisHj212MetricValue> parseMetrics(String cn, String cp) {
        String expectedField = GisHj212Constants.CN_REALTIME.equals(cn) ? "Rtd" : "Avg";
        List<GisHj212MetricValue> metrics = new ArrayList<>();
        for (String group : cp.split(";")) {
            for (String entry : group.split(",")) {
                int equalsIndex = entry.indexOf('=');
                if (equalsIndex <= 0) {
                    continue;
                }
                String fieldName = entry.substring(0, equalsIndex);
                int fieldSeparator = fieldName.lastIndexOf('-');
                if (fieldSeparator <= 0 || !expectedField.equals(fieldName.substring(fieldSeparator + 1))) {
                    continue;
                }
                metrics.add(new GisHj212MetricValue(fieldName.substring(0, fieldSeparator), expectedField,
                    entry.substring(equalsIndex + 1)));
            }
        }
        return metrics;
    }

    /**
     * 判断命令是否为本期支持的上传命令。
     *
     * @param cn 命令编码
     * @return true表示上传命令
     */
    private boolean isUploadCommand(String cn) {
        return GisHj212Constants.CN_REALTIME.equals(cn) || STATISTIC_COMMANDS.contains(cn);
    }

    /**
     * 按分隔符解析键值字段。
     *
     * @param content 字段文本
     * @param delimiter 字段分隔符
     * @return 字段映射
     */
    private Map<String, String> parseKeyValues(String content, String delimiter) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (String entry : content.split(delimiter)) {
            int equalsIndex = entry.indexOf('=');
            if (equalsIndex > 0) {
                fields.put(entry.substring(0, equalsIndex), entry.substring(equalsIndex + 1));
            }
        }
        return fields;
    }

    /**
     * 将空值转换为空字符串。
     *
     * @param value 原值
     * @return 非空字符串
     */
    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    /**
     * 顶层字段解析结果。
     *
     * @param qn 请求编号
     * @param st 系统编码
     * @param cn 命令编码
     * @param pw 访问密码
     * @param mn 设备编号
     * @param flag 应答标志
     * @param cp CP内容
     */
    private record ParsedFields(String qn, String st, String cn, String pw, String mn, String flag, String cp) {

        /**
         * 转换为协议消息。
         *
         * @param collectTime 采集时间
         * @param metrics 指标列表
         * @return 协议消息
         */
        private GisHj212Message toMessage(LocalDateTime collectTime, List<GisHj212MetricValue> metrics) {
            return new GisHj212Message(qn, st, cn, pw, mn, flag, cp, collectTime, metrics);
        }

        /**
         * 创建携带可恢复上下文的协议异常。
         *
         * @param resultCode 协议结果码
         * @param message 错误描述
         * @return 协议异常
         */
        private GisHj212ProtocolException exception(int resultCode, String message) {
            return new GisHj212ProtocolException(resultCode, message, qn, mn, pw);
        }
    }
}
