package org.dromara.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * OSS 引用计数行。
 *
 * <p>反向查询的聚合结果：某个 ossId 在某个引用点下的引用条数。</p>
 *
 * @author Liu Hao
 */
@Data
public class OssReferenceCountVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 引用点编码。
     */
    private String pointCode;

    /**
     * OSS 对象主键。
     */
    private Long ossId;

    /**
     * 引用条数。
     */
    private Long refCount;

}
