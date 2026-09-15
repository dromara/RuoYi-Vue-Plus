package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWaterQualityWarningParam;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;

import java.util.List;

/**
 * 水质报警规则算法参数Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWaterQualityWarningParamMapper
    extends BaseMapperPlus<GisWaterQualityWarningParam, GisWaterQualityWarningParamVo> {

    /**
     * 查询全部参数。
     *
     * <p>用 {@code selectList} 而非 {@code selectVoList}：本表不参与部门数据权限，
     * 而算法参数是全局口径，不同园区的设备应当用同一套标定值。</p>
     *
     * @return 参数列表
     */
    default List<GisWaterQualityWarningParam> selectAllParams() {
        return selectList(Wrappers.lambdaQuery(GisWaterQualityWarningParam.class)
            .orderByAsc(GisWaterQualityWarningParam::getMetricCode)
            .orderByAsc(GisWaterQualityWarningParam::getParamId));
    }

    /**
     * 按参数键查询。
     *
     * @param metricCode 指标编码，{@code *} 表示全局
     * @param paramKey 参数键
     * @return 参数记录；不存在时返回null
     */
    default GisWaterQualityWarningParam selectByKey(String metricCode, String paramKey) {
        return selectOne(Wrappers.lambdaQuery(GisWaterQualityWarningParam.class)
            .eq(GisWaterQualityWarningParam::getMetricCode, metricCode)
            .eq(GisWaterQualityWarningParam::getParamKey, paramKey)
            .last("limit 1"));
    }
}
