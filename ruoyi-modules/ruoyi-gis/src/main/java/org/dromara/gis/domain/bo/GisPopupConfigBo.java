package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisPopupConfig;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS弹窗配置业务对象 gis_popup_config
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPopupConfig.class, reverseConvertGenerate = false)
public class GisPopupConfigBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 配置ID
     */
    @NotNull(message = "配置ID不能为空", groups = { EditGroup.class })
    private Long configId;

    /**
     * 父配置ID
     */
    private Long parentId;

    /**
     * 树路径
     */
    private String treePath;

    /**
     * 配置编码
     */
    @NotBlank(message = "配置编码不能为空", groups = { AddGroup.class, EditGroup.class })
    private String configCode;

    /**
     * 配置名称
     */
    @NotBlank(message = "配置名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String configName;

    /**
     * 适用要素类型
     */
    private String featureType;

    /**
     * 展示类型
     */
    @NotBlank(message = "展示类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String displayType;

    /**
     * 数据来源类型
     */
    private String dataSource;

    /**
     * 数据键
     */
    private String dataKey;

    /**
     * 懒加载接口
     */
    private String lazyUrl;

    /**
     * 是否默认显示
     */
    private String defaultVisible;

    /**
     * 排序
     */
    private Integer sortOrder;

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
