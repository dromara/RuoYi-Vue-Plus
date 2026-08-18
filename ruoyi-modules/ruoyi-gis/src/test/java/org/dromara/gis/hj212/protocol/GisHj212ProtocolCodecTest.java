package org.dromara.gis.hj212.protocol;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS HJ212协议编解码测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212ProtocolCodecTest {

    private static final String REALTIME_DATA =
        "QN=20260817123000000;ST=32;CN=2011;PW=123456;MN=HJ212-001;Flag=5;"
            + "CP=&&DataTime=20260817122930;w01018-Rtd=7.23,w01018-Flag=N;"
            + "w21003-Rtd=1.25,w21003-Flag=N&&";

    private final GisHj212ProtocolCodec codec = new GisHj212ProtocolCodec();

    /**
     * 校验厂商文档CRC16示例。
     */
    @Test
    void calculatesVendorDocumentCrc16Example() {
        String data = "QN=20160801085857223;ST=21;CN=1062;PW=123456;MN=A110000_0001;"
            + "Flag=9;CP=&&RtdInterval=10&&";

        assertThat(GisHj212Crc.calculateHex(data)).isEqualTo("3480");
    }

    /**
     * 校验现场设备277字节数据段CRC16。
     */
    @Test
    void calculatesFieldDeviceCrc16Example() {
        String data = "QN=20260818092101178;ST=21;CN=2011;PW=123456789;MN=EGI14004;Flag=9;"
            + "CP=&&DataTime=20260818092100;w21001-Rtd=2.68,w21001-Flag=N;"
            + "w21003-Rtd=1.06,w21003-Flag=N;w21011-Rtd=0.30,w21011-Flag=N;"
            + "w01019-Rtd=5.96,w01019-Flag=N;w21017-Rtd=0.37,w21017-Flag=N;"
            + "w20124-Rtd=2.26,w20124-Flag=N&&";

        assertThat(data).hasSize(277);
        assertThat(GisHj212Crc.calculateHex(data)).isEqualTo("8EC1");
    }

    /**
     * 校验实时数据的采集时间和Rtd指标解析。
     */
    @Test
    void decodesRealtimeMetricsAndDataTime() {
        GisHj212Message message = codec.decode(frame(REALTIME_DATA));

        assertThat(message.mn()).isEqualTo("HJ212-001");
        assertThat(message.collectTime()).isEqualTo(LocalDateTime.of(2026, 8, 17, 12, 29, 30));
        assertThat(message.metrics()).containsExactly(
            new GisHj212MetricValue("w01018", "Rtd", "7.23"),
            new GisHj212MetricValue("w21003", "Rtd", "1.25")
        );
        assertThat(message.requiresResponse()).isTrue();
    }

    /**
     * 校验统计命令只选择Avg指标。
     *
     * @param cn 命令编码
     */
    @ParameterizedTest
    @CsvSource({"2051", "2061", "2031"})
    void statisticCommandsChooseAverageMetrics(String cn) {
        String data = uploadData(cn,
            "DataTime=20260817122930;w01018-Rtd=9.99,w01018-Avg=7.50,w01018-Min=1.00,"
                + "w01018-Max=10.00,w01018-Cou=2,w01018-Flag=N");

        GisHj212Message message = codec.decode(frame(data));

        assertThat(message.metrics()).containsExactly(new GisHj212MetricValue("w01018", "Avg", "7.50"));
    }

    /**
     * 校验实时命令排除非Rtd字段。
     */
    @Test
    void realtimeCommandExcludesMinMaxCouAndFlagFields() {
        String data = uploadData("2011",
            "DataTime=20260817122930;w01018-Rtd=7.23,w01018-Min=1.00,w01018-Max=10.00,"
                + "w01018-Cou=2,w01018-Flag=N");

        assertThat(codec.decode(frame(data)).metrics())
            .containsExactly(new GisHj212MetricValue("w01018", "Rtd", "7.23"));
    }

    /**
     * 校验小写CRC文本可被接受。
     */
    @Test
    void acceptsLowercaseCrcText() {
        GisHj212Frame valid = frame(REALTIME_DATA);
        GisHj212Frame lowercase = new GisHj212Frame(
            valid.rawContent(), valid.dataSegment(), valid.crc().toLowerCase(), valid.receiveTime());

        assertThat(codec.decode(lowercase).mn()).isEqualTo("HJ212-001");
    }

    /**
     * 校验错误CRC返回结果码9。
     */
    @Test
    void rejectsBadCrcWithResultCodeNine() {
        GisHj212Frame valid = frame(REALTIME_DATA);
        GisHj212Frame invalid = new GisHj212Frame(
            valid.rawContent(), valid.dataSegment(), "0000", valid.receiveTime());

        assertThatThrownBy(() -> codec.decode(invalid))
            .isInstanceOfSatisfying(GisHj212ProtocolException.class,
                exception -> assertThat(exception.getResultCode()).isEqualTo(9));
    }

    /**
     * 校验必填字段缺失时返回对应协议结果码。
     *
     * @param data 数据段
     * @param resultCode 结果码
     */
    @ParameterizedTest
    @MethodSource("missingRequiredFields")
    void rejectsMissingRequiredFields(String data, int resultCode) {
        assertThatThrownBy(() -> codec.decode(frame(data)))
            .isInstanceOfSatisfying(GisHj212ProtocolException.class,
                exception -> assertThat(exception.getResultCode()).isEqualTo(resultCode));
    }

    /**
     * 校验DataTime使用严格格式解析。
     */
    @Test
    void rejectsInvalidDataTime() {
        String data = uploadData("2011", "DataTime=20260230122930;w01018-Rtd=7.23");

        assertThatThrownBy(() -> codec.decode(frame(data)))
            .isInstanceOf(GisHj212ProtocolException.class)
            .hasMessageContaining("DataTime");
    }

    /**
     * 校验非上报命令仍可解码并保持空指标。
     */
    @Test
    void decodesUnsupportedInboundCommandForBusinessLayerDecision() {
        GisHj212Message message = codec.decode(frame(uploadData("3020", "DataTime=20260817122930")));

        assertThat(message.cn()).isEqualTo("3020");
        assertThat(message.metrics()).isEmpty();
    }

    /**
     * 校验应答标志仅使用最低位。
     *
     * @param flag 标志值
     * @param expected 是否需要应答
     */
    @ParameterizedTest
    @CsvSource({"0,false", "1,true", "4,false", "5,true"})
    void requiresResponseUsesLowestFlagBit(String flag, boolean expected) {
        String data = REALTIME_DATA.replace("Flag=5", "Flag=" + flag);

        assertThat(codec.decode(frame(data)).requiresResponse()).isEqualTo(expected);
    }

    /**
     * 校验非法Flag返回结果码6。
     */
    @Test
    void rejectsNonNumericFlagWithResultCodeSix() {
        String data = REALTIME_DATA.replace("Flag=5", "Flag=X");

        assertThatThrownBy(() -> codec.decode(frame(data)))
            .isInstanceOfSatisfying(GisHj212ProtocolException.class,
                exception -> assertThat(exception.getResultCode()).isEqualTo(6));
    }

    /**
     * 校验请求应答帧的长度、CRC和业务字段均有效。
     */
    @Test
    void encodesCn9014RequestResponseWithValidLengthAndCrc() {
        GisHj212Message request = codec.decode(frame(REALTIME_DATA));
        String response = codec.encodeRequestResponse(request, 1);

        assertThat(response).startsWith("##").endsWith("\r\n");
        GisHj212Message decoded = codec.decode(frameFromRaw(response));
        assertThat(decoded.cn()).isEqualTo("9014");
        assertThat(decoded.st()).isEqualTo("91");
        assertThat(decoded.cp()).contains("QN=" + request.qn()).contains("QnRtn=1");
        assertThat(decoded.metrics()).isEmpty();
    }

    /**
     * 构造缺失必填字段的测试参数。
     *
     * @return 测试参数
     */
    private static Stream<Arguments> missingRequiredFields() {
        return Stream.of(
            Arguments.of(REALTIME_DATA.replace("QN=20260817123000000;", ""), 7),
            Arguments.of(REALTIME_DATA.replace("MN=HJ212-001;", ""), 4),
            Arguments.of(REALTIME_DATA.replace("CN=2011;", ""), 8),
            Arguments.of(REALTIME_DATA.substring(0, REALTIME_DATA.indexOf(";CP=")), 100)
        );
    }

    /**
     * 构造上传数据段。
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
     * 按数据段构造完整测试帧。
     *
     * @param data 数据段
     * @return 测试帧
     */
    private static GisHj212Frame frame(String data) {
        String crc = GisHj212Crc.calculateHex(data);
        String raw = "##" + String.format("%04d", data.length()) + data + crc + "\r\n";
        return new GisHj212Frame(raw, data, crc, LocalDateTime.of(2026, 8, 17, 12, 30));
    }

    /**
     * 从完整报文还原测试帧。
     *
     * @param raw 完整报文
     * @return 测试帧
     */
    private static GisHj212Frame frameFromRaw(String raw) {
        int dataLength = Integer.parseInt(raw.substring(2, 6));
        String data = raw.substring(6, 6 + dataLength);
        String crc = raw.substring(6 + dataLength, 10 + dataLength);
        return new GisHj212Frame(raw, data, crc, LocalDateTime.of(2026, 8, 17, 12, 30));
    }
}
