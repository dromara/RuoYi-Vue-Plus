package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS企业资料归档对象 gis_enterprise_archive
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_enterprise_archive")
public class GisEnterpriseArchive extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 归档ID
     */
    @TableId(value = "archive_id")
    private Long archiveId;

    /**
     * 所属组织/园区ID
     */
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 关联对象类型
     */
    private String targetType;

    /**
     * 关联对象ID
     */
    private Long targetId;

    /**
     * 归档目录类型
     */
    private String archiveCategory;

    /**
     * 资料名称
     */
    private String archiveName;

    /**
     * OSS文件ID
     */
    private Long ossId;

    /**
     * 版本号
     */
    private Integer versionNo;

    /**
     * 可见范围
     */
    private String visibleScope;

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
