package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdManualCalcBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdSampleBo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdManualCalcResultVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdSampleVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdVo;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 水质自适应阈值Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWaterQualityThresholdService {

    /**
     * 取可用于报警判定的当前有效阈值。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @return 阈值记录；不存在或派生状态不是「已产出」时返回null
     */
    GisWaterQualityThreshold getUsableThreshold(Long deviceId, String metricCode);

    /**
     * 重算到期的阈值。
     *
     * <p>只处理「尚无阈值」或「已到 {@code next_calc_time}」的 (设备, 指标) 组合，
     * 因此本方法可以被高频调用而不会破坏「30 天内保持固定」的约束。</p>
     *
     * @param now 当前时刻
     * @param limit 单轮最多重算的组合数
     * @return 实际重算的组合数
     */
    int refreshDueThresholds(LocalDateTime now, int limit);

    /**
     * 按主键查询阈值详情。
     *
     * <p>走 {@code selectVoById} → {@code selectById}，因此<b>带部门数据权限</b>：
     * 跨园区的 ID 会被查空，与列表页的可见范围一致。</p>
     *
     * @param thresholdId 阈值ID
     * @return 阈值详情；不存在或不在数据权限范围内时返回null
     */
    GisWaterQualityThresholdVo queryById(Long thresholdId);

    /**
     * 分页查询阈值。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    PageResult<GisWaterQualityThresholdVo> queryPageList(GisWaterQualityThresholdBo bo, PageQuery pageQuery);

    /**
     * 查询阈值列表。
     *
     * @param bo 查询条件
     * @return 阈值列表
     */
    List<GisWaterQualityThresholdVo> queryList(GisWaterQualityThresholdBo bo);

    /**
     * 按用户指定的日期范围手动复算阈值。
     *
     * <p>与自动计算共用同一套算法与落库链路，差别只在窗口来源与计算方式标记。
     * 手动计算同样受日期跨度与设备数量上限约束，超限直接拒绝。</p>
     *
     * @param bo 手动计算入参
     * @return 计算摘要
     */
    GisWaterQualityThresholdManualCalcResultVo manualCalculate(GisWaterQualityThresholdManualCalcBo bo);

    /**
     * 分页查询某阈值记录的样本明细。
     *
     * <p>先按部门数据权限校验阈值可见性，再查明细；不可见的阈值不会返回任何样本。</p>
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 样本明细分页结果
     */
    PageResult<GisWaterQualityThresholdSampleVo> querySamplePageList(GisWaterQualityThresholdSampleBo bo,
                                                                     PageQuery pageQuery);
}
