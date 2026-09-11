package org.dromara.system.reference;

import org.dromara.system.api.reference.OssReferencePoint;

import java.util.List;
import java.util.StringJoiner;

/**
 * OSS 引用反向查询 SQL 构造器。
 *
 * <p>把引用点注册表拼装成可直接追加到查询条件中的「引用存在 / 不存在」片段。所有表名、列名均来自
 * {@link OssReferencePoint} 中声明的常量，不接收外部输入，因此不存在 SQL 注入风险。</p>
 *
 * @author Liu Hao
 */
public final class OssReferenceSqlBuilder {

    /**
     * 工具类不允许实例化。
     */
    private OssReferenceSqlBuilder() {
    }

    /**
     * 构造「被任一引用点引用」的条件片段。
     *
     * @param points          引用点列表
     * @param ossIdExpression 被比较的 ossId 表达式，如 {@code sys_oss.oss_id}
     * @return 条件片段；引用点为空时返回 null
     */
    public static String referencedCondition(List<OssReferencePoint> points, String ossIdExpression) {
        return build(points, ossIdExpression, " OR ", (point, index, expression) ->
            "EXISTS (" + subQuery(point, index, expression) + ")");
    }

    /**
     * 构造「未被任何引用点引用」的条件片段。
     *
     * @param points          引用点列表
     * @param ossIdExpression 被比较的 ossId 表达式，如 {@code sys_oss.oss_id}
     * @return 条件片段；引用点为空时返回 null
     */
    public static String unreferencedCondition(List<OssReferencePoint> points, String ossIdExpression) {
        return build(points, ossIdExpression, " AND ", (point, index, expression) ->
            "NOT EXISTS (" + subQuery(point, index, expression) + ")");
    }

    /**
     * 引用点对应的子查询别名。
     *
     * @param index 引用点在注册表中的序号
     * @return 别名
     */
    public static String alias(int index) {
        return "oss_ref_" + index;
    }

    private static String build(List<OssReferencePoint> points, String ossIdExpression,
                                String separator, ConditionBuilder conditionBuilder) {
        if (points == null || points.isEmpty()) {
            return null;
        }
        StringJoiner joiner = new StringJoiner(separator, "(", ")");
        for (int index = 0; index < points.size(); index++) {
            joiner.add(conditionBuilder.build(points.get(index), index, ossIdExpression));
        }
        return joiner.toString();
    }

    private static String subQuery(OssReferencePoint point, int index, String ossIdExpression) {
        String alias = alias(index);
        StringBuilder sql = new StringBuilder("SELECT 1 FROM ")
            .append(point.table()).append(' ').append(alias)
            .append(" WHERE ").append(alias).append('.').append(point.ossColumn())
            .append(" = ").append(ossIdExpression);
        if (point.logicallyDeleted()) {
            sql.append(" AND ").append(alias).append('.').append(point.deleteColumn())
                .append(" = '").append(OssReferencePoint.ACTIVE_DELETE_VALUE).append('\'');
        }
        return sql.toString();
    }

    /**
     * 单个引用点的条件片段构造回调。
     */
    @FunctionalInterface
    private interface ConditionBuilder {

        /**
         * 构造条件片段。
         *
         * @param point           引用点
         * @param index           引用点序号
         * @param ossIdExpression 被比较的 ossId 表达式
         * @return 条件片段
         */
        String build(OssReferencePoint point, int index, String ossIdExpression);
    }
}
