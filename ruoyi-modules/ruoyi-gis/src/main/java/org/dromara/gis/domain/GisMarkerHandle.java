package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS标注处理记录对象 gis_marker_handle
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_marker_handle")
public class GisMarkerHandle extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 处理记录ID
     */
    @TableId(value = "handle_id")
    private Long handleId;

    /**
     * 标注ID
     */
    private Long markerId;

    /**
     * 处理后状态
     */
    private String handleStatus;

    /**
     * 处理内容
     */
    private String handleContent;

    /**
     * 处理结果
     */
    private String handleResult;

    /**
     * 处理时间
     */
    private LocalDateTime handleTime;

    /**
     * 处理人ID
     */
    private Long handlerId;

    /**
     * 处理人名称
     */
    private String handlerName;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

}
