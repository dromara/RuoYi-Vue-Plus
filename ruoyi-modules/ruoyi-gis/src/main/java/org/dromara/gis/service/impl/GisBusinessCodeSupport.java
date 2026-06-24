package org.dromara.gis.service.impl;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.system.api.BusinessCodeService;

import java.util.Map;

/**
 * GIS业务编码辅助工具。
 *
 * @author Liu Hao
 */
final class GisBusinessCodeSupport {

    private GisBusinessCodeSupport() {
    }

    /**
     * 当编码为空时按业务类型生成编码。
     *
     * @param code                当前编码
     * @param businessCodeService 业务编码服务
     * @param bizType             GIS业务类型
     * @return 原编码或生成后的编码
     */
    static String generateWhenBlank(String code, BusinessCodeService businessCodeService, GisMapBizTypeEnum bizType) {
        if (StringUtils.isNotBlank(code)) {
            return code;
        }
        return businessCodeService.generateCode(bizType.getLayerCode(), Map.of());
    }
}
