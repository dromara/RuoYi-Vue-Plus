package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdBo;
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
}
