package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;

/**
 * GIS设备接入配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceAccessConfigMapper extends BaseMapperPlus<GisDeviceAccessConfig, GisDeviceAccessConfigVo> {

    /**
     * 判断配置编号是否存在。
     *
     * @param configCode 配置编号
     * @param excludeId 排除的配置ID
     * @return true 表示存在
     */
    default boolean existsByConfigCode(String configCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisDeviceAccessConfig.class)
            .eq(GisDeviceAccessConfig::getConfigCode, configCode)
            .ne(excludeId != null, GisDeviceAccessConfig::getConfigId, excludeId));
    }
}
