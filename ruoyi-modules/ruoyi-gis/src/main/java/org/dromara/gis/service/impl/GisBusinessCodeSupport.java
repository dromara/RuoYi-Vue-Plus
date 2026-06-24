package org.dromara.gis.service.impl;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.system.api.BusinessCodeService;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;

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

    /**
     * 回收已删除业务对象的编码。
     *
     * @param records             已删除业务对象
     * @param codeGetter          编码读取函数
     * @param businessCodeService 业务编码服务
     * @param bizType             GIS业务类型
     * @param <T>                 业务对象类型
     */
    static <T> void recycleDeletedCodes(Collection<T> records, Function<T, String> codeGetter,
                                        BusinessCodeService businessCodeService, GisMapBizTypeEnum bizType) {
        if (records == null || records.isEmpty()) {
            return;
        }
        records.stream()
            .map(codeGetter)
            .filter(StringUtils::isNotBlank)
            .forEach(code -> businessCodeService.recycleCode(bizType.getLayerCode(), code));
    }
}
