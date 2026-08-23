package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceControlAction;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.service.query.GisDeviceControlActionScope;

import java.util.List;

/**
 * GIS设备控制动作配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceControlActionMapper extends BaseMapperPlus<GisDeviceControlAction, GisDeviceControlActionVo> {

    /**
     * 查询指定动作编码的启用候选配置。
     *
     * @param actionCode 动作编码
     * @param scope 设备解析作用域
     * @return 候选配置
     */
    default List<GisDeviceControlActionVo> selectEnabledCandidates(String actionCode, GisDeviceControlActionScope scope) {
        if (StringUtils.isBlank(actionCode) || scope == null) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisDeviceControlAction.class)
            .eq(GisDeviceControlAction::getActionCode, actionCode)
            .eq(GisDeviceControlAction::getStatus, "0")
            .orderByDesc(GisDeviceControlAction::getPriority)
            .orderByAsc(GisDeviceControlAction::getActionConfigId));
    }
}
