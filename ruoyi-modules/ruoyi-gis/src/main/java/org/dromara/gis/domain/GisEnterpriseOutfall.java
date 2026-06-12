package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * GIS企业排口对象 gis_enterprise_outfall
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_enterprise_outfall")
public class GisEnterpriseOutfall extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID
     */
    @TableId(value = "outfall_id")
    private Long outfallId;

    /**
     * 所属组织/园区ID
     */
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 排口编号
     */
    private String outfallCode;

    /**
     * 排口名称
     */
    private String outfallName;

    /**
     * 排口类型
     */
    private String outfallType;

    /**
     * 排放类型
     */
    private String dischargeType;

    /**
     * 排放去向
     */
    private String dischargeDirection;

    /**
     * 接入河道ID
     */
    private Long riverId;

    /**
     * 经度
     */
    private BigDecimal longitude;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    private String coordinateSystem;

    /**
     * 管径
     */
    private BigDecimal pipeDiameter;

    /**
     * 管底高程
     */
    private BigDecimal pipeBottomElevation;

    /**
     * 建设时间
     */
    private LocalDate buildTime;

    /**
     * 运维单位
     */
    private String operationUnit;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系电话
     */
    private String contactPhone;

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
