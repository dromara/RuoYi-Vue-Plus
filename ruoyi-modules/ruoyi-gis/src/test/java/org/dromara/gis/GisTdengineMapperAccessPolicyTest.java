package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TDengine Mapper 访问路径的策略测试。
 *
 * <p>守住一条硬约束：<b>TDengine 的 Mapper 只能经 {@code @DS("tdengine")} +
 * {@code @Transactional(propagation = NOT_SUPPORTED)} 的类访问</b>。</p>
 *
 * <p>为什么这条约束值得用测试守：监测数据的写入链路
 * （{@code GisMonitorDataWriteServiceImpl#write}）跑在 MySQL 事务里，
 * 事务一旦开启就把主库连接绑定到当前线程。此时任何直接注入 TDengine Mapper
 * 且没有挂起事务的调用，都会<b>继续复用主库连接</b>，把
 * {@code from gis.gis_monitor_history} 发给 MySQL，报出
 * {@code Unknown database 'gis'} —— 库名对不上，报错信息却在
 * TDengine 的 Mapper XML 上，很容易被误判成 TDengine 配置问题。</p>
 *
 * <p>本测试正是为这个坑写的：2026-09-15 接入污水实时拉取后，
 * 「COD 连续上升」预警规则触发 {@code GisWarningEvaluateServiceImpl}
 * 直接调用 Taos Mapper，导致该指标<b>每一条</b>数据都写入失败。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisTdengineMapperAccessPolicyTest {

    /** TDengine 历史数据 Mapper 的全限定名。 */
    private static final String TAOS_MAPPER = "org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper";

    /** 允许引用该 Mapper 的类：只有这两处声明了切库与挂起事务的注解。 */
    private static final Set<String> ALLOWED_USERS = Set.of(
        "GisTdengineMonitorDataHistoryStore.java",
        "GisMonitorDataHistoryTaosService.java");

    /** 切库注解：缺了它，语句会落到主库。 */
    private static final String DS_ANNOTATION = "@DS(\"tdengine\")";

    /** 挂起事务：缺了它，@DS 在已开启的事务里不生效。 */
    private static final String SUSPEND_ANNOTATION = "Propagation.NOT_SUPPORTED";

    /**
     * 只有声明了切库注解的类才可以直接引用 TDengine Mapper。
     */
    @Test
    void onlyDatasourceAwareClassesMayUseTheTaosMapper() throws IOException {
        List<Path> users = sourceFiles().stream()
            .filter(file -> contains(file, TAOS_MAPPER))
            .toList();

        assertThat(users)
            .as("引用 %s 的类必须限定在 %s 内；新增引用请改走历史数据存储抽象", TAOS_MAPPER, ALLOWED_USERS)
            .isNotEmpty();
        assertThat(users.stream().map(file -> file.getFileName().toString()).collect(Collectors.toSet()))
            .as("TDengine Mapper 只允许由存储实现与通用 Taos 服务引用，其余类一律走 GisMonitorDataHistoryStore")
            .isEqualTo(ALLOWED_USERS);
    }

    /**
     * 允许引用 Mapper 的类必须同时具备「切库」与「挂起事务」两个注解。
     *
     * <p>只加 {@code @DS} 是不够的：在已开启的事务内它会被事务绑定的连接吞掉，
     * 这是本类存在的核心原因，因此单独断言。</p>
     */
    @Test
    void taosMapperUsersDeclareDatasourceAndTransactionSuspension() throws IOException {
        for (Path file : sourceFiles()) {
            if (!contains(file, TAOS_MAPPER)) {
                continue;
            }
            String source = Files.readString(file);
            assertThat(source)
                .as("%s 必须声明 %s，否则语句会落到主库", file.getFileName(), DS_ANNOTATION)
                .contains(DS_ANNOTATION);
            assertThat(source)
                .as("%s 必须声明 %s，否则在既有事务内 @DS 不生效", file.getFileName(), SUSPEND_ANNOTATION)
                .contains(SUSPEND_ANNOTATION);
        }
    }

    /**
     * 预警评估不得绕开存储抽象直接读 TDengine。
     *
     * <p>这条是本次故障的直接回归用例：预警评估在写事务内被调用，
     * 「连续上升」规则需要回看历史采样点，一旦直连 Taos Mapper，
     * 该指标的写入就会整批失败（实测 COD 指标 49 条全部未落库）。</p>
     */
    @Test
    void warningEvaluationReadsHistoryThroughTheStoreAbstraction() throws IOException {
        Path evaluator = sourceFiles().stream()
            .filter(file -> file.getFileName().toString().equals("GisWarningEvaluateServiceImpl.java"))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("未找到 GisWarningEvaluateServiceImpl"));

        String source = Files.readString(evaluator);
        assertThat(source)
            .as("预警评估在写事务内执行，直连 TDengine Mapper 会把语句发给主库")
            .doesNotContain("import " + TAOS_MAPPER + ";");
        assertThat(source)
            .as("预警评估应经 GisTdengineMonitorDataHistoryStore 读取历史采样点")
            .contains("GisTdengineMonitorDataHistoryStore");
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 列出 ruoyi-gis 主代码下的全部 Java 源文件。
     *
     * @return 源文件列表
     */
    private static List<Path> sourceFiles() throws IOException {
        Path root = repositoryRoot().resolve("ruoyi-modules/ruoyi-gis/src/main/java");
        assertThat(Files.isDirectory(root)).as("主代码目录必须存在：%s", root).isTrue();
        try (Stream<Path> walk = Files.walk(root)) {
            return walk.filter(path -> path.toString().endsWith(".java")).toList();
        }
    }

    /**
     * 判断文件内容是否包含指定文本。
     *
     * @param file 源文件
     * @param text 文本
     * @return 包含时为 true
     */
    private static boolean contains(Path file, String text) {
        try {
            return Files.readString(file).contains(text);
        } catch (IOException e) {
            throw new IllegalStateException("读取源文件失败: " + file, e);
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
}
