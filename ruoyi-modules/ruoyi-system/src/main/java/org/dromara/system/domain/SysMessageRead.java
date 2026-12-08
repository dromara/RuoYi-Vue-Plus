package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 消息接收记录，保存用户的阅读状态
 *
 * @author AprilWind
 */
@Data
@TableName("sys_message_read")
public class SysMessageRead implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 接收记录ID
     */
    @TableId
    private Long id;

    /**
     * 消息ID
     */
    private Long messageId;

    /**
     * 接收用户ID
     */
    private Long userId;

    /**
     * 消息分类，与消息记录一致
     */
    private String category;

    /**
     * 阅读状态，0未读，1已读
     */
    private Integer readStatus;

    /**
     * 首次阅读时间，未读时为空
     */
    private LocalDateTime readTime;

    /**
     * 消息创建时间，用于消息盒子排序
     */
    private LocalDateTime createTime;
}
