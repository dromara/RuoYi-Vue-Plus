package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 水利设施及关联设备详情视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisHydraulicFacilityDetailVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 水利设施基础信息。 */
    private GisHydraulicFacilityVo facility;

    /** 关联泵站设备及最新指标。 */
    private List<GisHydraulicFacilityDeviceVo> pumps = List.of();

    /** 关联电柜设备及最新指标。 */
    private List<GisHydraulicFacilityDeviceVo> electricCabinets = List.of();

    /** 关联视频设备及最新指标。 */
    private List<GisHydraulicFacilityDeviceVo> videos = List.of();

    /** 关联节制闸设备及最新指标。 */
    private List<GisHydraulicFacilityDeviceVo> gates = List.of();
}
