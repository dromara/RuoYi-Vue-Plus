package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警处置状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningStatusEnum {

    /**
     * 待处置。
     */
    PENDING("PENDING", "待处置"),

    /**
     * 处理中。
     */
    PROCESSING("PROCESSING", "处理中"),

    /**
     * 已处置。
     */
    PROCESSED("PROCESSED", "已处置"),

    /**
     * 已关闭。
     */
    CLOSED("CLOSED", "已关闭"),

    /**
     * 误报。
     */
    FALSE_POSITIVE("FALSE_POSITIVE", "误报"),

    /**
     * 自动恢复（终态）。
     *
     * <p>由水质规则评估引擎在恢复条件满足时自动流转，<b>不是人工处置动作</b>，
     * 因此不写 {@code gis_warning_process_record}。</p>
     *
     * <p>刻意不复用 {@link #CLOSED}：{@code CLOSED} 是人工关闭的结果，混用会让处置轨迹失真、
     * 且可能触发 {@code GisWarningRecordServiceImpl} 中按 {@code CLOSED} 分支的联动逻辑。
     * 本取值不在 {@code GisWarningRecordMapper} 硬编码的未闭环集合
     * {@code ('PENDING','PROCESSING','PROCESSED')} 之内，因此不需要修改任何既有查询。</p>
     */
    AUTO_RECOVERED("AUTO_RECOVERED", "自动恢复"),

    /**
     * 已过期（终态）。
     *
     * <p>由水质规则评估引擎在<b>跨过重置周期边界</b>时，把上一周期尚未闭环的记录统一流转到本状态。
     * 它是<b>系统时间行为</b>，与人工处置无关，因此不写 {@code gis_warning_process_record}。</p>
     *
     * <p><b>为什么不复用 {@code CLOSED}</b>：三种关单来源必须可辨——人工关闭是 {@code CLOSED}、
     * 引擎判定恢复是 {@code AUTO_RECOVERED}、系统周期重置是本状态。复用会让运维只能靠
     * {@code close_time} 是否恰为边界时刻去猜，属脆弱的隐性知识。</p>
     *
     * <p><b>终态语义</b>：一旦置上，后续任何评估都不得再改动该记录。该约束由写入侧兜底
     * （{@code closeWarning} / {@code refreshOpenWarning} 写库前校验记录状态），
     * 而不仅仅依赖上游清空状态行的未闭环指针。</p>
     *
     * <p>本取值不在 {@code GisWarningRecordMapper} 硬编码的未闭环集合
     * {@code ('PENDING','PROCESSING','PROCESSED')} 之内，因此列表默认筛选、看板未处置统计与
     * 单条操作的状态白名单都不需要修改。</p>
     */
    EXPIRED("EXPIRED", "已过期");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
