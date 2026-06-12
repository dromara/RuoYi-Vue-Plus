package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisEnterpriseArchive;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS企业资料归档业务对象 gis_enterprise_archive
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterpriseArchive.class, reverseConvertGenerate = false)
public class GisEnterpriseArchiveBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 归档ID
     */
    @NotNull(message = "归档ID不能为空", groups = { EditGroup.class })
    private Long archiveId;

    /**
     * 所属组织/园区ID
     */
    @NotNull(message = "所属组织/园区不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long deptId;

    /**
     * 所属企业ID
     */
    @NotNull(message = "所属企业不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long enterpriseId;

    /**
     * 关联对象类型
     */
    @NotBlank(message = "关联对象类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String targetType;

    /**
     * 关联对象ID
     */
    private Long targetId;

    /**
     * 归档目录类型
     */
    @NotBlank(message = "归档目录类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String archiveCategory;

    /**
     * 资料名称
     */
    @NotBlank(message = "资料名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String archiveName;

    /**
     * OSS文件ID
     */
    @NotNull(message = "OSS文件不能为空", groups = { AddGroup.class, EditGroup.class })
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
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 查询参数
     */
    private Map<String, Object> params = new HashMap<>();

}
