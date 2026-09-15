package org.dromara.gis.pull.pmc;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 污染源平台页面的最小 HTML 提取工具。
 *
 * <p>目标平台是 IIS + ASP.NET WebForms，页面里真正有用的只有三样东西：
 * 隐藏字段、单选组当前值、以及一张数据表。为此引入 Jsoup 之类的完整 DOM 解析器
 * 在收益上并不划算（本项目对 ruoyi-gis 的依赖清单做了「不新增依赖」的约束），
 * 因此这里实现一个只做标签扫描的极简提取器：</p>
 *
 * <ul>
 *   <li>{@link #scanTags(String)}：按引号与注释规则切出全部标签，跳过 script/style 内容；</li>
 *   <li>{@link #findElements(String, String)}：按标签名配对开始/结束标签，得到元素范围；</li>
 *   <li>{@link #directCells(String)}：取一行的**直接子**单元格，嵌套子表的单元格不计入。</li>
 * </ul>
 *
 * <p>「直接子单元格」是关键：页面把数据表套在一层只有 1 个单元格的容器表里，
 * 若按第一个含「污染企业」的表去取，外层容器会被误认为数据表，
 * 而它的首行其实是内层表的表头，最终解析出来的列会整体错位。</p>
 *
 * @author Liu Hao
 */
final class GisPmcHtmlSupport {

    /**
     * 下钻链接里的企业编码，形如 {@code OpenDetail('341124001','全称')}。
     *
     * <p>编码挂在 {@code href} 上而不是 {@code onclick} 上，两种都兼容。</p>
     */
    private static final Pattern OPEN_DETAIL = Pattern.compile("OpenDetail\\s*\\(\\s*['\"]([^'\"]*)['\"]");

    /**
     * 以 script/style 为内容的元素名，取文本时应整段跳过。
     */
    private static final List<String> SKIPPED_CONTENT_TAGS = List.of("script", "style");

    private GisPmcHtmlSupport() {
    }

    /**
     * 一个标签在原文中的位置与原始文本。
     *
     * @param name    小写标签名
     * @param closing 是否为结束标签
     * @param raw     原始文本
     * @param start   起始下标（含）
     * @param end     结束下标（不含）
     */
    private record Tag(String name, boolean closing, String raw, int start, int end) {
    }

    /**
     * 一个元素在原文中的范围。
     *
     * @param start      元素起始下标（含开始标签）
     * @param innerStart 元素内容起始下标
     * @param end        元素结束下标（不含结束标签之后的位置）
     * @param innerHtml  元素内容
     */
    record Range(int start, int innerStart, int end, String innerHtml) {

        /**
         * 判断下标是否落在该元素内部（含子元素）。
         *
         * @param index 下标
         * @return true 表示在内部
         */
        boolean contains(int index) {
            return index > start && index < end;
        }
    }

    /**
     * 切出全部标签。
     *
     * <p>会跳过注释与 script/style 的正文：脚本里出现的 {@code <} 与 {@code '}'}
     * 不是标签也不是属性，不跳过会解析出幻影标签。</p>
     *
     * @param html 原始 HTML
     * @return 标签列表，按出现顺序
     */
    static List<Tag> scanTags(String html) {
        List<Tag> tags = new ArrayList<>();
        if (html == null || html.isEmpty()) {
            return tags;
        }
        int length = html.length();
        int cursor = 0;
        while (cursor < length) {
            int lt = html.indexOf('<', cursor);
            if (lt < 0) {
                break;
            }
            if (html.startsWith("<!--", lt)) {
                int commentEnd = html.indexOf("-->", lt + 4);
                cursor = commentEnd < 0 ? length : commentEnd + 3;
                continue;
            }
            int nameStart = lt + 1;
            boolean closing = nameStart < length && html.charAt(nameStart) == '/';
            if (closing) {
                nameStart++;
            }
            if (nameStart >= length || !isNameStart(html.charAt(nameStart))) {
                // <!DOCTYPE、<?xml 以及正文里裸露的 <
                cursor = lt + 1;
                continue;
            }
            int nameEnd = nameStart;
            while (nameEnd < length && isNameChar(html.charAt(nameEnd))) {
                nameEnd++;
            }
            String name = html.substring(nameStart, nameEnd).toLowerCase(Locale.ROOT);
            int tagEnd = findTagEnd(html, nameEnd);
            if (tagEnd < 0) {
                break;
            }
            tags.add(new Tag(name, closing, html.substring(lt, tagEnd + 1), lt, tagEnd + 1));
            cursor = tagEnd + 1;
            if (!closing && SKIPPED_CONTENT_TAGS.contains(name)) {
                cursor = skipSkippedContent(html, name, cursor, tags);
            }
        }
        return tags;
    }

    /**
     * 跳过 script/style 的正文，并把对应的结束标签登记进标签列表。
     *
     * @param html   原始 HTML
     * @param name   元素名
     * @param cursor 当前游标位置
     * @param tags   标签列表
     * @return 跳过后的游标位置
     */
    private static int skipSkippedContent(String html, String name, int cursor, List<Tag> tags) {
        String closer = "</" + name;
        int close = indexOfIgnoreCase(html, closer, cursor);
        if (close < 0) {
            return html.length();
        }
        int closeEnd = findTagEnd(html, close + closer.length());
        if (closeEnd < 0) {
            return html.length();
        }
        tags.add(new Tag(name, true, html.substring(close, closeEnd + 1), close, closeEnd + 1));
        return closeEnd + 1;
    }

    /**
     * 查找开始标签的 {@code >} 位置，跳过引号内的内容。
     *
     * @param html  原始 HTML
     * @param start 开始搜索的下标
     * @return {@code >} 的下标，找不到时返回 -1
     */
    private static int findTagEnd(String html, int start) {
        char quote = 0;
        for (int i = start; i < html.length(); i++) {
            char c = html.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return i;
            }
        }
        return -1;
    }

    /**
     * 不区分大小写地查找子串。
     *
     * @param html   原始 HTML
     * @param needle 子串
     * @param from   起始下标
     * @return 首次出现位置，找不到时返回 -1
     */
    private static int indexOfIgnoreCase(String html, String needle, int from) {
        int limit = html.length() - needle.length();
        for (int i = Math.max(from, 0); i <= limit; i++) {
            if (html.regionMatches(true, i, needle, 0, needle.length())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 判断字符能否作为标签名首字符。
     *
     * @param c 字符
     * @return true 表示可以
     */
    private static boolean isNameStart(char c) {
        return Character.isLetter(c);
    }

    /**
     * 判断字符能否作为标签名后续字符。
     *
     * @param c 字符
     * @return true 表示可以
     */
    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '-' || c == '_' || c == ':';
    }

    /**
     * 按标签名查找全部元素。
     *
     * @param html   原始 HTML
     * @param tagName 标签名，不区分大小写
     * @return 元素范围列表，按出现顺序
     */
    static List<Range> findElements(String html, String tagName) {
        List<Tag> tags = scanTags(html);
        List<Range> ranges = new ArrayList<>();
        List<Integer> openStack = new ArrayList<>();
        for (int i = 0; i < tags.size(); i++) {
            Tag tag = tags.get(i);
            if (!tag.name().equals(tagName)) {
                continue;
            }
            if (!tag.closing()) {
                openStack.add(i);
            } else if (!openStack.isEmpty()) {
                Tag open = tags.get(openStack.removeLast());
                ranges.add(new Range(open.start(), open.end(), tag.start(), html.substring(open.end(), tag.start())));
            }
        }
        ranges.sort(java.util.Comparator.comparingInt(Range::start));
        return ranges;
    }

    /**
     * 取一行的直接子单元格。
     *
     * <p>判断依据是「该单元格开始标签出现时，所在片段内尚未进入任何嵌套 table」。
     * 这样嵌套子表的单元格不会被当成本行的列，避免列错位。</p>
     *
     * @param rowInnerHtml 行的内容
     * @return 单元格内容列表；元素为原始 HTML，取值时再取文本
     */
    static List<String> directCells(String rowInnerHtml) {
        List<String> cells = new ArrayList<>();
        if (rowInnerHtml == null || rowInnerHtml.isEmpty()) {
            return cells;
        }
        int tableDepth = 0;
        int cellDepth = 0;
        int cellInnerStart = -1;
        for (Tag tag : scanTags(rowInnerHtml)) {
            if ("table".equals(tag.name())) {
                tableDepth += tag.closing() ? -1 : 1;
                continue;
            }
            if (!"td".equals(tag.name()) && !"th".equals(tag.name())) {
                continue;
            }
            if (!tag.closing()) {
                if (tableDepth == 0 && cellDepth == 0) {
                    cellInnerStart = tag.end();
                }
                cellDepth++;
                continue;
            }
            if (cellDepth <= 0) {
                continue;
            }
            cellDepth--;
            if (cellDepth == 0 && tableDepth == 0 && cellInnerStart >= 0) {
                cells.add(rowInnerHtml.substring(cellInnerStart, tag.start()));
                cellInnerStart = -1;
            }
        }
        return cells;
    }

    /**
     * 提取全部开始标签的原始文本。
     *
     * @param html    原始 HTML
     * @param tagName 标签名，不区分大小写
     * @return 原始开始标签列表
     */
    static List<String> startTags(String html, String tagName) {
        List<String> result = new ArrayList<>();
        for (Tag tag : scanTags(html)) {
            if (!tag.closing() && tag.name().equals(tagName)) {
                result.add(tag.raw());
            }
        }
        return result;
    }

    /**
     * 取标签上属性的值。
     *
     * @param rawTag 原始开始标签
     * @param name   属性名
     * @return 属性值，未出现时返回空
     */
    static Optional<String> attribute(String rawTag, String name) {
        if (rawTag == null || name == null) {
            return Optional.empty();
        }
        String regex = "(?:^|\\s)" + Pattern.quote(name) + "\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^\\s\"'>]+))";
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(rawTag);
        if (!matcher.find()) {
            return Optional.empty();
        }
        String value = matcher.group(1) != null ? matcher.group(1)
            : matcher.group(2) != null ? matcher.group(2) : matcher.group(3);
        return Optional.of(decodeEntities(value));
    }

    /**
     * 判断标签上是否出现某属性（含裸属性写法）。
     *
     * @param rawTag 原始开始标签
     * @param name   属性名
     * @return true 表示出现
     */
    static boolean hasAttribute(String rawTag, String name) {
        if (rawTag == null || name == null) {
            return false;
        }
        String regex = "(?:^|\\s)" + Pattern.quote(name) + "(?:\\s*=|\\s|/?>)";
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(rawTag).find();
    }

    /**
     * 取元素文本：去掉标签、归一化空白与实体。
     *
     * <p>平台表头形如 {@code <th>污染企业\n        </th>}，因此必须折叠内部空白，
     * 否则「来源字段」永远匹配不上指标配置。</p>
     *
     * @param html 原始 HTML
     * @return 归一化后的文本
     */
    static String text(String html) {
        if (html == null || html.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder(html.length());
        int cursor = 0;
        String skipping = null;
        for (Tag tag : scanTags(html)) {
            if (skipping != null) {
                if (tag.closing() && tag.name().equals(skipping)) {
                    skipping = null;
                    cursor = tag.end();
                }
                continue;
            }
            builder.append(html, cursor, tag.start());
            cursor = tag.end();
            if (!tag.closing() && SKIPPED_CONTENT_TAGS.contains(tag.name())) {
                skipping = tag.name();
            }
        }
        if (skipping == null) {
            builder.append(html, cursor, html.length());
        }
        return decodeEntities(builder.toString())
            .replace('\u00A0', ' ')
            .replaceAll("\\s+", " ")
            .trim();
    }

    /**
     * 从行内容里取企业编码。
     *
     * @param rowHtml 行内容
     * @return 企业编码，未找到时返回空串
     */
    static String openDetailCode(String rowHtml) {
        if (rowHtml == null || rowHtml.isEmpty()) {
            return "";
        }
        Matcher matcher = OPEN_DETAIL.matcher(rowHtml);
        return matcher.find() ? matcher.group(1).trim() : "";
    }

    /**
     * 解码 HTML 实体。
     *
     * @param value 原始文本
     * @return 解码后的文本
     */
    static String decodeEntities(String value) {
        if (value == null || value.indexOf('&') < 0) {
            return value;
        }
        StringBuilder builder = new StringBuilder(value.length());
        int i = 0;
        while (i < value.length()) {
            char c = value.charAt(i);
            if (c != '&') {
                builder.append(c);
                i++;
                continue;
            }
            int semicolon = value.indexOf(';', i + 1);
            if (semicolon < 0 || semicolon - i > 10) {
                builder.append(c);
                i++;
                continue;
            }
            String decoded = decodeEntityBody(value.substring(i + 1, semicolon));
            if (decoded == null) {
                builder.append(c);
                i++;
                continue;
            }
            builder.append(decoded);
            i = semicolon + 1;
        }
        return builder.toString();
    }

    /**
     * 解码单个实体名。
     *
     * @param body 实体名（不含 {@code &} 与 {@code ;}）
     * @return 解码结果，无法识别时返回 null
     */
    private static String decodeEntityBody(String body) {
        if (body.isEmpty()) {
            return null;
        }
        if (body.charAt(0) == '#') {
            try {
                boolean hex = body.length() > 1 && (body.charAt(1) == 'x' || body.charAt(1) == 'X');
                int code = hex ? Integer.parseInt(body.substring(2), 16) : Integer.parseInt(body.substring(1));
                return code > 0 && code <= Character.MAX_CODE_POINT ? new String(Character.toChars(code)) : null;
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return switch (body.toLowerCase(Locale.ROOT)) {
            case "nbsp" -> " ";
            case "amp" -> "&";
            case "lt" -> "<";
            case "gt" -> ">";
            case "quot" -> "\"";
            case "apos" -> "'";
            default -> null;
        };
    }
}
