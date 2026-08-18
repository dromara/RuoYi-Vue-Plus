package org.dromara.gis.hj212.simulator;

import org.dromara.gis.hj212.protocol.GisHj212Crc;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.protocol.GisHj212Message;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolCodec;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * HJ212独立设备上报模拟器。
 *
 * @author Liu Hao
 */
public final class GisHj212DeviceSimulator {

    /** 默认服务端地址。 */
    private static final String DEFAULT_HOST = "127.0.0.1";

    /** 默认服务端端口。 */
    private static final int DEFAULT_PORT = 9021;

    /** 默认密码。 */
    private static final String PASSWORD = "123456789";

    /** 默认设备编号。 */
    private static final String DEFAULT_MN = "HJ212-001";

    /** 默认上报间隔秒数。 */
    private static final int DEFAULT_INTERVAL_SECONDS = 5;

    /** TCP连接超时毫秒数。 */
    private static final int CONNECT_TIMEOUT_MILLIS = 1000000;

    /** TCP应答读取超时毫秒数。 */
    private static final int READ_TIMEOUT_MILLIS = 10000;

    /** 服务端应答最大字节数。 */
    private static final int MAX_RESPONSE_LENGTH = 16384;

    /** HJ212请求编号格式。 */
    private static final DateTimeFormatter QN_FORMATTER =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    /** HJ212采集时间格式。 */
    private static final DateTimeFormatter DATA_TIME_FORMATTER =
        DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 协议编解码器。 */
    private static final GisHj212ProtocolCodec PROTOCOL_CODEC = new GisHj212ProtocolCodec();

    /** 模拟器配置。 */
    private final Config config;

    /** 当前TCP连接。 */
    private volatile Socket socket;

    /** 持续运行标志。 */
    private volatile boolean running = true;

    /**
     * 创建独立设备模拟器。
     *
     * @param config 模拟器配置
     */
    public GisHj212DeviceSimulator(Config config) {
        if (config == null) {
            throw new IllegalArgumentException("config不能为空");
        }
        this.config = config;
    }

    /**
     * 启动独立设备模拟器并持续上报数据。
     *
     * @param args 命令行参数，依次为host、port、mn、pw、intervalSeconds
     */
    public static void main(String[] args) {
        GisHj212DeviceSimulator simulator;
        try {
            simulator = new GisHj212DeviceSimulator(parseArgs(args));
        } catch (IllegalArgumentException exception) {
            System.err.println("HJ212模拟器参数错误: " + exception.getMessage());
            return;
        }
        Runtime.getRuntime().addShutdownHook(new Thread(simulator::stop, "hj212-simulator-shutdown"));
        try {
            simulator.run();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.err.println("HJ212模拟器已中断");
        } catch (IOException exception) {
            if (simulator.running) {
                System.err.println("HJ212模拟器连接异常: " + exception.getMessage());
            }
        }
    }

    /**
     * 解析命令行连接参数。
     *
     * @param args 命令行参数，依次为host、port、mn、pw、intervalSeconds
     * @return 模拟器配置
     */
    public static Config parseArgs(String[] args) {
        if (args == null || args.length > 5) {
            throw new IllegalArgumentException("最多支持5个参数: host port mn pw intervalSeconds");
        }
        String host = valueOrDefault(args, 0, DEFAULT_HOST);
        String portText = valueOrDefault(args, 1, String.valueOf(DEFAULT_PORT));
        String mn = valueOrDefault(args, 2, DEFAULT_MN);
        String pw = valueOrDefault(args, 3, PASSWORD);
        String intervalText = valueOrDefault(args, 4, String.valueOf(DEFAULT_INTERVAL_SECONDS));
        if (host.isBlank()) {
            throw new IllegalArgumentException("host不能为空");
        }
        if (mn.isBlank()) {
            throw new IllegalArgumentException("mn不能为空");
        }
        int port = parseInteger(portText, "port");
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("port必须在1到65535之间");
        }
        int intervalSeconds = parseInteger(intervalText, "intervalSeconds");
        if (intervalSeconds <= 0) {
            throw new IllegalArgumentException("intervalSeconds必须大于0");
        }
        return new Config(host, port, mn, pw, intervalSeconds);
    }

    /**
     * 构造一条HJ212实时数据完整帧。
     *
     * @param config 模拟器配置
     * @param collectTime 采集时间
     * @param w01018 指标w01018数值
     * @param w21003 指标w21003数值
     * @return 完整HJ212帧
     */
    public static String buildRealtimeFrame(Config config, LocalDateTime collectTime,
                                            double w01018, double w21003) {
        if (config == null || collectTime == null) {
            throw new IllegalArgumentException("config和collectTime不能为空");
        }
        String qn = collectTime.format(QN_FORMATTER);
        String dataTime = collectTime.format(DATA_TIME_FORMATTER);
        String data = String.format(Locale.US,
            "QN=%s;ST=32;CN=2011;PW=%s;MN=%s;Flag=5;CP=&&DataTime=%s;"
                + "w01018-Rtd=%.2f,w01018-Flag=N,w21003-Rtd=%.2f,w21003-Flag=N&&",
            qn, config.pw(), config.mn(), dataTime, w01018, w21003);
        int dataLength = data.getBytes(StandardCharsets.US_ASCII).length;
        if (dataLength > 9999) {
            throw new IllegalArgumentException("HJ212数据段长度超过四位范围");
        }
        return "##" + String.format(Locale.ROOT, "%04d", dataLength) + data
            + GisHj212Crc.calculateHex(data) + "\r\n";

        //return "##0277QN=20260818092101178;ST=21;CN=2011;PW=123456789;MN=EGI14004;Flag=9;CP=&&DataTime=20260818092100;w21001-Rtd=2.68,w21001-Flag=N;w21003-Rtd=1.06,w21003-Flag=N;w21011-Rtd=0.30,w21011-Flag=N;w01019-Rtd=5.96,w01019-Flag=N;w21017-Rtd=0.37,w21017-Flag=N;w20124-Rtd=2.26,w20124-Flag=N&&8EC1"  + "\r\n";
    }

    /**
     * 解码服务端返回的完整HJ212帧。
     *
     * @param raw 完整HJ212帧
     * @return 协议消息
     */
    public static GisHj212Message decodeResponse(String raw) {
        if (raw == null || raw.length() < 12 || !raw.startsWith("##") || !raw.endsWith("\r\n")) {
            throw new IllegalArgumentException("不是完整HJ212帧");
        }
        int dataLength;
        try {
            dataLength = Integer.parseInt(raw.substring(2, 6));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("HJ212长度字段无效", exception);
        }
        int dataStart = 6;
        int crcStart = dataStart + dataLength;
        int expectedLength = crcStart + 4 + 2;
        if (dataLength <= 0 || raw.length() != expectedLength) {
            throw new IllegalArgumentException("HJ212帧长度与长度字段不一致");
        }
        String data = raw.substring(dataStart, crcStart);
        String crc = raw.substring(crcStart, crcStart + 4);
        return PROTOCOL_CODEC.decode(new GisHj212Frame(raw, data, crc, LocalDateTime.now()));
    }

    /**
     * 从输入流读取一个以CRLF结束的完整HJ212帧。
     *
     * @param input TCP输入流
     * @return 完整HJ212帧
     * @throws IOException 连接关闭、响应过长或读取失败
     */
    static String readFrame(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int previous = -1;
        int current;
        while ((current = input.read()) >= 0) {
            output.write(current);
            if (output.size() > MAX_RESPONSE_LENGTH) {
                throw new IOException("HJ212服务端应答超过最大长度");
            }
            if (previous == '\r' && current == '\n') {
                return output.toString(StandardCharsets.US_ASCII);
            }
            previous = current;
        }
        throw new IOException("服务端已关闭连接，未读取到完整HJ212应答");
    }

    /**
     * 建立TCP长连接并按配置间隔持续上报。
     *
     * @throws IOException TCP连接或读写失败
     * @throws InterruptedException 等待上报间隔时线程被中断
     */
    private void run() throws IOException, InterruptedException {
        try (Socket connection = new Socket()) {
            socket = connection;
            connection.connect(new InetSocketAddress(config.host(), config.port()), CONNECT_TIMEOUT_MILLIS);
            connection.setSoTimeout(READ_TIMEOUT_MILLIS);
            System.out.printf("HJ212模拟器已连接 host=%s port=%d mn=%s passwordConfigured=%s intervalSeconds=%d%n",
                config.host(), config.port(), config.mn(), !config.pw().isEmpty(), config.intervalSeconds());
            try (InputStream input = connection.getInputStream(); OutputStream output = connection.getOutputStream()) {
                while (running) {
                    reportOnce(input, output);
                    if (running) {
                        Thread.sleep(config.intervalSeconds() * 1000L);
                    }
                }
            }
        } finally {
            socket = null;
        }
    }

    /**
     * 生成并发送一条实时数据，随后读取服务端应答。
     *
     * @param input TCP输入流
     * @param output TCP输出流
     * @throws IOException TCP读写失败
     */
    private void reportOnce(InputStream input, OutputStream output) throws IOException {
        LocalDateTime collectTime = LocalDateTime.now();
        double w01018 = ThreadLocalRandom.current().nextDouble(6.5, 8.5);
        double w21003 = ThreadLocalRandom.current().nextDouble(0.8, 1.6);
        String request = buildRealtimeFrame(config, collectTime, w01018, w21003);
        output.write(request.getBytes(StandardCharsets.US_ASCII));
        output.flush();

        String responseRaw = readFrame(input);
        GisHj212Message response = decodeResponse(responseRaw);
        System.out.printf("%n[%s] 发送实时数据 mn=%s w01018=%.2f w21003=%.2f%n%s%n",
            collectTime, config.mn(), w01018, w21003, sanitizePassword(request));
        System.out.printf("[%s] 收到应答 qn=%s qnRtn=%s%n%s%n",
            LocalDateTime.now(), response.qn(), responseField(response.cp(), "QnRtn"),
            sanitizePassword(responseRaw));
    }

    /**
     * 停止持续上报并关闭当前连接。
     */
    private void stop() {
        running = false;
        Socket connection = socket;
        if (connection != null) {
            try {
                connection.close();
            } catch (IOException ignored) {
                // 关闭钩子不覆盖主流程中的原始连接异常。
            }
        }
    }

    /**
     * 从CP字段提取指定响应值。
     *
     * @param cp CP内容
     * @param fieldName 字段名
     * @return 字段值，未找到时返回空字符串
     */
    private static String responseField(String cp, String fieldName) {
        if (cp == null) {
            return "";
        }
        for (String entry : cp.split(";")) {
            int separator = entry.indexOf('=');
            if (separator > 0 && fieldName.equals(entry.substring(0, separator))) {
                return entry.substring(separator + 1);
            }
        }
        return "";
    }

    /**
     * 脱敏日志中的HJ212密码字段。
     *
     * @param raw 原始报文
     * @return 密码脱敏后的报文
     */
    private static String sanitizePassword(String raw) {
        return raw.replaceAll("(?i)(PW=)[^;]*", "$1***");
    }

    /**
     * 读取带默认值的参数。
     *
     * @param args 原始参数
     * @param index 参数下标
     * @param defaultValue 默认值
     * @return 参数值
     */
    private static String valueOrDefault(String[] args, int index, String defaultValue) {
        return index < args.length && args[index] != null ? args[index] : defaultValue;
    }

    /**
     * 解析整数参数。
     *
     * @param value 参数文本
     * @param name 参数名
     * @return 整数值
     */
    private static int parseInteger(String value, String name) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(name + "必须是整数", exception);
        }
    }

    /**
     * 模拟器启动配置。
     *
     * @param host 服务端地址
     * @param port 服务端端口
     * @param mn 设备编号
     * @param pw 设备密码
     * @param intervalSeconds 上报间隔秒数
     */
    public record Config(String host, int port, String mn, String pw, int intervalSeconds) {
    }
}
