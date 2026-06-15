package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisPopupConfig;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS弹窗配置视图对象 gis_popup_config
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisPopupConfig.class)
public class GisPopupConfigVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 配置ID
     */
    @ExcelProperty(value = "配置ID")
    private Long configId;

    /**
     * 父配置ID
     */
    @ExcelProperty(value = "父配置ID")
    private Long parentId;

    /**
     * 树路径
     */
    @ExcelProperty(value = "树路径")
    private String treePath;

    /**
     * 配置编码
     */
    @ExcelProperty(value = "配置编码")
    private String configCode;

    /**
     * 配置名称
     */
    @ExcelProperty(value = "配置名称")
    private String configName;

    /**
     * 适用要素类型
     */
    @ExcelProperty(value = "适用要素类型")
    private String featureType;

    /**
     * 展示类型
     */
    @ExcelProperty(value = "展示类型")
    private String displayType;

    /**
     * 数据来源类型
     */
    @ExcelProperty(value = "数据来源类型")
    private String dataSource;

    /**
     * 数据键
     */
    @ExcelProperty(value = "数据键")
    private String dataKey;

    /**
     * 懒加载接口
     */
    @ExcelProperty(value = "懒加载接口")
    private String lazyUrl;

    /**
     * 是否默认显示
     */
    @ExcelProperty(value = "是否默认显示")
    private String defaultVisible;

    /**
     * 排序
     */
    @ExcelProperty(value = "排序")
    private Integer sortOrder;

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

    /**
     * 子配置
     */
    private List<GisPopupConfigVo> children;
}
