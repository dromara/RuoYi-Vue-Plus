package org.dromara.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * OSS 引用来源视图对象。
 *
 * <p>描述某个 ossId 被哪些业务引用点使用，用于文件管理的「引用来源」展示与删除拒绝提示。</p>
 *
 * @author Liu Hao
 */
@Data
public class OssReferenceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 引用点编码，如 gis_attachment.oss_id。
     */
    private String pointCode;

    /**
     * 引用点展示名，如「GIS通用附件」。
     */
    private String pointLabel;

    /**
     * 该引用点下的引用条数。
     */
    private Long count;

    /**
     * 引用记录摘要（可读标识，限量）。仅查询单个文件来源时填充。
     */
    private List<String> samples;

}
