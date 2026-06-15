package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisEnterpriseArchive;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS企业资料归档视图对象 gis_enterprise_archive
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisEnterpriseArchive.class)
public class GisEnterpriseArchiveVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 归档ID
     */
    @ExcelProperty(value = "归档ID")
    private Long archiveId;

    /**
     * 所属组织/园区ID
     */
    @ExcelProperty(value = "所属组织/园区ID")
    private Long deptId;

    /**
     * 所属企业ID
     */
    @ExcelProperty(value = "所属企业ID")
    private Long enterpriseId;

    /**
     * 关联对象类型
     */
    @ExcelProperty(value = "关联对象类型")
    private String targetType;

    /**
     * 关联对象ID
     */
    @ExcelProperty(value = "关联对象ID")
    private Long targetId;

    /**
     * 归档目录类型
     */
    @ExcelProperty(value = "归档目录类型")
    private String archiveCategory;

    /**
     * 资料名称
     */
    @ExcelProperty(value = "资料名称")
    private String archiveName;

    /**
     * OSS文件ID
     */
    @ExcelProperty(value = "OSS文件ID")
    private Long ossId;

    /**
     * 版本号
     */
    @ExcelProperty(value = "版本号")
    private Integer versionNo;

    /**
     * 可见范围
     */
    @ExcelProperty(value = "可见范围")
    private String visibleScope;

    /**
     * 状态
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 创建部门
     */
    private Long createDept;

    /**
     * 创建者
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新者
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

}
