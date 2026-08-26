package org.dromara.gis.domain.vo;

import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;

import java.io.Serial;
import java.io.Serializable;

/**
 * 排口拓扑分析等场景的精简排水户视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisEnterpriseBriefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 排水户ID。 */
    private Long enterpriseId;

    /** 排水户编号。 */
    private String enterpriseCode;

    /** 排水户名称。 */
    private String enterpriseName;

    /** 排水户类型。 */
    private String enterpriseType;

    /** 所属园区ID（部门ID）。 */
    private Long deptId;

    /** 所属园区名称。 */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    private String deptName;

    /** 坐标系。 */
    private String coordinateSystem;

    /** 排水户边界JSON。 */
    private String boundaryJson;

    /** 纬度。 */
    private Double latitude;

    /** 经度。 */
    private Double longitude;

    /** 排水户地址。 */
    private String address;

    /**
     * 从完整排水户对象构建精简响应。
     *
     * @param enterprise 完整排水户对象
     * @return 精简排水户对象，排水户为空时返回空
     */
    public static GisEnterpriseBriefVo from(GisEnterpriseVo enterprise) {
        if (enterprise == null) {
            return null;
        }
        GisEnterpriseBriefVo brief = new GisEnterpriseBriefVo();
        brief.setEnterpriseId(enterprise.getEnterpriseId());
        brief.setEnterpriseCode(enterprise.getEnterpriseCode());
        brief.setEnterpriseName(enterprise.getEnterpriseName());
        brief.setEnterpriseType(enterprise.getEnterpriseType());
        brief.setDeptId(enterprise.getDeptId());
        brief.setDeptName(enterprise.getDeptName());
        brief.setCoordinateSystem(enterprise.getCoordinateSystem());
        brief.setBoundaryJson(enterprise.getBoundaryJson());
        brief.setLatitude(enterprise.getLatitude());
        brief.setLongitude(enterprise.getLongitude());
        brief.setAddress(enterprise.getAddress());
        return brief;
    }
}
