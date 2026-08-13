package org.dromara.gis.domain.bo;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS通用附件列表查询对象 gis_attachment。
 *
 * @author Liu Hao
 */
@Data
public class GisAttachmentQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 关联业务类型。
     * 可选值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=水利设施，PIPELINE=管网，PIPELINE_NODE=管网节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点，OPERATION_RECORD=运维记录。
     * 不传表示不限制业务类型。
     */
    private String bizType;

    /**
     * 关联业务标识，优先使用业务编码。
     * 需与bizType同时传入才会执行业务归属与数据权限校验。
     * 不传表示不限制业务对象。
     */
    private String bizId;

    /**
     * 附件业务类型。
     * 可选值：MARKER_IMAGE=标注图片，ENTERPRISE_ATTACHMENT=企业附件，
     * DESIGN_DRAWING=设计图纸，ACCEPTANCE_REPORT=验收报告，SITE_IMAGE=现场图片，
     * DETECTION_VIDEO=检测视频，DETECTION_IMAGE=检测图片，DETECTION_REPORT=检测报告，
     * EXTERNAL_FILE=对外文件，OTHER=其他附件。
     * 不传表示不限制附件类型。
     */
    private String attachmentType;

    /**
     * 创建时间范围-开始，闭区间。
     * 格式yyyy-MM-dd HH:mm:ss，不传表示不限制开始时间。
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime beginCreateTime;

    /**
     * 创建时间范围-结束，闭区间。
     * 格式yyyy-MM-dd HH:mm:ss，不传表示不限制结束时间。
     */
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime endCreateTime;
}
