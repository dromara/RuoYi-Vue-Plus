package org.dromara.gis.pull.pmc;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.pull.GisDevicePullContext;
import org.dromara.gis.pull.GisDevicePullException;
import org.dromara.gis.pull.GisDevicePullPlatformException;
import org.dromara.gis.pull.GisDevicePullReading;
import org.dromara.gis.pull.IGisDevicePullAdapter;
import org.dromara.gis.pull.pmc.GisPmcHtmlSupport.Range;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 污染源在线监测平台拉取适配器。
 *
 * <p>对接「监控数据实时监测」视图（{@code /PMC/Report/pmc/PMCDefault.aspx}）。
 * 页面是 IIS + ASP.NET WebForms，登录页的验证码由**前端 JS 生成**：
 * 页面加载时随机生成 4 位字母写入只读框 {@code checkCode}，用户照抄到 {@code input1}，
 * 服务端只校验两者是否一致。因此无需浏览器，纯 HTTP 会话即可完成登录。</p>
 *
 * <p>登录链路：</p>
 * <ol>
 *   <li>GET 登录页，取 {@code __VIEWSTATE} 与 {@code __EVENTVALIDATION}；</li>
 *   <li>POST 凭据（口令先 Base64，验证码两侧填同值），服务端回 302 与 {@code .ASPXAUTH}；</li>
 *   <li>GET {@code /Default.aspx?SysCode=001} 建立业务系统会话上下文；</li>
 *   <li>GET 数据页，再按需回传单选组切到「污水 + 实时数据」。</li>
 * </ol>
 *
 * <p>会话由适配器持有并复用；失效时按接入配置的 {@code retry_count} 重新登录一次。
 * 平台自身返回的错误页（如「废气 + 实时数据」组合）属于确定性故障，直接抛出、不做无效重试。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Service
public class GisPmcPullAdapter implements IGisDevicePullAdapter {

    /**
     * 协议编码，对应 {@code GisDeviceProtocolTypeEnum#PMC}。
     */
    public static final String PROTOCOL_CODE = "PMC";

    static final String LOGIN_PATH = "/Login.aspx";

    static final String DATA_PATH = "/PMC/Report/pmc/PMCDefault.aspx";

    /**
     * 登录后先访问该页以写入 SysCode 会话上下文。
     */
    static final String PRIME_PATH_PREFIX = "/Default.aspx?SysCode=";

    static final String TYPE_FIELD = "类型";

    static final String TYPE_CONTROL = "RadioButton1";

    static final String PERIOD_FIELD = "表类型";

    /**
     * 首选表类型控件 ID：污水 + 实时数据。
     *
     * @see #PERIOD_CONTROL_CANDIDATES
     */
    static final String PERIOD_CONTROL = "RadioButton3";

    /**
     * 表类型候选，按数据新鲜度从高到低排列。
     *
     * <p>首选仍是「实时数据」，但平台侧该视图会整组报错（回传直接 302 到
     * {@code /FileNotFound.html}），此时必须降级而不是让整轮采集空转：
     * 「分钟数据」的采样粒度与实时视图相同（同一个采样时刻的瞬时值），
     * 「小时数据」则是均值聚合，仅作为最后的兜底。三者表头与站点集合一致，
     * 解析与指标映射逻辑无需区分。</p>
     */
    static final List<String> PERIOD_CONTROL_CANDIDATES = List.of("RadioButton3", "RadioButton4", "RadioButton5");

    static final String CORP_NAME_COLUMN = "污染企业";

    static final String OUTLET_COLUMN = "排放口";

    /**
     * 采样时间列名候选，按优先级。
     */
    static final List<String> SAMPLE_TIME_COLUMNS = List.of("采样时间", "时间", "数据时间");

    /**
     * 未登录标记：服务端返回「未登录或超时」提示并跳转。
     */
    static final List<String> NOT_LOGGED_IN_MARKERS = List.of("您未登录或登录已超时");

    /**
     * 平台错误页标记：该筛选组合不受支持或后端异常。
     */
    static final List<String> SITE_ERROR_MARKERS = List.of("不能正常显示", "请联系系统管理员");

    /**
     * IIS 异常跳转页标记。
     *
     * <p>页面后端抛异常时，ASP.NET/IIS 会 302 到 {@code /FileNotFound.html?aspxerrorpath=...}，
     * 响应体是一段十几行的 {@code Object moved} 提示。这类响应**状态码不是 200**，
     * 早期的实现只看响应体、不看状态码，于是把它当正常页面解析，
     * 表现为「未找到数据表 → 0 个站点」，真实原因被完全掩盖。</p>
     */
    static final List<String> PLATFORM_ERROR_REDIRECT_MARKERS = List.of("aspxerrorpath", "FileNotFound");

    static final String VIEW_STATE_FIELD = "__VIEWSTATE";

    static final String EVENT_VALIDATION_FIELD = "__EVENTVALIDATION";

    static final String EVENT_TARGET_FIELD = "__EVENTTARGET";

    static final String EVENT_ARGUMENT_FIELD = "__EVENTARGUMENT";

    static final String CORP_FILTER_FIELD = "TextBox1";

    static final String LOGIN_SUBMIT_FIELD = "btnLogin";

    static final String LOGIN_SUBMIT_VALUE = "登录";

    static final String USERNAME_FIELD = "txtUser";

    static final String PASSWORD_FIELD = "txtPassword";

    static final String CAPTCHA_INPUT_FIELD = "input1";

    static final String CAPTCHA_STATE_FIELD = "checkCode";

    /**
     * 验证码取值：服务端只比对两侧是否一致，内容不限，故取固定值。
     */
    static final String CAPTCHA_VALUE = "ABCD";

    /**
     * 数据表至少需要这么多列，用于把内层数据表与外层容器表区分开。
     */
    static final int MIN_DATA_COLUMNS = 5;

    static final int DEFAULT_TIMEOUT_SECONDS = 60;

    static final int DEFAULT_RETRY_COUNT = 1;

    private final GisPmcHttpSession session;

    /**
     * 当前会话是否已登录。
     */
    private volatile boolean loggedIn;

    /**
     * 创建适配器。
     *
     * @param session 平台 HTTP 会话
     */
    public GisPmcPullAdapter(GisPmcHttpSession session) {
        this.session = session;
    }

    /**
     * 协议编码。
     *
     * @return 协议编码
     */
    @Override
    public String code() {
        return PROTOCOL_CODE;
    }

    /**
     * 适配器名称。
     *
     * @return 名称
     */
    @Override
    public String name() {
        return "污染源在线监测平台";
    }

    /**
     * 适配器说明。
     *
     * @return 说明
     */
    @Override
    public String remark() {
        return "按分钟拉取平台「监控数据实时监测」视图；取污水数据，表类型按实时→分钟→小时降级。";
    }

    /**
     * 执行一次抓取。
     *
     * @param context 拉取上下文
     * @return 各站点读数
     */
    @Override
    public List<GisDevicePullReading> fetch(GisDevicePullContext context) {
        GisDeviceAccessConfigVo accessConfig = context.accessConfig();
        GisPmcCredentials credentials = GisPmcCredentials.parse(accessConfig);
        String baseUrl = resolveBaseUrl(accessConfig);
        int timeout = context.timeoutSeconds(DEFAULT_TIMEOUT_SECONDS);
        int retryCount = context.retryCount(DEFAULT_RETRY_COUNT);

        GisDevicePullException lastError = null;
        for (int attempt = 0; attempt <= retryCount; attempt++) {
            try {
                ensureLoggedIn(baseUrl, credentials, timeout);
                PmcPage page = loadRealtimePage(baseUrl, timeout);
                List<GisDevicePullReading> readings = parseReadings(page.html());
                logFreshness(readings, page.serverTime());
                return readings;
            } catch (GisDevicePullPlatformException e) {
                // 平台确定性故障，重试只会白等一轮
                throw e;
            } catch (GisDevicePullException e) {
                lastError = e;
                log.warn("第 {} 次拉取失败，将重建会话后重试：{}", attempt + 1, e.getMessage());
                loggedIn = false;
                session.reset();
            }
        }
        throw lastError == null ? new GisDevicePullException("平台拉取失败") : lastError;
    }

    /**
     * 解析平台根地址。
     *
     * @param accessConfig 接入配置
     * @return 根地址，末尾无斜杠
     */
    private String resolveBaseUrl(GisDeviceAccessConfigVo accessConfig) {
        String url = accessConfig == null ? null : accessConfig.getEndpointUrl();
        if (StringUtils.isBlank(url)) {
            throw new GisDevicePullException("接入配置未填写平台地址");
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    /**
     * 确保会话已登录。
     *
     * @param baseUrl     平台根地址
     * @param credentials 登录凭据
     * @param timeout     超时秒数
     */
    private void ensureLoggedIn(String baseUrl, GisPmcCredentials credentials, int timeout) {
        if (loggedIn) {
            return;
        }
        login(baseUrl, credentials, timeout);
        primeSession(baseUrl, credentials, timeout);
        loggedIn = true;
    }

    /**
     * 登录平台。
     *
     * @param baseUrl     平台根地址
     * @param credentials 登录凭据
     * @param timeout     超时秒数
     */
    private void login(String baseUrl, GisPmcCredentials credentials, int timeout) {
        String url = baseUrl + LOGIN_PATH;
        GisPmcHttpResponse page = session.get(url, timeout);
        if (page.statusCode() >= 400) {
            throw new GisDevicePullException("平台登录页不可访问，HTTP " + page.statusCode());
        }
        Map<String, String> form = new LinkedHashMap<>();
        form.put(VIEW_STATE_FIELD, hiddenValue(page.body(), VIEW_STATE_FIELD));
        form.put(EVENT_VALIDATION_FIELD, hiddenValue(page.body(), EVENT_VALIDATION_FIELD));
        form.put(USERNAME_FIELD, credentials.username());
        form.put(PASSWORD_FIELD, Base64.getEncoder()
            .encodeToString(credentials.password().getBytes(StandardCharsets.UTF_8)));
        form.put(CAPTCHA_INPUT_FIELD, CAPTCHA_VALUE);
        form.put(CAPTCHA_STATE_FIELD, CAPTCHA_VALUE);
        form.put(LOGIN_SUBMIT_FIELD, LOGIN_SUBMIT_VALUE);

        GisPmcHttpResponse response = session.postForm(url, form, timeout);
        if (response.statusCode() < 300 || response.statusCode() >= 400) {
            throw new GisDevicePullException("平台登录失败，HTTP " + response.statusCode()
                + "；请确认接入配置中的账号口令是否有效");
        }
        if (StringUtils.isBlank(response.location())) {
            log.warn("平台登录返回 {} 但未给出重定向目标", response.statusCode());
        }
        log.debug("平台登录返回 {}，重定向到 {}", response.statusCode(), response.location());
    }

    /**
     * 建立业务系统会话上下文。
     *
     * @param baseUrl     平台根地址
     * @param credentials 登录凭据
     * @param timeout     超时秒数
     */
    private void primeSession(String baseUrl, GisPmcCredentials credentials, int timeout) {
        String url = baseUrl + PRIME_PATH_PREFIX + credentials.sysCode();
        GisPmcHttpResponse response = session.get(url, timeout);
        if (isNotLoggedIn(response.body())) {
            throw new GisDevicePullException("平台登录未生效，业务系统会话上下文建立失败");
        }
    }

    /**
     * 加载「污水 + 实时数据」视图，失败时按候选顺序降级。
     *
     * <p>降级是必要的：平台侧「实时数据」组合会整组报错，但「分钟数据」等视图正常，
     * 两者表头与站点集合一致。若只认「实时数据」一个组合，
     * 平台上一处视图片不可用就会让全部站点的采集同时停摆。</p>
     *
     * @param baseUrl 平台根地址
     * @param timeout 超时秒数
     * @return 页面内容与平台时间
     */
    private PmcPage loadRealtimePage(String baseUrl, int timeout) {
        String url = baseUrl + DATA_PATH;
        GisDevicePullException lastError = null;
        for (String periodControl : PERIOD_CONTROL_CANDIDATES) {
            try {
                return loadPeriodPage(url, periodControl, timeout);
            } catch (GisDevicePullPlatformException e) {
                lastError = e;
                log.warn("平台视图不可用，尝试下一个表类型：{}（{}）", periodControl, e.getMessage());
            }
        }
        throw lastError == null
            ? new GisDevicePullPlatformException("平台全部表类型视图均不可用，重试无效")
            : lastError;
    }

    /**
     * 加载指定表类型的污水视图。
     *
     * <p>每次重新 GET 数据页，因为上一轮回传已经把 {@code __VIEWSTATE} 换掉了。</p>
     *
     * @param url           数据页地址
     * @param periodControl 表类型控件 ID
     * @param timeout       超时秒数
     * @return 页面内容与平台时间
     */
    private PmcPage loadPeriodPage(String url, String periodControl, int timeout) {
        GisPmcHttpResponse response = session.get(url, timeout);
        assertPageUsable(response);
        // 依次触发两个单选组回传：类型 -> 污水，表类型 -> 目标粒度。
        // 每次回传都会刷新 __VIEWSTATE / __EVENTVALIDATION，因此每次都要重新取页面状态。
        GisPmcHttpResponse afterType = postBackIfNeeded(url, response, TYPE_FIELD, TYPE_CONTROL, timeout);
        GisPmcHttpResponse afterPeriod = postBackIfNeeded(url, afterType, PERIOD_FIELD, periodControl, timeout);
        return new PmcPage(afterPeriod.body(), afterPeriod.serverTime());
    }

    /**
     * 单选组当前值不是目标值时触发一次回传。
     *
     * @param url     数据页地址
     * @param current 当前响应
     * @param field   单选组字段名
     * @param control 目标控件 ID
     * @param timeout 超时秒数
     * @return 回传后的响应；无需回传时原样返回
     */
    private GisPmcHttpResponse postBackIfNeeded(String url, GisPmcHttpResponse current, String field, String control,
                                                int timeout) {
        Map<String, String> state = formState(current.body());
        if (control.equals(state.get(field))) {
            return current;
        }
        state.put(field, control);
        state.put(EVENT_TARGET_FIELD, control);
        GisPmcHttpResponse response = session.postForm(url, state, timeout);
        assertPageUsable(response);
        return response;
    }

    /**
     * 校验响应可用于解析。
     *
     * <p>先看状态码再看内容：平台异常时回传得到的是 302 跳转页，
     * 响应体只有一段 {@code Object moved}，若跳过状态码直接解析，
     * 「平台故障」会被误报成「本期无数据」。</p>
     *
     * @param response 响应
     */
    private void assertPageUsable(GisPmcHttpResponse response) {
        int statusCode = response.statusCode();
        if (statusCode >= 300 && statusCode < 400) {
            throw new GisDevicePullPlatformException(
                "平台视图回传被异常跳转（HTTP " + statusCode + " → " + response.location()
                    + "），该筛选组合后端报错，重试无效");
        }
        if (statusCode >= 400) {
            throw new GisDevicePullException("平台数据页不可访问，HTTP " + statusCode);
        }
        assertPageUsable(response.body());
    }

    /**
     * 校验页面内容可用于解析。
     *
     * @param html 页面内容
     */
    private void assertPageUsable(String html) {
        if (isNotLoggedIn(html)) {
            throw new GisDevicePullException("平台会话已失效，需重新登录");
        }
        if (isSiteError(html)) {
            throw new GisDevicePullPlatformException(
                "平台返回错误页：该筛选组合不受支持或后端异常，重试无效");
        }
    }

    /**
     * 判断是否为未登录响应。
     *
     * <p>未登录响应整页只有一个 {@code <script>}，标记文本就在脚本里。
     * 因此这里直接在**原始 HTML** 上做包含判断——先取纯文本再判断会漏掉整页脚本的情况。</p>
     *
     * @param html 页面内容
     * @return true 表示未登录
     */
    private boolean isNotLoggedIn(String html) {
        return containsAny(html, NOT_LOGGED_IN_MARKERS);
    }

    /**
     * 判断是否为平台错误页。
     *
     * @param html 页面内容
     * @return true 表示平台错误页
     */
    private boolean isSiteError(String html) {
        return containsAny(html, SITE_ERROR_MARKERS) || isPlatformErrorRedirect(html);
    }

    /**
     * 判断是否为 IIS 异常跳转页。
     *
     * <p>正常页面不会出现 {@code aspxerrorpath}，因此正文命中即判定平台侧报错。
     * 这条判断是状态码判断的补充：某些反向代理会把 302 改写成 200 返回。</p>
     *
     * @param html 页面内容
     * @return true 表示异常跳转页
     */
    private boolean isPlatformErrorRedirect(String html) {
        return containsAny(html, PLATFORM_ERROR_REDIRECT_MARKERS);
    }

    /**
     * 判断文本是否包含任一标记。
     *
     * @param html    文本
     * @param markers 标记
     * @return true 表示包含
     */
    private boolean containsAny(String html, List<String> markers) {
        if (StringUtils.isBlank(html)) {
            return false;
        }
        for (String marker : markers) {
            if (html.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 收集一次回传所需的表单字段。
     *
     * <p>只收集页面上真实存在的字段：本页没有 {@code __VIEWSTATEGENERATOR}，
     * 硬编码一个空值反而会让服务端校验失败。</p>
     *
     * @param html 页面内容
     * @return 表单字段
     */
    Map<String, String> formState(String html) {
        List<String> inputs = GisPmcHtmlSupport.startTags(html, "input");
        Map<String, String> state = new LinkedHashMap<>();
        state.put(EVENT_TARGET_FIELD, "");
        state.put(EVENT_ARGUMENT_FIELD, "");
        for (String tag : inputs) {
            String name = GisPmcHtmlSupport.attribute(tag, "name").orElse(null);
            if (StringUtils.isBlank(name)) {
                continue;
            }
            if (name.startsWith("__")) {
                state.put(name, GisPmcHtmlSupport.attribute(tag, "value").orElse(""));
            }
        }
        for (String group : List.of(TYPE_FIELD, PERIOD_FIELD)) {
            String checked = checkedRadioValue(inputs, group);
            if (checked != null) {
                state.put(group, checked);
            }
        }
        String corpFilterTag = firstInputByName(inputs, CORP_FILTER_FIELD);
        if (corpFilterTag != null) {
            state.put(CORP_FILTER_FIELD, GisPmcHtmlSupport.attribute(corpFilterTag, "value").orElse(""));
        }
        return state;
    }

    /**
     * 取指定隐藏字段的值。
     *
     * @param html 页面内容
     * @param name 字段名
     * @return 字段值，缺失时返回空串
     */
    private String hiddenValue(String html, String name) {
        for (String tag : GisPmcHtmlSupport.startTags(html, "input")) {
            if (name.equals(GisPmcHtmlSupport.attribute(tag, "name").orElse(null))) {
                return GisPmcHtmlSupport.attribute(tag, "value").orElse("");
            }
        }
        return "";
    }

    /**
     * 取指定名称的 input 原始开始标签。
     *
     * @param inputs input 开始标签列表
     * @param name   字段名
     * @return 原始开始标签，缺失时返回 null
     */
    private String firstInputByName(List<String> inputs, String name) {
        for (String tag : inputs) {
            if (name.equals(GisPmcHtmlSupport.attribute(tag, "name").orElse(null))) {
                return tag;
            }
        }
        return null;
    }

    /**
     * 取单选组当前选中的值。
     *
     * @param inputs input 开始标签列表
     * @param group  单选组字段名
     * @return 选中值，未选中任何项时返回 null
     */
    private String checkedRadioValue(List<String> inputs, String group) {
        for (String tag : inputs) {
            if (!"radio".equalsIgnoreCase(GisPmcHtmlSupport.attribute(tag, "type").orElse(""))) {
                continue;
            }
            if (!group.equals(GisPmcHtmlSupport.attribute(tag, "name").orElse(null))) {
                continue;
            }
            if (GisPmcHtmlSupport.hasAttribute(tag, "checked")) {
                return GisPmcHtmlSupport.attribute(tag, "value").orElse("");
            }
        }
        return null;
    }

    /**
     * 解析数据表为站点读数。
     *
     * @param html 数据页内容
     * @return 站点读数；页面正常但无数据时返回空列表
     */
    List<GisDevicePullReading> parseReadings(String html) {
        PmcDataTable dataTable = findDataTable(html);
        if (dataTable == null) {
            log.warn("平台页面未找到数据表，可能是页面结构变更或该组合无数据");
            return List.of();
        }
        List<String> header = cellTexts(GisPmcHtmlSupport.directCells(dataTable.headerRow().innerHtml()));
        if (header.isEmpty()) {
            log.warn("平台数据表缺少表头");
            return List.of();
        }
        int corpNameIndex = header.indexOf(CORP_NAME_COLUMN);
        int outletIndex = header.indexOf(OUTLET_COLUMN);
        int sampleTimeIndex = indexOfAny(header, SAMPLE_TIME_COLUMNS);
        if (sampleTimeIndex < 0) {
            log.warn("平台数据表缺少采样时间列，采集时间将由写入层兜底为当前时间；表头：{}", header);
        }

        List<GisDevicePullReading> readings = new ArrayList<>();
        for (Range row : dataRows(html, dataTable)) {
            List<String> cells = cellTexts(GisPmcHtmlSupport.directCells(row.innerHtml()));
            if (cells.size() < 2) {
                continue;
            }
            String corpCode = GisPmcHtmlSupport.openDetailCode(row.innerHtml());
            String corpName = valueAt(cells, corpNameIndex);
            String outlet = valueAt(cells, outletIndex);
            if (StringUtils.isBlank(corpCode)) {
                // 无下钻链接的行无法定位站点，跳过并记日志，避免污染「未匹配站点」清单
                log.warn("跳过缺少企业编码的平台数据行：{}", corpName);
                continue;
            }
            Map<String, String> metricValues = new LinkedHashMap<>();
            for (int i = 0; i < header.size(); i++) {
                String column = header.get(i);
                if (isIdentityColumn(header, i, corpNameIndex, outletIndex, sampleTimeIndex)) {
                    // 企业名、排放口、采样时间是站点身份与时间，不是指标值。
                    // 混进指标映射会让 hasMetricValues() 恒为真，
                    // 「该站点本次没有可识别指标值」这一分支就再也走不到。
                    continue;
                }
                String value = valueAt(cells, i);
                if (StringUtils.isBlank(column) || isNoData(value)) {
                    continue;
                }
                metricValues.put(column, value);
            }
            LocalDateTime sampleTime = GisPmcSampleTimeSupport.parse(valueAt(cells, sampleTimeIndex));
            GisDevicePullReading reading = new GisDevicePullReading(
                buildDeviceCodeCandidates(corpCode, outlet),
                buildSiteKey(corpCode, outlet),
                sampleTime,
                metricValues
            );
            if (!reading.hasMetricValues()) {
                log.debug("站点 {} 本次上报无有效指标值", reading.siteKey());
            }
            readings.add(reading);
        }
        return readings;
    }

    /**
     * 判断某列是否为站点身份或时间列，而非指标列。
     *
     * @param header         表头
     * @param index          列下标
     * @param corpNameIndex  企业名列下标
     * @param outletIndex    排放口列下标
     * @param sampleTimeIndex 采样时间列下标
     * @return true 表示不是指标列
     */
    private boolean isIdentityColumn(List<String> header, int index, int corpNameIndex, int outletIndex,
                                     int sampleTimeIndex) {
        if (index == corpNameIndex || index == outletIndex || index == sampleTimeIndex) {
            return true;
        }
        String column = header.get(index);
        return CORP_NAME_COLUMN.equals(column) || OUTLET_COLUMN.equals(column) || SAMPLE_TIME_COLUMNS.contains(column);
    }

    /**
     * 构造设备编号候选，按「具体到宽泛」排列。
     *
     * <p>多排放口站点在库里的 {@code device_code} 是「企业编码_排放口」，
     * 单排放口站点是纯企业编码。两个候选都给出后，平台改排放口名不会直接断链。</p>
     *
     * @param corpCode 企业编码
     * @param outlet   排放口名
     * @return 候选设备编号
     */
    private List<String> buildDeviceCodeCandidates(String corpCode, String outlet) {
        String code = corpCode.trim();
        if (StringUtils.isBlank(outlet)) {
            return List.of(code);
        }
        return List.of(code + "_" + outlet.trim(), code);
    }

    /**
     * 构造站点标识，用于日志与采集任务备注。
     *
     * @param corpCode 企业编码
     * @param outlet   排放口名
     * @return 站点标识
     */
    private String buildSiteKey(String corpCode, String outlet) {
        String code = corpCode.trim();
        return StringUtils.isBlank(outlet) ? code : code + "/" + outlet.trim();
    }

    /**
     * 定位数据表。
     *
     * <p>页面把数据表套在一层容器表里，容器表的首个 {@code tr} 只有 1 个单元格。
     * 因此从后往前找：首个满足「表头行直接子单元格数足够且首列是污染企业」的表，
     * 就是内层数据表。</p>
     *
     * @param html 页面内容
     * @return 数据表与其表头行，未找到时返回 null
     */
    private PmcDataTable findDataTable(String html) {
        List<Range> tables = GisPmcHtmlSupport.findElements(html, "table");
        List<Range> rows = GisPmcHtmlSupport.findElements(html, "tr");
        for (int i = tables.size() - 1; i >= 0; i--) {
            Range table = tables.get(i);
            Range header = firstContained(rows, table);
            if (header == null) {
                continue;
            }
            List<String> cells = GisPmcHtmlSupport.directCells(header.innerHtml());
            if (cells.size() < MIN_DATA_COLUMNS) {
                continue;
            }
            if (!GisPmcHtmlSupport.text(cells.getFirst()).startsWith(CORP_NAME_COLUMN)) {
                continue;
            }
            return new PmcDataTable(table, header);
        }
        return null;
    }

    /**
     * 取数据表的直接数据行。
     *
     * <p>排除嵌套子表里的行，以及作为表头的那一行。</p>
     *
     * @param html      页面内容
     * @param dataTable 数据表
     * @return 数据行
     */
    private List<Range> dataRows(String html, PmcDataTable dataTable) {
        List<Range> nestedTables = GisPmcHtmlSupport.findElements(html, "table").stream()
            .filter(table -> isNestedInside(table, dataTable.table()))
            .toList();
        List<Range> rows = new ArrayList<>();
        for (Range row : GisPmcHtmlSupport.findElements(html, "tr")) {
            if (!dataTable.table().contains(row.start())) {
                continue;
            }
            if (row.start() == dataTable.headerRow().start()) {
                continue;
            }
            if (nestedTables.stream().anyMatch(table -> table.contains(row.start()))) {
                continue;
            }
            rows.add(row);
        }
        return rows;
    }

    /**
     * 判断一个表是否嵌套在另一个表内部。
     *
     * <p>必须双向比较区间，不能只看「起点落在对方范围内」：
     * 数据表本身被套在容器表里，只比较起点会把**外层容器表**误判成数据表的子表，
     * 于是数据表的每一行都落在「子表」范围内而被全部丢弃，解析结果恒为 0 行。</p>
     *
     * @param candidate 待判断的表
     * @param parent    外层表
     * @return true 表示 candidate 完整嵌在 parent 内部
     */
    private boolean isNestedInside(Range candidate, Range parent) {
        return candidate.start() > parent.start() && candidate.end() < parent.end();
    }

    /**
     * 取首个落在指定元素内的行。
     *
     * @param rows  行列表
     * @param table 元素
     * @return 首个行，未找到时返回 null
     */
    private Range firstContained(List<Range> rows, Range table) {
        for (Range row : rows) {
            if (table.contains(row.start())) {
                return row;
            }
        }
        return null;
    }

    /**
     * 取单元格文本。
     *
     * @param cells 单元格内容
     * @return 归一化后的文本列表
     */
    private List<String> cellTexts(List<String> cells) {
        return cells.stream().map(GisPmcHtmlSupport::text).toList();
    }

    /**
     * 取指定下标的值。
     *
     * @param values 值列表
     * @param index  下标，为负或越界时返回空串
     * @return 值
     */
    private String valueAt(List<String> values, int index) {
        if (index < 0 || index >= values.size()) {
            return "";
        }
        return StringUtils.defaultString(values.get(index));
    }

    /**
     * 取首个命中的列下标。
     *
     * @param header  表头
     * @param columns 列名候选
     * @return 下标，未命中时返回 -1
     */
    private int indexOfAny(List<String> header, List<String> columns) {
        for (String column : columns) {
            int index = header.indexOf(column);
            if (index >= 0) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 判断单元格是否为「无数据」。
     *
     * @param value 单元格文本
     * @return true 表示无数据
     */
    private boolean isNoData(String value) {
        if (StringUtils.isBlank(value)) {
            return true;
        }
        String trimmed = value.trim();
        return "/".equals(trimmed) || "-".equals(trimmed) || "--".equals(trimmed);
    }

    /**
     * 记录数据新鲜度。
     *
     * @param readings   站点读数
     * @param serverTime 平台时间
     */
    private void logFreshness(List<GisDevicePullReading> readings, LocalDateTime serverTime) {
        if (readings.isEmpty()) {
            return;
        }
        LocalDateTime newest = readings.stream()
            .map(GisDevicePullReading::sampleTime)
            .filter(Objects::nonNull)
            .max(Comparator.naturalOrder())
            .orElse(null);
        if (newest == null) {
            log.warn("【污染源在线监测平台】平台返回 {} 个站点，但采样时间均无法解析", readings.size());
            return;
        }
        Long staleness = GisPmcSampleTimeSupport.stalenessSeconds(newest, serverTime);
        log.info("【污染源在线监测平台】平台返回 {} 个站点，最新采样时间 {}，平台时钟 {}，延迟 {} 秒",
            readings.size(), newest, serverTime, staleness);
    }

    /**
     * 页面内容与平台时间。
     *
     * @param html       页面内容
     * @param serverTime 平台时间
     */
    private record PmcPage(String html, LocalDateTime serverTime) {
    }

    /**
     * 数据表及其表头行。
     *
     * @param table      数据表
     * @param headerRow  表头行
     */
    private record PmcDataTable(GisPmcHtmlSupport.Range table, GisPmcHtmlSupport.Range headerRow) {
    }
}
