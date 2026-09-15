package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisWaterQualityWarningParamBo;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;

import java.util.List;

/**
 * 水质报警规则算法参数Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWaterQualityWarningParamService {

    /**
     * 取生效的算法参数，供评估与阈值派生读取。
     *
     * @return 参数对象
     */
    GisWaterQualityAlgorithmParams effectiveParams();

    /**
     * 查询参数列表。
     *
     * @param metricCode 指标编码筛选，{@code *} 表示全局；为空时返回全部
     * @return 参数列表，含出厂默认值与「是否已改」标记
     */
    List<GisWaterQualityWarningParamVo> queryList(String metricCode);

    /**
     * 修改参数值。
     *
     * <p>改完立即清理缓存，不需要重启；下一次评估或阈值重算即按新值执行。</p>
     *
     * @param bo 参数修改对象
     * @return 是否修改成功
     */
    boolean updateParam(GisWaterQualityWarningParamBo bo);

    /**
     * 把参数恢复为出厂默认值。
     *
     * @param paramId 参数ID
     * @return 是否恢复成功
     */
    boolean resetToDefault(Long paramId);
}
