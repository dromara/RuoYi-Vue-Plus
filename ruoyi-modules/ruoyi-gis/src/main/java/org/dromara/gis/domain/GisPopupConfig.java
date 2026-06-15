package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS弹窗配置对象 gis_popup_config
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_popup_config")
public class GisPopupConfig extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 配置ID
     */
    @TableId(value = "config_id")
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
    private String configCode;

    /**
     * 配置名称
     */
    private String configName;

    /**
     * 适用要素类型
     */
    private String featureType;

    /**
     * 展示类型
     */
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
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;
}
