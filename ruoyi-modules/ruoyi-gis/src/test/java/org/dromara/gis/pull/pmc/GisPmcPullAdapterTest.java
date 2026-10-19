package org.dromara.gis.pull.pmc;

import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.pull.GisDevicePullContext;
import org.dromara.gis.pull.GisDevicePullException;
import org.dromara.gis.pull.GisDevicePullPlatformException;
import org.dromara.gis.pull.GisDevicePullReading;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 污染源在线监测平台拉取适配器测试。
 *
 * <p>全部基于离线 HTML 替身，不联网：目标站点是县级政务平台，
 * 数据每分钟都在变、也可能整站不可用，把实网塞进单测只会得到不稳定的红灯。
 * 其中「污水 + 实时数据」页面用的是从真实平台抓下来的 fixture，
 * 覆盖容器表嵌套、表头空白折叠、编码藏在 href 这些真实坑。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisPmcPullAdapterTest {

    /**
     * 真实平台页面 fixture（污水 + 实时数据）。
     */
    private static final String WATER_REALTIME_FIXTURE = "tools/tests/fixtures/monitor_pmc_water_realtime.html";

    /**
     * 平台污水实时视图的站点数。
     */
    private static final int STATION_COUNT = 49;

    /**
     * 平台污水实时视图的企业编码去重数：49 个站点里有 4 个企业各占两个排放口。
     */
    private static final int DISTINCT_CORP_COUNT = 45;

    private static final LocalDateTime SERVER_TIME = LocalDateTime.of(2026, 9, 15, 14, 38, 0);

    /**
     * 登录页替身，只保留登录报文构造真正需要的字段。
     */
    private static final String LOGIN_PAGE = """
        <html><head><title>登录</title></head><body>
        <form method="post" action="Login.aspx" id="form1">
        <input type="hidden" name="__VIEWSTATE" value="LOGIN-VIEWSTATE" />
        <input type="hidden" name="__EVENTVALIDATION" value="LOGIN-EVENTVALIDATION" />
        <input name="txtUser" type="text" id="txtUser" />
        <input name="txtPassword" type="password" id="txtPassword" />
        <input name="input1" type="text" id="input1" />
        <input name="checkCode" id="checkCode" readonly="readonly" type="text" value="ABCD" />
        <input type="submit" name="btnLogin" value="登录" id="btnLogin" />
        </form></body></html>
        """;

    /**
     * 业务入口页替身：内容无所谓，只要不带未登录/错误页标记。
     */
    private static final String PRIME_PAGE = "<html><body><div>全椒县污染源在线监测平台</div></body></html>";

    /**
     * 未登录响应替身。
     *
     * <p>整页只有一个 {@code <script>}，标记文本就在脚本里——这是最容易被漏判的形态：
     * 若先取纯文本再判断，脚本内容不会出现在文本里，于是「掉登录」被误判成「解析到 0 行」。</p>
     */
    private static final String NOT_LOGGED_IN_PAGE = """
        <html><body><script>alert('您未登录或登录已超时！');location.href='../Login.aspx';</script></body></html>
        """;

    /**
     * 平台错误页替身（「废气 + 实时数据」组合的实测响应）。
     */
    private static final String SITE_ERROR_PAGE = """
        <html><body><div>您访问的页面不能正常显示，请联系系统管理员。</div></body></html>
        """;

    private StubSession session;

    private GisPmcPullAdapter adapter;

    /**
     * 初始化替身会话与适配器。
     */
    @BeforeEach
    void setUp() {
        session = new StubSession();
        adapter = new GisPmcPullAdapter(session);
    }

    // ------------------------------------------------------------------ 登录

    /**
     * 登录报文按平台规则构造：口令先 Base64，验证码两侧填同值。
     */
    @Test
    void buildsLoginFormWithBase64PasswordAndMatchingCaptcha() {
        session.dataPage = realtimeFixture();
        session.put(waterRealtimePage());

        List<GisDevicePullReading> readings = adapter.fetch(context("jkq", "qjjkq@2020", "001", 1));

        assertThat(readings).isNotEmpty();
        assertThat(session.loginForms).as("每轮只登录一次").hasSize(1);
        Map<String, String> login = session.loginForms.getFirst();
        assertThat(login)
            .containsEntry("txtUser", "jkq")
            .containsEntry("txtPassword", Base64.getEncoder().encodeToString("qjjkq@2020".getBytes(StandardCharsets.UTF_8)))
            .containsEntry("btnLogin", "登录")
            .containsEntry("__VIEWSTATE", "LOGIN-VIEWSTATE")
            .containsEntry("__EVENTVALIDATION", "LOGIN-EVENTVALIDATION");
        assertThat(login.get("input1"))
            .as("验证码服务端只比对两侧是否一致，不必识别图片")
            .isEqualTo(login.get("checkCode"))
            .isEqualTo(GisPmcPullAdapter.CAPTCHA_VALUE);
    }

    /**
     * 访问顺序必须是「登录页 → 业务入口页 → 数据页」，少一步会话上下文就不成立。
     */
    @Test
    void visitsLoginPrimeAndDataPagesInOrder() {
        session.dataPage = realtimeFixture();
        session.put(waterRealtimePage());

        adapter.fetch(context("jkq", "qjjkq@2020", "001", 1));

        assertThat(session.requestedUrls)
            .anyMatch(url -> url.endsWith(GisPmcPullAdapter.LOGIN_PATH))
            .anyMatch(url -> url.endsWith(GisPmcPullAdapter.PRIME_PATH_PREFIX + "001"))
            .anyMatch(url -> url.endsWith(GisPmcPullAdapter.DATA_PATH));
        assertThat(session.requestedUrls.get(1)).as("登录成功后先进业务入口页").contains("/Default.aspx?SysCode=001");
    }

    /**
     * 会话跨轮次复用，不会每轮重新登录。
     */
    @Test
    void reusesSessionAcrossFetches() {
        session.dataPage = realtimeFixture();
        session.put(waterRealtimePage());

        adapter.fetch(context("jkq", "qjjkq@2020", "001", 1));
        adapter.fetch(context("jkq", "qjjkq@2020", "001", 1));

        assertThat(session.loginForms).as("第二轮复用会话").hasSize(1);
        assertThat(session.loginPosts).isEqualTo(1);
    }

    /**
     * 会话失效时重登一次并重试成功。
     */
    @Test
    void reloginsOnceWhenSessionExpired() {
        session.put(NOT_LOGGED_IN_PAGE);
        session.put(realtimeFixture());

        List<GisDevicePullReading> readings = adapter.fetch(context("jkq", "qjjkq@2020", "001", 1));

        assertThat(readings).as("重登后应拿到数据").hasSize(STATION_COUNT);
        assertThat(session.loginForms).as("失效后重登一次").hasSize(2);
        assertThat(session.resetCount).as("重登前丢弃旧会话").isEqualTo(1);
    }

    /**
     * 重试次数用尽后抛出会话失效异常。
     */
    @Test
    void failsAfterRetriesExhausted() {
        session.dataPage = NOT_LOGGED_IN_PAGE;

        assertThatThrownBy(() -> adapter.fetch(context("jkq", "qjjkq@2020", "001", 1)))
            .isInstanceOf(GisDevicePullException.class)
            .isNotInstanceOf(GisDevicePullPlatformException.class)
            .hasMessageContaining("会话已失效");
        assertThat(session.loginForms).as("首次登录 + 重试重登").hasSize(2);
    }

    /**
     * 平台错误页属于确定性故障，直接抛出且不重试。
     *
     * <p>实测「废气 + 实时数据」组合会返回错误页，等 30 秒重试结果一样。
     * 把它归为可重试会让每分钟的采集都白等一轮。</p>
     */
    @Test
    void doesNotRetryPlatformErrorPage() {
        session.dataPage = SITE_ERROR_PAGE;

        assertThatThrownBy(() -> adapter.fetch(context("jkq", "qjjkq@2020", "001", 1)))
            .isInstanceOf(GisDevicePullPlatformException.class)
            .hasMessageContaining("重试无效");
        assertThat(session.loginForms).as("平台故障不该触发重登").hasSize(1);
        assertThat(session.resetCount).isZero();
    }

    /**
     * 未登录响应的标记在 {@code <script>} 里，必须直接在原始 HTML 上判断。
     */
    @Test
    void detectsNotLoggedInResponseThatIsOnlyScript() {
        session.dataPage = NOT_LOGGED_IN_PAGE;

        assertThatThrownBy(() -> adapter.fetch(context("jkq", "qjjkq@2020", "001", 0)))
            .isInstanceOf(GisDevicePullException.class)
            .isNotInstanceOf(GisDevicePullPlatformException.class);
    }

    /**
     * 平台地址缺失时给出可排查的提示，而不是抛空指针。
     */
    @Test
    void rejectsMissingEndpointUrl() {
        GisDeviceAccessConfigVo config = accessConfig("jkq", "qjjkq@2020", "001", 1);
        config.setEndpointUrl("  ");

        assertThatThrownBy(() -> adapter.fetch(new GisDevicePullContext(config, List.of())))
            .isInstanceOf(GisDevicePullException.class)
            .hasMessageContaining("未填写平台地址");
    }

    // ------------------------------------------------------------------ 解析

    /**
     * 真实页面解析出全部站点，且身份列不会被当成指标值。
     */
    @Test
    void parsesEveryStationFromRealPage() {
        List<GisDevicePullReading> readings = parseRealtimeFixture();

        assertThat(readings).hasSize(STATION_COUNT);
        assertThat(readings.stream()
            .map(reading -> reading.deviceCodeCandidates().getLast())
            .collect(Collectors.toSet()))
            .as("49 个站点来自 45 个企业，其中 4 个企业各有两个排放口")
            .hasSize(DISTINCT_CORP_COUNT);
        assertThat(readings)
            .as("每个站点都必须能定位到企业编码")
            .allSatisfy(reading -> assertThat(reading.deviceCodeCandidates()).isNotEmpty());
    }

    /**
     * 多排放口站点的设备编号候选是「企业编码_排放口」在前、纯企业编码在后。
     *
     * <p>顺序很重要：库里的 {@code device_code} 用「企业编码_排放口」区分同企业的两个排口，
     * 而单排放口站点是纯企业编码。两个候选都给出后，平台改排放口名也不会直接断链。</p>
     */
    @Test
    void offersQualifiedAndPlainDeviceCodeCandidates() {
        List<GisDevicePullReading> readings = parseRealtimeFixture();

        GisDevicePullReading first = readings.stream()
            .filter(reading -> reading.siteKey().equals("341124001/污水总排口"))
            .findFirst()
            .orElseThrow();
        assertThat(first.deviceCodeCandidates())
            .containsExactly("341124001_污水总排口", "341124001");
    }

    /**
     * 表头原文、采样时间与占位值处理都符合预期。
     */
    @Test
    void mapsColumnsAndTreatsPlaceholderAsNoData() {
        List<GisDevicePullReading> readings = parseRealtimeFixture();

        GisDevicePullReading first = readings.stream()
            .filter(reading -> reading.siteKey().equals("341124001/污水总排口"))
            .findFirst()
            .orElseThrow();
        assertThat(first.sampleTime())
            .as("采样时间取平台上报时刻，不是抓取时刻")
            .isEqualTo(LocalDateTime.of(2026, 9, 15, 14, 35, 0));
        assertThat(first.metricValues())
            .containsEntry("污水流量(l/s)", "335.6")
            .containsEntry("COD(mg/l)", "25.06")
            .containsEntry("氨氮(mg/l)", "0")
            .containsEntry("PH值(无量纲)", "7.58")
            .containsEntry("总磷(mg/l)", "0.26")
            .as("该站点 TOC 为占位值 / ，不应进入指标映射")
            .doesNotContainKey("TOC(mg/l)");
    }

    /**
     * 企业名、排放口、采样时间不是指标值，不能混进指标映射。
     *
     * <p>否则 {@code hasMetricValues()} 恒为真，
     * 「该站点本次没有可识别的指标值」这一分支就永远走不到。</p>
     */
    @Test
    void keepsIdentityColumnsOutOfMetricValues() {
        List<GisDevicePullReading> readings = parseRealtimeFixture();

        assertThat(readings).allSatisfy(reading -> assertThat(reading.metricValues())
            .doesNotContainKey("污染企业")
            .doesNotContainKey("排放口")
            .doesNotContainKey("采样时间"));
    }

    /**
     * 真实页面上每个站点都有可识别指标值与非空采样时间。
     *
     * <p>这是「数据确实在流」的最小证据，也是后面与库内数据交叉验证的基线。</p>
     */
    @Test
    void everyStationCarriesMetricsAndSampleTimeOnRealPage() {
        List<GisDevicePullReading> readings = parseRealtimeFixture();

        assertThat(readings).allSatisfy(reading -> {
            assertThat(reading.hasMetricValues()).as("%s 应有指标值", reading.siteKey()).isTrue();
            assertThat(reading.sampleTime()).as("%s 应有采样时间", reading.siteKey()).isNotNull();
        });
    }

    /**
     * 表头列序变化不影响映射：按列名取而不是按下标取。
     *
     * <p>首列仍是「污染企业」——它是识别数据表的锚点（见
     * {@link #doesNotMistakeWrapperTableForDataTable}），不属于可自由调整的部分。</p>
     */
    @Test
    void mapsColumnsByNameNotByPosition() {
        String html = dataPage("""
            <table><tr><th>污染企业</th><th>采样时间</th><th>COD(mg/l)</th><th>排放口</th><th>污水流量(l/s)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td>
            <td>2026/9/15 10:54:00</td><td>25.06</td><td>污水总排口</td><td>335.6</td></tr></table>
            """);

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement().satisfies(reading -> {
            assertThat(reading.siteKey()).isEqualTo("341124001/污水总排口");
            assertThat(reading.sampleTime()).isEqualTo(LocalDateTime.of(2026, 9, 15, 10, 54, 0));
            assertThat(reading.metricValues())
                .containsEntry("COD(mg/l)", "25.06")
                .containsEntry("污水流量(l/s)", "335.6")
                .doesNotContainKey("排放口");
        });
    }

    /**
     * 外层的容器表不能被误认成数据表。
     *
     * <p>页面把数据表套在一层只有 1 个单元格的容器表里；若取「第一个含污染企业的表」，
     * 命中的是容器表，列会整体错位。</p>
     */
    @Test
    void doesNotMistakeWrapperTableForDataTable() {
        String inner = """
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/9/15 10:54:00</td><td>25.06</td><td>7.58</td></tr></table>
            """;
        String html = "<html><body><table><tr><td>" + inner + "</td></tr></table></body></html>";

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement().satisfies(reading -> {
            assertThat(reading.siteKey()).isEqualTo("341124001/污水总排口");
            assertThat(reading.metricValues()).containsEntry("COD(mg/l)", "25.06");
        });
    }

    /**
     * 单元格内部嵌套的子表行不能被当成本表的列。
     */
    @Test
    void excludesRowsOfTableNestedInsideDataCell() {
        String html = dataPage("""
            <table>
            <tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a>
            <table><tr><td>内一</td><td>内二</td><td>内三</td><td>内四</td><td>内五</td></tr>
            <tr><td>甲</td><td>乙</td><td>丙</td><td>丁</td><td>戊</td></tr></table>
            </td><td>污水总排口</td><td>2026/9/15 10:54:00</td><td>25.06</td><td>7.58</td></tr>
            </table>
            """);

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement().satisfies(reading -> {
            assertThat(reading.siteKey()).isEqualTo("341124001/污水总排口");
            assertThat(reading.metricValues())
                .containsEntry("COD(mg/l)", "25.06")
                .containsEntry("PH值(无量纲)", "7.58");
        });
    }

    /**
     * 页面没有数据表时返回空列表而不是抛异常。
     */
    @Test
    void returnsEmptyWhenNoDataTable() {
        assertThat(adapter.parseReadings("<html><body><div>无数据</div></body></html>")).isEmpty();
        assertThat(adapter.parseReadings(null)).isEmpty();
        assertThat(adapter.parseReadings("")).isEmpty();
    }

    /**
     * 表头列数不足的容器表不会被当成数据表。
     */
    @Test
    void ignoresTableWithTooFewColumns() {
        assertThat(adapter.parseReadings(
            "<html><body><table><tr><td>污染企业</td><td>值</td></tr></table></body></html>")).isEmpty();
    }

    /**
     * 缺少采样时间列时仍产出读数，采集时间交由写入层兜底。
     */
    @Test
    void toleratesMissingSampleTimeColumn() {
        String html = dataPage("""
            <table><tr><th>污染企业</th><th>排放口</th><th>COD(mg/l)</th><th>PH值(无量纲)</th><th>氨氮(mg/l)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>25.06</td><td>7.58</td><td>0.26</td></tr></table>
            """);

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement().satisfies(reading -> {
            assertThat(reading.sampleTime()).isNull();
            assertThat(reading.hasMetricValues()).isTrue();
        });
    }

    /**
     * 缺少企业编码的行无法定位站点，跳过且不污染「未匹配站点」清单。
     */
    @Test
    void skipsRowsWithoutCorpCode() {
        String html = dataPage("""
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td>没有下钻链接的企业</td><td>污水总排口</td><td>2026/9/15 10:54:00</td><td>1.0</td><td>7.0</td></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/9/15 10:54:00</td><td>25.06</td><td>7.58</td></tr></table>
            """);

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement()
            .satisfies(reading -> assertThat(reading.siteKey()).isEqualTo("341124001/污水总排口"));
    }

    /**
     * 多种占位写法都视为无数据。
     */
    @Test
    void treatsAllPlaceholderFormsAsNoData() {
        String html = dataPage("""
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/9/15 10:54:00</td><td>/</td><td>-</td></tr></table>
            """);

        List<GisDevicePullReading> readings = adapter.parseReadings(html);

        assertThat(readings).singleElement()
            .satisfies(reading -> assertThat(reading.hasMetricValues()).isFalse());
    }

    /**
     * 企业编码为空白的行被跳过。
     */
    @Test
    void skipsRowsWithBlankCorpCode() {
        String html = dataPage("""
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('   ','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/9/15 10:54:00</td><td>25.06</td><td>7.58</td></tr></table>
            """);

        assertThat(adapter.parseReadings(html)).isEmpty();
    }

    // ------------------------------------------------------------------ 筛选回传

    /**
     * 当前选中项不是目标组合时触发回传，并带上刷新后的页面状态。
     *
     * <p>每次回传都会刷新 {@code __VIEWSTATE} / {@code __EVENTVALIDATION}，
     * 所以不能一次抓齐两轮状态。</p>
     */
    @Test
    void postBacksToWaterAndRealtimeWhenOtherOptionSelected() {
        session.dataPage = dataPage(radioPage("RadioButton2", "RadioButton4",
            "VIEWSTATE-1", "EVENTVALIDATION-1"));
        session.addPostResponse(dataPage(radioPage("RadioButton1", "RadioButton4",
            "VIEWSTATE-2", "EVENTVALIDATION-2")));
        session.addPostResponse(dataPage(radioPage("RadioButton1", "RadioButton3",
            "VIEWSTATE-3", "EVENTVALIDATION-3")
            + """
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/9/15 10:54:00</td><td>25.06</td><td>7.58</td></tr></table>
            """));

        List<GisDevicePullReading> readings = adapter.fetch(context("jkq", "qjjkq@2020", "001", 0));

        assertThat(readings).singleElement()
            .satisfies(reading -> assertThat(reading.metricValues()).containsEntry("COD(mg/l)", "25.06"));
        assertThat(session.dataPosts).hasSize(2);
        Map<String, String> typePost = session.dataPosts.get(0);
        assertThat(typePost)
            .containsEntry("__EVENTTARGET", GisPmcPullAdapter.TYPE_CONTROL)
            .containsEntry(GisPmcPullAdapter.TYPE_FIELD, GisPmcPullAdapter.TYPE_CONTROL)
            .containsEntry("__VIEWSTATE", "VIEWSTATE-1");
        Map<String, String> periodPost = session.dataPosts.get(1);
        assertThat(periodPost)
            .containsEntry("__EVENTTARGET", GisPmcPullAdapter.PERIOD_CONTROL)
            .containsEntry(GisPmcPullAdapter.PERIOD_FIELD, GisPmcPullAdapter.PERIOD_CONTROL)
            .as("回传必须带上一轮刷新后的状态")
            .containsEntry("__VIEWSTATE", "VIEWSTATE-2");
    }

    /**
     * 目标组合已选中时不做多余回传。
     */
    @Test
    void skipsPostBackWhenTargetCombinationAlreadySelected() {
        session.dataPage = dataPage(radioPage("RadioButton1", "RadioButton3",
            "VIEWSTATE-1", "EVENTVALIDATION-1"));

        adapter.fetch(context("jkq", "qjjkq@2020", "001", 0));

        assertThat(session.dataPosts).isEmpty();
    }

    /**
     * 本页表单没有 {@code __VIEWSTATEGENERATOR}，回传时不得凭空补一个。
     */
    @Test
    void doesNotInventViewStateGeneratorField() {
        Map<String, String> state = adapter.formState(radioPage("RadioButton2", "RadioButton4",
            "VIEWSTATE-1", "EVENTVALIDATION-1"));

        assertThat(state)
            .as("平台本页确实没有该字段，硬编码空值反而会让服务端校验失败")
            .doesNotContainKey("__VIEWSTATEGENERATOR")
            .containsEntry("__EVENTTARGET", "")
            .containsEntry("__EVENTARGUMENT", "")
            .containsEntry("__VIEWSTATE", "VIEWSTATE-1")
            .containsEntry(GisPmcPullAdapter.TYPE_FIELD, "RadioButton2")
            .containsEntry(GisPmcPullAdapter.PERIOD_FIELD, "RadioButton4");
    }

    // ------------------------------------------------------------ 视图降级与异常识别

    /**
     * 「实时数据」视图回传被平台 302 到 FileNotFound 时，必须降级到下一个表类型。
     *
     * <p>这是 2026-10-19 实网故障的回归用例：平台「污水 + 实时数据」组合整组报错，
     * 回传返回 302 到 {@code /FileNotFound.html?aspxerrorpath=...}。
     * 修复前适配器不看状态码，把那段 181 字节的 {@code Object moved} 当正常页面解析，
     * 结果是「未找到数据表 → 0 个站点 → 49 个任务全部报未包含该站点」，
     * 真实原因（平台视图挂了）被完全掩盖。</p>
     */
    @Test
    void fallsBackToMinuteViewWhenRealtimeViewRedirectsToErrorPage() {
        // 两次尝试各自重新 GET 数据页（回传已把 __VIEWSTATE 换掉）
        session.put(radioPage("RadioButton1", "RadioButton5", "VIEWSTATE-1", "EVENTVALIDATION-1"));
        session.put(radioPage("RadioButton1", "RadioButton5", "VIEWSTATE-2", "EVENTVALIDATION-2"));
        // 实时数据：平台 302 异常跳转
        session.addPostResponse(302,
            "/FileNotFound.html?aspxerrorpath=/PMC/Report/pmc/PMCDefault.aspx",
            """
                <html><head><title>Object moved</title></head><body>
                <h2>Object moved to <a href="/FileNotFound.html?aspxerrorpath=/PMC/Report/pmc/PMCDefault.aspx">here</a>.</h2>
                </body></html>
                """);
        // 分钟数据：正常返回数据表
        session.addPostResponse(dataPage(radioPage("RadioButton1", "RadioButton4",
            "VIEWSTATE-3", "EVENTVALIDATION-3")
            + """
            <table><tr><th>污染企业</th><th>排放口</th><th>采样时间</th><th>COD(mg/l)</th><th>PH值(无量纲)</th></tr>
            <tr><td><a href="javascript:OpenDetail('341124001','某厂')">某厂</a></td><td>污水总排口</td>
            <td>2026/10/19 10:50:00</td><td>23.59</td><td>7.05</td></tr></table>
            """));

        List<GisDevicePullReading> readings = adapter.fetch(context("jkq", "qjjkq@2020", "001", 0));

        assertThat(readings).as("实时视图不可用时应降级取到数据").singleElement().satisfies(reading -> {
            assertThat(reading.siteKey()).isEqualTo("341124001/污水总排口");
            assertThat(reading.metricValues()).containsEntry("COD(mg/l)", "23.59");
        });
        assertThat(session.dataPosts)
            .as("先试实时数据，失败后试分钟数据")
            .hasSize(2)
            .satisfies(posts -> {
                assertThat(posts.get(0)).containsEntry(GisPmcPullAdapter.PERIOD_FIELD, "RadioButton3");
                assertThat(posts.get(1)).containsEntry(GisPmcPullAdapter.PERIOD_FIELD, "RadioButton4");
            });
    }

    /**
     * 全部表类型视图都不可用时，抛出平台故障异常且不做无效重试。
     */
    @Test
    void reportsPlatformFailureWhenEveryViewIsUnavailable() {
        for (int i = 0; i < GisPmcPullAdapter.PERIOD_CONTROL_CANDIDATES.size(); i++) {
            session.put(radioPage("RadioButton1", "RadioButton5",
                "VIEWSTATE-" + i, "EVENTVALIDATION-" + i));
        }
        for (String ignored : GisPmcPullAdapter.PERIOD_CONTROL_CANDIDATES) {
            session.addPostResponse(302,
                "/FileNotFound.html?aspxerrorpath=/PMC/Report/pmc/PMCDefault.aspx",
                "<html><body>Object moved to FileNotFound.html</body></html>");
        }

        assertThatThrownBy(() -> adapter.fetch(context("jkq", "qjjkq@2020", "001", 1)))
            .isInstanceOf(GisDevicePullPlatformException.class)
            .hasMessageContaining("重试无效");
        assertThat(session.loginForms).as("平台故障不该触发重登").hasSize(1);
        assertThat(session.resetCount).isZero();
    }

    /**
     * 302 异常跳转页即使被网关改写成 200，也要按正文标记识别为平台故障。
     */
    @Test
    void detectsErrorRedirectPageEvenWhenStatusIsOk() {
        for (int i = 0; i < GisPmcPullAdapter.PERIOD_CONTROL_CANDIDATES.size(); i++) {
            session.put(radioPage("RadioButton1", "RadioButton5",
                "VIEWSTATE-" + i, "EVENTVALIDATION-" + i));
        }
        for (String ignored : GisPmcPullAdapter.PERIOD_CONTROL_CANDIDATES) {
            session.addPostResponse(200, "",
                """
                    <html><head><title>Object moved</title></head><body>
                    <h2>Object moved to <a href="/FileNotFound.html?aspxerrorpath=/PMC/Report/pmc/PMCDefault.aspx">here</a>.</h2>
                    </body></html>
                    """);
        }

        assertThatThrownBy(() -> adapter.fetch(context("jkq", "qjjkq@2020", "001", 1)))
            .isInstanceOf(GisDevicePullPlatformException.class)
            .hasMessageContaining("重试无效");
    }

    // ------------------------------------------------------------------ 装配

    /**
     * 解析真实平台 fixture。
     *
     * @return 站点读数
     */
    private List<GisDevicePullReading> parseRealtimeFixture() {
        return adapter.parseReadings(realtimeFixture());
    }

    /**
     * 读取真实平台页面 fixture。
     *
     * @return 页面内容
     */
    private String realtimeFixture() {
        Path fixture = repositoryRoot().resolve(WATER_REALTIME_FIXTURE);
        assertThat(Files.isRegularFile(fixture)).as("平台页面 fixture 必须存在：%s", WATER_REALTIME_FIXTURE).isTrue();
        try {
            return Files.readString(fixture, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new IllegalStateException("读取平台页面 fixture 失败", e);
        }
    }

    /**
     * 定位仓库根目录。
     *
     * @return 仓库根目录
     */
    private static Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录");
    }

    /**
     * 构造接入配置。
     *
     * @param username     账号
     * @param password     口令
     * @param sysCode      业务系统编号
     * @param retryCount   重试次数
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo accessConfig(String username, String password, String sysCode, int retryCount) {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(605L);
        config.setConfigCode("JKQ_PMC_WATER_REALTIME");
        config.setProtocolType("PMC");
        config.setEndpointUrl("http://112.26.9.236:32000/");
        config.setAuthType("PASSWORD");
        config.setAuthConfig("{\"username\":\"" + username + "\",\"password\":\"" + password
            + "\",\"sysCode\":\"" + sysCode + "\"}");
        config.setTimeoutSeconds(60);
        config.setRetryCount(retryCount);
        return config;
    }

    /**
     * 构造拉取上下文。
     *
     * @param username   账号
     * @param password   口令
     * @param sysCode    业务系统编号
     * @param retryCount 重试次数
     * @return 拉取上下文
     */
    private GisDevicePullContext context(String username, String password, String sysCode, int retryCount) {
        return new GisDevicePullContext(accessConfig(username, password, sysCode, retryCount), List.of());
    }

    /**
     * 从真实 fixture 里摘出数据页所需的表单骨架与数据表。
     *
     * @return 页面内容
     */
    private String waterRealtimePage() {
        return realtimeFixture();
    }

    /**
     * 把片段包装成含表单骨架的数据页。
     *
     * @param fragment 页面片段
     * @return 页面内容
     */
    private String dataPage(String fragment) {
        return "<html><body><form name=\"form1\" method=\"post\" action=\"./PMCDefault.aspx\">"
            + fragment + "</form></body></html>";
    }

    /**
     * 构造只含两个单选组与隐藏字段的页面。
     *
     * @param typeControl   类型选中项
     * @param periodControl 表类型选中项
     * @param viewState     {@code __VIEWSTATE} 值
     * @param eventValidation {@code __EVENTVALIDATION} 值
     * @return 页面内容
     */
    private String radioPage(String typeControl, String periodControl, String viewState, String eventValidation) {
        return dataPage(
            "<input id=\"__EVENTTARGET\" name=\"__EVENTTARGET\" type=\"hidden\" value=\"\" />"
                + "<input id=\"__EVENTARGUMENT\" name=\"__EVENTARGUMENT\" type=\"hidden\" value=\"\" />"
                + "<input id=\"__VIEWSTATE\" name=\"__VIEWSTATE\" type=\"hidden\" value=\"" + viewState + "\" />"
                + "<input id=\"__EVENTVALIDATION\" name=\"__EVENTVALIDATION\" type=\"hidden\" value=\""
                + eventValidation + "\" />"
                + radio("RadioButton1", "类型", "RadioButton1".equals(typeControl))
                + radio("RadioButton2", "类型", "RadioButton2".equals(typeControl))
                + radio("RadioButton3", "表类型", "RadioButton3".equals(periodControl))
                + radio("RadioButton4", "表类型", "RadioButton4".equals(periodControl))
                + "<input id=\"TextBox1\" name=\"TextBox1\" type=\"text\" value=\"\" />"
        );
    }

    /**
     * 构造单选按钮。
     *
     * @param id      控件ID
     * @param group   组名
     * @param checked 是否选中
     * @return 原始标签
     */
    private String radio(String id, String group, boolean checked) {
        return "<input " + (checked ? "checked=\"checked\" " : "") + "id=\"" + id + "\" name=\"" + group
            + "\" type=\"radio\" value=\"" + id + "\" />";
    }

    /**
     * 离线 HTTP 会话替身。
     *
     * <p>只实现适配器真正用到的三分支：登录页、业务入口页、数据页。
     * 数据页的 GET/POST 分别用队列喂数据，以便构造「会话失效 → 重登 → 成功」
     * 与「回传后页面变化」这类有状态场景。</p>
     */
    private static final class StubSession implements GisPmcHttpSession {

        private final List<String> requestedUrls = new ArrayList<>();

        private final List<Map<String, String>> loginForms = new ArrayList<>();

        private final List<Map<String, String>> dataPosts = new ArrayList<>();

        private final Deque<GisPmcHttpResponse> dataGetResponses = new ArrayDeque<>();

        private final Deque<GisPmcHttpResponse> dataPostResponses = new ArrayDeque<>();

        private String dataPage = "";

        private int loginPosts;

        private int resetCount;

        /**
         * 加入一个数据页 GET 响应，按顺序消费。
         *
         * @param html 页面内容
         */
        private void put(String html) {
            dataGetResponses.add(new GisPmcHttpResponse(200, "", html, SERVER_TIME));
        }

        /**
         * 加入一个数据页 POST 响应，按顺序消费。
         *
         * @param html 页面内容
         */
        private void addPostResponse(String html) {
            dataPostResponses.add(new GisPmcHttpResponse(200, "", html, SERVER_TIME));
        }

        /**
         * 加入一个指定状态码的数据页 POST 响应，用于构造平台异常跳转。
         *
         * @param statusCode 状态码
         * @param location   重定向目标
         * @param html       响应正文
         */
        private void addPostResponse(int statusCode, String location, String html) {
            dataPostResponses.add(new GisPmcHttpResponse(statusCode, location, html, SERVER_TIME));
        }

        @Override
        public GisPmcHttpResponse get(String url, int timeoutSeconds) {
            requestedUrls.add(url);
            if (url.endsWith(GisPmcPullAdapter.LOGIN_PATH)) {
                return new GisPmcHttpResponse(200, "", LOGIN_PAGE, SERVER_TIME);
            }
            if (url.contains(GisPmcPullAdapter.PRIME_PATH_PREFIX)) {
                return new GisPmcHttpResponse(200, "", PRIME_PAGE, SERVER_TIME);
            }
            GisPmcHttpResponse queued = dataGetResponses.poll();
            return queued == null ? new GisPmcHttpResponse(200, "", dataPage, SERVER_TIME) : queued;
        }

        @Override
        public GisPmcHttpResponse postForm(String url, Map<String, String> form, int timeoutSeconds) {
            if (url.endsWith(GisPmcPullAdapter.LOGIN_PATH)) {
                loginPosts++;
                loginForms.add(new LinkedHashMap<>(form));
                return new GisPmcHttpResponse(302, "/PMC/Default.aspx", "", SERVER_TIME);
            }
            dataPosts.add(new LinkedHashMap<>(form));
            GisPmcHttpResponse queued = dataPostResponses.poll();
            return queued == null ? new GisPmcHttpResponse(200, "", dataPage, SERVER_TIME) : queued;
        }

        @Override
        public void reset() {
            resetCount++;
        }
    }
}
