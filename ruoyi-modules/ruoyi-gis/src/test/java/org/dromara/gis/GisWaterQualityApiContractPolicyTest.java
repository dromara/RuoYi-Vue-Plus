package org.dromara.gis;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警引擎新增接口的前后端路径契约测试。
 *
 * <p>守住一件事：<b>前端每一个请求的「HTTP 方法 + 路径」在后端都有对应的映射</b>。</p>
 *
 * <p>为什么需要它：这类不一致只在运行期以一个 404/405 暴露，编译期与类型检查都无感。
 * 实测踩过——前端参数列表请求写成了控制器根路径（根路径只映射了 PUT），
 * 结果后端回「不支持 GET 请求」。更隐蔽的一种是路径对但方法错：
 * 路径存在、只是没映射该 HTTP 方法，浏览器里表现为 405，很容易被误读成后端没启动。</p>
 *
 * <p>因此这里对「方法 + 路径」成对校验，而不是只校验路径。反向也校验：
 * 后端新增了端点但前端没接，同样报出来。</p>
 *
 * <p>⚠️ 若后端确实要新增一个「当前前端不调用」的端点，请在本测试的 {@code EXPECTED_UNUSED}
 * 里显式登记并写明用途，不要放开断言。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityApiContractPolicyTest {

    /** 后端控制器 → 对应前端 API 文件。 */
    private static final Map<String, String> CONTROLLER_TO_API = new LinkedHashMap<>();

    static {
        CONTROLLER_TO_API.put(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/"
                + "GisWaterQualityThresholdController.java",
            "nanda-gis-web/src/api/gis/water-quality-threshold/index.ts");
        CONTROLLER_TO_API.put(
            "ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/"
                + "GisWaterQualityWarningParamController.java",
            "nanda-gis-web/src/api/gis/water-quality-warning-param/index.ts");
    }

    /** 后端当前确实不被前端调用的端点，格式 {@code "METHOD 路径"}。登记时须写明用途。 */
    private static final Set<String> EXPECTED_UNUSED = Set.of();

    /** 类级 {@code @RequestMapping}。 */
    private static final Pattern CLASS_MAPPING = Pattern.compile(
        "@RequestMapping\\s*\\(\\s*(?:value\\s*=\\s*)?\"([^\"]*)\"");

    /** 方法级映射；不带路径的（如裸 {@code @PutMapping}）子路径为空。 */
    private static final Pattern METHOD_MAPPING = Pattern.compile(
        "@(Get|Post|Put|Delete)Mapping\\b\\s*(?:\\(\\s*(?:value\\s*=\\s*)?\"([^\"]*)\")?");

    /** 前端 {@code enum Api} 中的路径常量。 */
    private static final Pattern API_ENTRY = Pattern.compile("(\\w+)\\s*=\\s*'([^']*)'");

    /** 前端 {@code Api.<name>} 引用。 */
    private static final Pattern API_REFERENCE = Pattern.compile("Api\\.(\\w+)");

    /** 前端模板字面量里的插值。 */
    private static final Pattern TEMPLATE_SLOT = Pattern.compile("\\$\\{[^}]*}");

    /**
     * 前端每个请求都能在后端找到「同方法 + 同路径」的映射。
     */
    @Test
    void everyFrontendRequestMatchesABackendMapping() {
        List<String> problems = new ArrayList<>();

        CONTROLLER_TO_API.forEach((controllerPath, apiPath) -> {
            Set<String> backend = parseBackendEndpoints(controllerPath);
            for (String call : parseFrontendCalls(apiPath)) {
                if (!backend.contains(call)) {
                    problems.add(String.format(
                        "%n  前端调用：%s%n  后端已有：%s%n  后端文件：%s",
                        call, new TreeSet<>(backend), controllerPath));
                }
            }
        });

        assertThat(problems)
            .as("前端请求与后端映射不一致（路径或 HTTP 方法对不上）")
            .isEmpty();
    }

    /**
     * 后端每个映射都被前端用到。
     *
     * <p>防的是「后端加了端点、前端忘了接」——这种遗漏不会有任何报错，只是功能缺失。</p>
     */
    @Test
    void everyBackendMappingIsUsedByTheFrontend() {
        List<String> unused = new ArrayList<>();

        CONTROLLER_TO_API.forEach((controllerPath, apiPath) -> {
            Set<String> frontend = new LinkedHashSet<>(parseFrontendCalls(apiPath));
            for (String endpoint : parseBackendEndpoints(controllerPath)) {
                if (!frontend.contains(endpoint) && !EXPECTED_UNUSED.contains(endpoint)) {
                    unused.add(endpoint + "  （" + controllerPath + "）");
                }
            }
        });

        assertThat(unused)
            .as("后端端点未被前端调用；若属有意为之，请登记到 EXPECTED_UNUSED 并写明用途")
            .isEmpty();
    }

    // ------------------------------------------------------------------ 解析后端

    /**
     * 解析控制器里的全部端点，形如 {@code "GET /gis/xxx/list"}。
     *
     * @param controllerPath 相对仓库根的控制器路径
     * @return 端点集合
     */
    private static Set<String> parseBackendEndpoints(String controllerPath) {
        String source = read(controllerPath);
        Matcher classMatcher = CLASS_MAPPING.matcher(source);
        assertThat(classMatcher.find()).as("控制器必须有类级 @RequestMapping：%s", controllerPath).isTrue();
        String base = classMatcher.group(1);

        Set<String> endpoints = new LinkedHashSet<>();
        Matcher matcher = METHOD_MAPPING.matcher(source);
        while (matcher.find()) {
            String method = matcher.group(1).toUpperCase();
            String sub = matcher.group(2) == null ? "" : matcher.group(2);
            endpoints.add(method + " " + normalize(base + sub));
        }
        assertThat(endpoints).as("控制器应至少有一个端点：%s", controllerPath).isNotEmpty();
        return endpoints;
    }

    /**
     * 把路径模板参数统一成 {@code *}，便于前后端比对。
     *
     * <p>后端写 {@code {thresholdId}}、前端写 {@code ${thresholdId}}，归一后都是 {@code *}。</p>
     *
     * @param path 路径
     * @return 归一后的路径
     */
    private static String normalize(String path) {
        return path.replaceAll("\\{[^}]*}", "*");
    }

    // ------------------------------------------------------------------ 解析前端

    /**
     * 解析前端 API 文件里的全部请求，形如 {@code "GET /gis/xxx/list"}。
     *
     * @param apiPath 相对仓库根的前端 API 文件路径
     * @return 请求集合
     */
    private static List<String> parseFrontendCalls(String apiPath) {
        String source = read(apiPath);
        Map<String, String> constants = parseApiConstants(source);

        List<String> calls = new ArrayList<>();
        int index = 0;
        while (index < source.length()) {
            int callIndex = source.indexOf("alovaInstance.", index);
            int exportIndex = source.indexOf("gisExport(", index);
            int templateIndex = source.indexOf("gisTemplate(", index);
            int next = minPositive(callIndex, exportIndex, templateIndex);
            if (next < 0) {
                break;
            }
            if (next == exportIndex) {
                calls.add("POST " + normalize(resolve(source, exportIndex + "gisExport(".length(), constants)));
            } else if (next == templateIndex) {
                calls.add("GET " + normalize(resolve(source, templateIndex + "gisTemplate(".length(), constants)));
            } else {
                int verbStart = callIndex + "alovaInstance.".length();
                int verbEnd = verbStart;
                while (verbEnd < source.length() && Character.isJavaIdentifierPart(source.charAt(verbEnd))) {
                    verbEnd++;
                }
                String verb = source.substring(verbStart, verbEnd);
                int argStart = skipGenerics(source, verbEnd);
                calls.add(toHttpMethod(verb) + " "
                    + normalize(resolve(source, argStart + 1, constants)));
                next = argStart;
            }
            index = next + 1;
        }
        assertThat(calls).as("前端 API 文件应至少有一个请求：%s", apiPath).isNotEmpty();
        return calls;
    }

    /**
     * 解析 {@code enum Api} 里的路径常量。
     *
     * @param source 源码
     * @return 常量名 → 路径
     */
    private static Map<String, String> parseApiConstants(String source) {
        int start = source.indexOf("enum Api {");
        assertThat(start).as("前端 API 文件应有 enum Api").isGreaterThanOrEqualTo(0);
        int end = source.indexOf('}', start);
        Map<String, String> constants = new LinkedHashMap<>();
        Matcher matcher = API_ENTRY.matcher(source.substring(start, end));
        while (matcher.find()) {
            constants.put(matcher.group(1), matcher.group(2));
        }
        assertThat(constants).as("enum Api 应至少有一个路径常量").isNotEmpty();
        return constants;
    }

    /**
     * 读出以某个位置开始、到顶层逗号或右括号为止的第一个实参，并解析成具体路径。
     *
     * @param source 源码
     * @param argStart 实参起始下标
     * @param constants {@code enum Api} 常量
     * @return 具体路径
     */
    private static String resolve(String source, int argStart, Map<String, String> constants) {
        int depth = 0;
        int cursor = argStart;
        while (cursor < source.length()) {
            char current = source.charAt(cursor);
            if (current == '(' || current == '[' || current == '{') {
                depth++;
            } else if (current == ')' && depth == 0) {
                break;
            } else if (current == ')' || current == ']' || current == '}') {
                depth--;
            } else if (current == ',' && depth == 0) {
                break;
            }
            cursor++;
        }
        String expression = source.substring(argStart, cursor).trim();

        // 先展开 Api.<name>，再逐个处理模板插值
        Matcher references = API_REFERENCE.matcher(expression);
        StringBuilder expanded = new StringBuilder();
        while (references.find()) {
            String value = constants.get(references.group(1));
            assertThat(value).as("前端引用了未定义的 Api.%s", references.group(1)).isNotNull();
            references.appendReplacement(expanded, Matcher.quoteReplacement(value));
        }
        references.appendTail(expanded);

        // `${/gis/xxx}` 说明插值本身就是路径常量，展开后要用它本身而不是 *；
        // 只有 `${someVar}` 这种运行时变量才归一成 *
        Matcher slots = TEMPLATE_SLOT.matcher(expanded.toString());
        StringBuilder resolved = new StringBuilder();
        while (slots.find()) {
            String slot = slots.group();
            String inner = slot.substring(2, slot.length() - 1).trim();
            slots.appendReplacement(resolved,
                Matcher.quoteReplacement(inner.startsWith("/") ? inner : "*"));
        }
        slots.appendTail(resolved);
        return resolved.toString().replace("`", "").replace("'", "").replace("\"", "").trim();
    }

    /**
     * 跳过泛型参数列表，返回左括号的下标。
     *
     * @param source 源码
     * @param from 起始下标
     * @return 左括号下标
     */
    private static int skipGenerics(String source, int from) {
        int cursor = from;
        while (cursor < source.length() && Character.isWhitespace(source.charAt(cursor))) {
            cursor++;
        }
        if (cursor < source.length() && source.charAt(cursor) == '<') {
            int depth = 0;
            while (cursor < source.length()) {
                char current = source.charAt(cursor);
                if (current == '<') {
                    depth++;
                } else if (current == '>') {
                    depth--;
                    if (depth == 0) {
                        cursor++;
                        break;
                    }
                }
                cursor++;
            }
        }
        while (cursor < source.length() && source.charAt(cursor) != '(') {
            cursor++;
        }
        assertThat(cursor).as("未找到请求方法的实参列表").isLessThan(source.length());
        return cursor;
    }

    /**
     * 前端请求动词 → HTTP 方法。
     *
     * @param verb 动词
     * @return HTTP 方法
     */
    private static String toHttpMethod(String verb) {
        if (verb.startsWith("get")) {
            return "GET";
        }
        if (verb.startsWith("post")) {
            return "POST";
        }
        if (verb.startsWith("put")) {
            return "PUT";
        }
        if (verb.startsWith("delete")) {
            return "DELETE";
        }
        throw new IllegalArgumentException("未识别的请求动词：" + verb);
    }

    /**
     * 取三个下标里最小的非负值。
     *
     * @param values 下标
     * @return 最小非负下标；全为负时返回 -1
     */
    private static int minPositive(int... values) {
        int min = -1;
        for (int value : values) {
            if (value >= 0 && (min < 0 || value < min)) {
                min = value;
            }
        }
        return min;
    }

    /**
     * 读取仓库内文件。
     *
     * @param relative 相对仓库根路径
     * @return 文件内容
     */
    private static String read(String relative) {
        Path file = repositoryRoot().resolve(relative);
        assertThat(Files.isRegularFile(file)).as("文件必须存在：%s", relative).isTrue();
        try {
            return Files.readString(file);
        } catch (Exception e) {
            throw new IllegalStateException("读取文件失败: " + relative, e);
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
