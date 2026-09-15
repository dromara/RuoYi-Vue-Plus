package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisWaterQualityWarningParamBo;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;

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
     * 分页查询参数列表。
     *
     * <p>与其余管理页一致走服务端分页，避免参数条数增长后整表铺到前端。</p>
     *
     * @param bo 查询条件，仅使用 {@code metricCode}
     * @param pageQuery 分页参数
     * @return 分页结果，含出厂默认值与「是否已改」标记
     */
    PageResult<GisWaterQualityWarningParamVo> queryPageList(GisWaterQualityWarningParamBo bo,
                                                            PageQuery pageQuery);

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
