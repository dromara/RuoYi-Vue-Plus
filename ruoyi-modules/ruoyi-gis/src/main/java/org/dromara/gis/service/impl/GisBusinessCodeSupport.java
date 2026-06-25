package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.system.api.BusinessCodeService;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * GIS业务编码辅助工具。
 *
 * @author Liu Hao
 */
final class GisBusinessCodeSupport {

    /**
     * 正式取号遇到历史占用编码时的最大重试次数。
     */
    private static final int MAX_GENERATE_ATTEMPTS = 20;

    private GisBusinessCodeSupport() {
    }

    /**
     * 当编码为空或等于当前预览值时按业务类型正式生成编码。
     *
     * @param code                当前编码
     * @param businessCodeService 业务编码服务
     * @param bizType             GIS业务类型
     * @param generatedCodeExists 生成编码是否已被占用
     * @return 原编码或生成后的编码
     */
    static String generateWhenBlank(String code, BusinessCodeService businessCodeService, GisMapBizTypeEnum bizType,
                                    Predicate<String> generatedCodeExists) {
        String businessType = bizType.getLayerCode();
        if (StringUtils.isBlank(code)) {
            return generateAvailableCode(businessCodeService, businessType, generatedCodeExists);
        }
        String previewCode = businessCodeService.previewCode(businessType, Map.of());
        if (StringUtils.isNotBlank(previewCode) && code.equals(previewCode)) {
            return generateAvailableCode(businessCodeService, businessType, generatedCodeExists);
        }
        return code;
    }

    /**
     * 正式生成一个未被历史业务数据占用的编码。
     *
     * @param businessCodeService 业务编码服务
     * @param businessType        业务类型
     * @param generatedCodeExists 生成编码是否已被占用
     * @return 可用编码，未配置规则时可能为空
     */
    private static String generateAvailableCode(BusinessCodeService businessCodeService, String businessType,
                                                Predicate<String> generatedCodeExists) {
        for (int i = 0; i < MAX_GENERATE_ATTEMPTS; i++) {
            String generatedCode = businessCodeService.generateCode(businessType, Map.of());
            if (StringUtils.isBlank(generatedCode) || !generatedCodeExists.test(generatedCode)) {
                return generatedCode;
            }
        }
        throw new ServiceException("业务编码已存在，请稍后重试");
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
