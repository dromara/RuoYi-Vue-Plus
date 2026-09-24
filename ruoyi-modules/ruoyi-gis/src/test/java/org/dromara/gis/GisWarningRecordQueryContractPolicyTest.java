package org.dromara.gis;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.bo.GisWarningRecordBo;
import org.dromara.gis.service.impl.GisWarningRecordServiceImpl;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 预警记录查询条件契约测试。
 *
 * <p>守住一件事：<b>前端搜索表单上出现的每个查询条件，后端查询条件构建器都必须消费</b>。</p>
 *
 * <p>为什么需要它：这类不一致不会报错，只会「查询没反应」——用户在输入框里填了值、点了查询，
 * 后端既不报错也不过滤，浏览器里表现为「没有符合条件的数据」，很容易被误读成数据缺失或
 * 权限问题（实测踩过：预警编号、预警标题、指标编码三个输入框此前从未被后端消费）。
 * 编译期、类型检查、启动期全都无感，因此必须做成静态交叉校验。</p>
 *
 * <p>反向也校验：后端消费了、前端却没提供入口的条件，需要登记到
 * {@link #BACKEND_ONLY_CONDITIONS} 并写明用途，避免它悄悄变成「谁都用不上的条件」。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningRecordQueryContractPolicyTest {

    /** 前端搜索表单。 */
    private static final String SEARCH_FORM = "nanda-gis-web/src/views/gisControl/warning-record/warning-record-search.vue";

    /** 后端查询条件构建器所在实现类。 */
    private static final String SERVICE_IMPL =
        "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRecordServiceImpl.java";

    /**
     * 后端消费了、但前端预警记录页不提供入口的条件。
     *
     * <p>这些条件服务于别的调用方（看板、其它模块的联动查询）或由前端以间接形式传参，
     * 不是遗忘。新增条目时须写明用途。</p>
     */
    private static final Set<String> BACKEND_ONLY_CONDITIONS = Set.of(
        // 园区/企业维度：由数据权限与其它页面（地图、看板）使用，预警记录页不暴露
        "deptId", "enterpriseId",
        // 业务对象维度：设备绑定对象（河道/排口/排水户等）的通用条件
        "targetType", "targetId",
        // 提示窗维度：由「提示窗本轮触发过的预警」查询使用，预警记录页不暴露入口
        "popupId",
        // params 是 MyBatis-Plus 的扩展条件容器（承载 beginTime/endTime），不是表单字段
        "params");

    /**
     * 前端表单里以间接形式传参、因此不需要后端 {@code query.getXxx()} 逐字段消费的项。
     *
     * <p>例如日期范围控件（{@code xxxRange}）会在表单侧被折叠进 {@code params.beginTime/endTime}。
     * 目前预警记录页没有此类控件，故为空；将来新增时必须登记并写明落到哪个 params 键。</p>
     */
    private static final Set<String> FRONTEND_INDIRECT_FIELDS = Set.of();

    /** 前端 {@code FormItem name="xxx"}。 */
    private static final Pattern FORM_ITEM_NAME = Pattern.compile("<FormItem[^>]*\\bname=\"([^\"]+)\"");

    /** 后端查询条件里的 {@code query.getXxx()}。 */
    private static final Pattern CONDITION_GETTER = Pattern.compile("query\\.get([A-Z]\\w*)\\(\\)");

    @BeforeAll
    static void initTableInfo() {
        // LambdaQueryWrapper 解析 GisWarningRecord::getDeviceId 需要该实体的列缓存
        TableInfoHelper.initTableInfo(
            new MapperBuilderAssistant(new MybatisConfiguration(), ""), GisWarningRecord.class);
    }

    /**
     * 前端表单的每个查询条件都在后端被消费。
     */
    @Test
    void everySearchFormConditionIsConsumedByBackend() throws Exception {
        Set<String> frontend = parseFormItemNames();
        Set<String> backend = parseConsumedConditions();

        Set<String> missing = new TreeSet<>(frontend);
        missing.removeAll(backend);
        missing.removeAll(FRONTEND_INDIRECT_FIELDS);

        assertThat(missing)
            .as("前端搜索表单上的条件未被后端消费（查询会静默失效，请补进 %s#buildQueryWrapper）", SERVICE_IMPL)
            .isEmpty();

        // 设备条件必须真的在表单里（本次需求：预警记录按设备筛选）
        assertThat(frontend).as("搜索表单应包含设备条件").contains("deviceId");
    }

    /**
     * 后端消费的每个条件都有前端入口，或在白名单里写明用途。
     */
    @Test
    void everyBackendConditionHasAFrontendEntryOrIsExplained() throws Exception {
        Set<String> frontend = parseFormItemNames();
        Set<String> backend = parseConsumedConditions();

        Set<String> unexplained = new TreeSet<>(backend);
        unexplained.removeAll(frontend);
        unexplained.removeAll(BACKEND_ONLY_CONDITIONS);

        assertThat(unexplained)
            .as("后端消费的条件在前端没有入口；若属有意为之，请登记到 BACKEND_ONLY_CONDITIONS 并写明用途")
            .isEmpty();
    }

    /**
     * 行为层：给出的条件真的会拼进 SQL，且条件为空时不带任何过滤。
     *
     * <p>比读源码更接近真实结果——它同时防「写了但写错列/写反判空」这类只在运行期暴露的问题。</p>
     */
    @Test
    void conditionsAreAppliedToSqlOnlyWhenPresent() throws Exception {
        GisWarningRecordBo bo = new GisWarningRecordBo();
        bo.setDeviceId(2067487086127341701L);
        bo.setWarningCode("wq-cod");
        bo.setWarningTitle("超标");
        bo.setMetricCode("COD");

        String sql = buildQueryWrapperSql(bo).toUpperCase();
        assertThat(sql).contains("DEVICE_ID =", "WARNING_CODE LIKE", "WARNING_TITLE LIKE", "METRIC_CODE LIKE");
        // 分页排序必须显式且唯一定序，否则翻页会重复/漏读
        assertThat(sql).contains("ORDER BY TRIGGER_TIME DESC", "WARNING_ID DESC");

        String empty = buildQueryWrapperSql(new GisWarningRecordBo()).toUpperCase();
        assertThat(empty).doesNotContain("DEVICE_ID", "WARNING_CODE", "WARNING_TITLE", "METRIC_CODE");

        // 空条件不是空 SQL：排序仍在，否则分页查询结果不稳定
        assertThat(empty).contains("ORDER BY TRIGGER_TIME DESC");
    }

    /**
     * 反射调用私有的查询条件构建器并取出 SQL 片段。
     *
     * @param bo 查询条件
     * @return SQL 片段
     * @throws Exception 反射失败
     */
    private static String buildQueryWrapperSql(GisWarningRecordBo bo) throws Exception {
        // 该方法不触碰任何 mapper，只为构造查询条件，故依赖可传 null
        GisWarningRecordServiceImpl service = new GisWarningRecordServiceImpl(null, null, null);
        Method method = GisWarningRecordServiceImpl.class
            .getDeclaredMethod("buildQueryWrapper", GisWarningRecordBo.class);
        method.setAccessible(true);
        @SuppressWarnings("unchecked")
        LambdaQueryWrapper<GisWarningRecord> wrapper =
            (LambdaQueryWrapper<GisWarningRecord>) method.invoke(service, bo);
        return wrapper.getSqlSegment();
    }

    /**
     * 解析前端搜索表单里的全部 {@code FormItem name}。
     *
     * @return 字段名集合
     */
    private static Set<String> parseFormItemNames() throws Exception {
        String source = Files.readString(repositoryRoot().resolve(SEARCH_FORM));
        Set<String> names = new LinkedHashSet<>();
        Matcher matcher = FORM_ITEM_NAME.matcher(source);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        assertThat(names).as("搜索表单应至少有一个查询条件：%s", SEARCH_FORM).isNotEmpty();
        return names;
    }

    /**
     * 解析后端查询条件构建器消费的字段名。
     *
     * @return 字段名集合（小驼峰）
     */
    private static Set<String> parseConsumedConditions() throws Exception {
        String source = Files.readString(repositoryRoot().resolve(SERVICE_IMPL));
        String body = stripComments(extractMethodBody(source, "buildQueryWrapper"));
        Matcher matcher = CONDITION_GETTER.matcher(body);
        Set<String> fields = new LinkedHashSet<>();
        while (matcher.find()) {
            String getter = matcher.group(1);
            fields.add(Character.toLowerCase(getter.charAt(0)) + getter.substring(1));
        }
        assertThat(fields).as("未解析到任何查询条件，请检查 %s 的写法", SERVICE_IMPL).isNotEmpty();
        return fields;
    }

    /**
     * 去掉行注释与块注释。
     *
     * <p>必须做这一步：源码文本扫描若把注释里的 {@code query.getXxx()} 也算成「已消费」，
     * 那么把条件注释掉（正是本测试要拦的静默失效）反而不会变红——测试就形同虚设。</p>
     *
     * @param source 源码
     * @return 去掉注释后的源码
     */
    private static String stripComments(String source) {
        return source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("//[^\\n]*", " ");
    }

    /**
     * 按方法名截取方法体（含嵌套花括号）。
     *
     * <p>必须锚定<b>方法声明</b>而不是方法名首次出现的位置：同名方法的调用
     * （如 {@code queryPageList} 里的 {@code buildQueryWrapper(bo)}）出现在声明之前，
     * 从调用处往下找花括号会落到下一个方法体上，解析出错误的字段集合。</p>
     *
     * @param source 源码
     * @param methodName 方法名
     * @return 方法体文本（不含最外层花括号）
     */
    private static String extractMethodBody(String source, String methodName) {
        Pattern declaration = Pattern.compile(
            "\\b\\w[\\w<>\\[\\],\\s]*\\s+" + methodName + "\\s*\\([^)]*\\)\\s*\\{");
        Matcher matcher = declaration.matcher(source);
        assertThat(matcher.find()).as("未找到方法声明：%s", methodName).isTrue();
        int open = matcher.end() - 1;
        int depth = 0;
        for (int cursor = open; cursor < source.length(); cursor++) {
            char current = source.charAt(cursor);
            if (current == '{') {
                depth++;
            } else if (current == '}') {
                depth--;
                if (depth == 0) {
                    return source.substring(open + 1, cursor);
                }
            }
        }
        throw new IllegalStateException("方法体未闭合：" + methodName);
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
}
