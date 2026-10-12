package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisWaterQualityThresholdSample;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdSampleVo;

import java.util.List;

/**
 * 水质自适应阈值样本明细Mapper接口。
 *
 * <p>明细按 {@code threshold_id} 随阈值记录一起覆盖，删除一律物理删除：
 * 本表无 {@code del_flag}，逻辑删除会与唯一键冲突并让明细越积越多。</p>
 *
 * @author Liu Hao
 */
@Mapper
public interface GisWaterQualityThresholdSampleMapper
    extends BaseMapperPlus<GisWaterQualityThresholdSample, GisWaterQualityThresholdSampleVo> {

    /**
     * 物理删除某阈值记录下的全部样本明细。
     *
     * @param thresholdId 阈值记录ID
     * @return 删除行数
     */
    default int deleteByThresholdId(Long thresholdId) {
        if (thresholdId == null) {
            return 0;
        }
        return delete(Wrappers.lambdaQuery(GisWaterQualityThresholdSample.class)
            .eq(GisWaterQualityThresholdSample::getThresholdId, thresholdId));
    }

    /**
     * 查询某阈值记录下的全部样本明细，按采样时刻升序。
     *
     * @param thresholdId 阈值记录ID
     * @return 明细列表，不存在时返回空列表
     */
    default List<GisWaterQualityThresholdSample> selectByThresholdId(Long thresholdId) {
        if (thresholdId == null) {
            return List.of();
        }
        return selectList(Wrappers.lambdaQuery(GisWaterQualityThresholdSample.class)
            .eq(GisWaterQualityThresholdSample::getThresholdId, thresholdId)
            .orderByAsc(GisWaterQualityThresholdSample::getSampleTime)
            .orderByAsc(GisWaterQualityThresholdSample::getSampleId));
    }
}
