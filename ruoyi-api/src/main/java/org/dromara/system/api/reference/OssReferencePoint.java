package org.dromara.system.api.reference;

/**
 * OSS 引用点声明。
 *
 * <p>描述「某业务表通过哪个列引用 {@code sys_oss.oss_id}」，是判定某 ossId 是否被业务引用的唯一依据。
 * 表名 / 列名均为模块内声明的常量，不来自外部输入。</p>
 *
 * <p>注意：{@code sys_oss.ext1} 中的 {@code refType} / {@code refId} 属于声明式弱绑定，
 * 可能在上传后残留，<b>不参与</b>引用判定。</p>
 *
 * @param code         引用点编码，全局唯一，如 {@code gis_attachment.oss_id}
 * @param label        引用点展示名，如「GIS通用附件」
 * @param table        引用 ossId 的业务表名
 * @param ossColumn    引用 ossId 的列名
 * @param deleteColumn 逻辑删除标志列名；物理删除表传 {@code null}
 * @param labelColumn  引用记录的可读标识列名，用于生成来源摘要；无摘要能力时传 {@code null}
 * @author Liu Hao
 */
public record OssReferencePoint(
    String code,
    String label,
    String table,
    String ossColumn,
    String deleteColumn,
    String labelColumn
) {

    /**
     * 逻辑删除列的「未删除」取值。
     */
    public static final String ACTIVE_DELETE_VALUE = "0";

    /**
     * 规范化引用点声明，必填项为空时直接失败，避免把错误的引用点带进反向查询。
     */
    public OssReferencePoint {
        code = requireText(code, "code");
        label = requireText(label, "label");
        table = requireText(table, "table");
        ossColumn = requireText(ossColumn, "ossColumn");
        deleteColumn = normalizeOptional(deleteColumn);
        labelColumn = normalizeOptional(labelColumn);
    }

    /**
     * 引用表是否为逻辑删除语义。
     *
     * @return true 表示需要额外过滤删除标志列
     */
    public boolean logicallyDeleted() {
        return deleteColumn != null;
    }

    /**
     * 是否具备生成来源摘要的能力。
     *
     * @return true 表示可通过 {@code labelColumn} 解析引用记录摘要
     */
    public boolean labelled() {
        return labelColumn != null;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("OSS引用点缺少必填字段: " + field);
        }
        return value.trim();
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
