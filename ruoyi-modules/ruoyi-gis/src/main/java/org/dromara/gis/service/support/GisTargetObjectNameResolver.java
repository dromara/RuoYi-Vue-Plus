package org.dromara.gis.service.support;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.service.DictService;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisRiverMapper;
import org.springframework.stereotype.Service;

import java.util.function.Function;

/**
 * GIS 所属对象名称解析服务。
 * <p>
 * 供 Excel 导入等场景使用：根据“所属对象类型”字典标签决定按哪张业务表查询，
 * 再按对象名称精确匹配（去除首尾空白、全库匹配）得到所属对象ID。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisTargetObjectNameResolver {

    /**
     * 所属对象类型字典。
     */
    public static final String TARGET_TYPE_DICT = "gis_outfall_target_type";

    private final DictService dictService;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisRiverMapper riverMapper;

    /**
     * 按所属对象类型标签和对象名称解析所属对象ID。
     *
     * @param targetTypeLabel 所属对象类型字典标签，如“企业”“公建”“小区”“河道”
     * @param targetName      所属对象名称
     * @return 所属对象ID
     */
    public Long resolveId(String targetTypeLabel, String targetName) {
        if (StringUtils.isBlank(targetTypeLabel) || StringUtils.isBlank(targetName)) {
            return null;
        }
        String typeLabel = targetTypeLabel.trim();
        String name = targetName.trim();
        String targetType = dictService.getDictValue(TARGET_TYPE_DICT, typeLabel, DictService.SEPARATOR);
        if (!GisOutfallTargetTypeEnum.isValid(targetType)) {
            return null;
        }
        Long id = switch (targetType) {
            case "COMPANY", "PUBLIC", "RESIDENTIAL" ->
                idOf(enterpriseMapper.selectByEnterpriseNameAndType(name, targetType), GisEnterprise::getEnterpriseId);
            case "RIVER" -> idOf(riverMapper.selectByRiverName(name), GisRiver::getRiverId);
            default -> null;
        };
        return id;
    }

    /**
     * 提取业务对象主键。
     *
     * @param record   业务对象
     * @param idGetter 主键提取函数
     * @param <T>     业务对象类型
     * @return 主键，未找到时返回 {@code null}
     */
    private static <T> Long idOf(T record, Function<T, Long> idGetter) {
        return record == null ? null : idGetter.apply(record);
    }
}
