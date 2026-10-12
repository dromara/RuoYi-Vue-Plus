package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 报警提示窗-预警记录关联对象 gis_warning_popup_record。
 *
 * <p>承载「提示窗本轮触发过哪些预警记录」：一轮提示窗（{@code popup_id}）对应本轮触发/升级/刷新的
 * 一条或多条预警记录（{@code warning_id}）。唯一键 {@code (popup_id, warning_id)} 保证同一条记录
 * 在同一提示窗下只挂一次。</p>
 *
 * <p>刻意用中间表而不是在 {@code gis_warning_record} 上加 {@code popup_id}：
 * 一条记录只会属于一个提示窗，但一轮提示窗会被多条记录触发，中间表能同时承载「关联类型」
 * 与「触发顺序」，且不必改动预警记录表——记录表是既有核心表，加列会影响所有写入路径。</p>
 *
 * <p>本表<b>不做逻辑删除</b>：不设 {@code del_flag}，删除一律物理 {@code DELETE}。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_warning_popup_record")
public class GisWarningPopupRecord extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 关联ID。 */
    @TableId(value = "link_id")
    private Long linkId;
    /** 提示窗ID。 */
    private Long popupId;
    /** 预警记录ID。 */
    private Long warningId;
    /** 关联类型，取 {@code GisWarningPopupLinkTypeEnum}。 */
    private String linkType;
    /** 该条预警的触发时刻，用于按触发顺序展示。 */
    private LocalDateTime triggerTime;
}
