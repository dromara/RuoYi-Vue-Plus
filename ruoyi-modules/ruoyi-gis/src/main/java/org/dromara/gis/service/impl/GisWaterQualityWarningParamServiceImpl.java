package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.domain.GisWaterQualityWarningParam;
import org.dromara.gis.domain.bo.GisWaterQualityWarningParamBo;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisWaterQualityWarningParamVo;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.mapper.GisWaterQualityWarningParamMapper;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.dromara.gis.service.cache.GisWaterQualityParamCacheService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 水质报警规则算法参数Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisWaterQualityWarningParamServiceImpl implements IGisWaterQualityWarningParamService {

    /** 全局作用域取值。 */
    private static final String GLOBAL_SCOPE = "*";

    /** 整数型值类型。 */
    private static final String TYPE_INT = "INT";

    private final GisWaterQualityWarningParamMapper paramMapper;
    private final GisWaterQualityParamCacheService cacheService;

    @Override
    public GisWaterQualityAlgorithmParams effectiveParams() {
        return cacheService.selectEffectiveParams();
    }

    @Override
    public PageResult<GisWaterQualityWarningParamVo> queryPageList(GisWaterQualityWarningParamBo bo,
                                                                   PageQuery pageQuery) {
        Map<String, Double> defaults = GisWaterQualityAlgorithmParams.defaultValues();
        IPage<GisWaterQualityWarningParam> page = paramMapper.selectPage(pageQuery.build(), buildWrapper(bo));
        List<GisWaterQualityWarningParamVo> records = new ArrayList<>(page.getRecords().size());
        for (GisWaterQualityWarningParam param : page.getRecords()) {
            records.add(toVo(param, defaults));
        }
        return PageResult.build(records, page.getTotal());
    }

    /**
     * 构建列表查询条件。
     *
     * <p>排序必须显式给出且能唯一定序：分页语句若没有确定的排序，数据库可以任意返回
     * 同一批行的不同切分，翻页会出现记录重复或漏读。这里的顺序刻意与
     * {@link GisWaterQualityWarningParamMapper#selectAllParams()} 保持一致，
     * 让分页前后看到的相对次序不变（{@code *} 全局参数排在最前）。</p>
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<GisWaterQualityWarningParam> buildWrapper(GisWaterQualityWarningParamBo bo) {
        String metricCode = bo == null ? null : bo.getMetricCode();
        return Wrappers.lambdaQuery(GisWaterQualityWarningParam.class)
            .eq(StringUtils.isNotBlank(metricCode), GisWaterQualityWarningParam::getMetricCode, metricCode)
            .orderByAsc(GisWaterQualityWarningParam::getMetricCode)
            .orderByAsc(GisWaterQualityWarningParam::getParamId);
    }

    @Override
    public boolean updateParam(GisWaterQualityWarningParamBo bo) {
        if (bo == null || bo.getParamId() == null) {
            throw new ServiceException("参数ID不能为空");
        }
        GisWaterQualityWarningParam current = paramMapper.selectById(bo.getParamId());
        if (current == null) {
            throw new ServiceException("参数不存在");
        }
        double parsed = validate(bo.getParamValue(), current.getParamKey());
        validateCrossField(current, parsed);

        GisWaterQualityWarningParam update = new GisWaterQualityWarningParam();
        update.setParamId(current.getParamId());
        update.setParamValue(StringUtils.trim(bo.getParamValue()));
        update.setRemark(StringUtils.isNotBlank(bo.getRemark()) ? bo.getRemark() : current.getRemark());
        boolean updated = paramMapper.updateById(update) > 0;
        if (updated) {
            cacheService.clearAll();
            log.info("水质报警算法参数已更新：{} {} -> {}", current.getParamKey(), current.getParamValue(),
                update.getParamValue());
        }
        return updated;
    }

    @Override
    public boolean resetToDefault(Long paramId) {
        if (paramId == null) {
            throw new ServiceException("参数ID不能为空");
        }
        GisWaterQualityWarningParam current = paramMapper.selectById(paramId);
        if (current == null) {
            throw new ServiceException("参数不存在");
        }
        String key = composeKey(current);
        Double defaultValue = GisWaterQualityAlgorithmParams.defaultValues().get(key);
        if (defaultValue == null) {
            throw new ServiceException("参数未声明出厂默认值：" + key);
        }
        GisWaterQualityWarningParamBo bo = new GisWaterQualityWarningParamBo();
        bo.setParamId(paramId);
        bo.setParamValue(formatDefault(defaultValue, current.getValueType()));
        return updateParam(bo);
    }

    /**
     * 转换视图对象并回填默认值与「是否已改」。
     *
     * @param param 参数记录
     * @param defaults 出厂默认值
     * @return 视图对象
     */
    private GisWaterQualityWarningParamVo toVo(GisWaterQualityWarningParam param, Map<String, Double> defaults) {
        GisWaterQualityWarningParamVo vo = new GisWaterQualityWarningParamVo();
        vo.setParamId(param.getParamId());
        vo.setMetricCode(param.getMetricCode());
        vo.setMetricName(metricName(param.getMetricCode()));
        vo.setParamKey(param.getParamKey());
        vo.setParamName(param.getParamName());
        vo.setParamValue(param.getParamValue());
        vo.setValueType(param.getValueType());
        vo.setRemark(param.getRemark());
        Double defaultValue = defaults.get(composeKey(param));
        vo.setDefaultValue(defaultValue);
        Double current = parseQuietly(param.getParamValue());
        vo.setCustomized(defaultValue != null && current != null
            && Double.compare(defaultValue, current) != 0);
        return vo;
    }

    /**
     * 取指标展示名。
     *
     * @param metricCode 指标编码
     * @return 展示名
     */
    private String metricName(String metricCode) {
        if (GLOBAL_SCOPE.equals(metricCode)) {
            return "全局";
        }
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        return metric == null ? metricCode : metric.getInfo();
    }

    /**
     * 组合参数键。
     *
     * @param param 参数记录
     * @return 组合键
     */
    private String composeKey(GisWaterQualityWarningParam param) {
        return GLOBAL_SCOPE.equals(param.getMetricCode())
            ? param.getParamKey()
            : GisWaterQualityAlgorithmParams.metricKey(param.getMetricCode(), param.getParamKey());
    }

    /**
     * 校验参数取值。
     *
     * @param raw 原始取值
     * @param paramKey 参数键，用于报错信息
     * @return 解析后的数值
     */
    private double validate(String raw, String paramKey) {
        if (StringUtils.isBlank(raw)) {
            throw new ServiceException("参数值不能为空");
        }
        double parsed;
        try {
            parsed = Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            throw new ServiceException("参数值必须是数值：" + raw);
        }
        if (!Double.isFinite(parsed)) {
            throw new ServiceException("参数值必须是有限数值：" + raw);
        }
        if (parsed <= 0D) {
            throw new ServiceException("参数值必须大于 0：" + paramKey + " = " + raw);
        }
        return parsed;
    }

    /**
     * 跨字段校验。
     *
     * <p>连续性上下界写反（下界大于上界）会让「任何间隔都不同段」，整套报警静默失效且没有任何报错，
     * 是最难排查的一类配置事故，因此在写入时直接拦住。</p>
     *
     * @param current 当前记录
     * @param parsed 新取值
     */
    private void validateCrossField(GisWaterQualityWarningParam current, double parsed) {
        if (!GLOBAL_SCOPE.equals(current.getMetricCode())) {
            return;
        }
        if (GisWaterQualityAlgorithmParams.KEY_CONTINUITY_MIN_MINUTES.equals(current.getParamKey())) {
            ensureAgainstSibling(current, GisWaterQualityAlgorithmParams.KEY_CONTINUITY_MAX_MINUTES,
                parsed, true, "时间连续性下界不能大于上界");
        } else if (GisWaterQualityAlgorithmParams.KEY_CONTINUITY_MAX_MINUTES.equals(current.getParamKey())) {
            ensureAgainstSibling(current, GisWaterQualityAlgorithmParams.KEY_CONTINUITY_MIN_MINUTES,
                parsed, false, "时间连续性上界不能小于下界");
        } else if (GisWaterQualityAlgorithmParams.KEY_DEVICE_ABNORMAL_SILENCE_MINUTES.equals(current.getParamKey())
            && parsed > GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES) {
            throw new ServiceException("设备异常静默窗口不能超过评估上下文窗口 "
                + GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES
                + " 分钟：窗口比上下文还长时，开启窗口的设备异常点落在加载范围之外，静默状态会丢失");
        }
    }

    /**
     * 与同作用域下的兄弟参数比较。
     *
     * @param current 当前记录
     * @param siblingKey 兄弟参数键
     * @param parsed 新取值
     * @param greaterThanSibling 新取值是否必须大于兄弟参数
     * @param message 报错信息
     */
    private void ensureAgainstSibling(GisWaterQualityWarningParam current, String siblingKey,
                                      double parsed, boolean greaterThanSibling, String message) {
        GisWaterQualityWarningParam sibling = paramMapper.selectByKey(current.getMetricCode(), siblingKey);
        if (sibling == null) {
            return;
        }
        Double siblingValue = parseQuietly(sibling.getParamValue());
        if (siblingValue == null) {
            return;
        }
        boolean violated = greaterThanSibling
            ? parsed > siblingValue
            : parsed < siblingValue;
        if (violated) {
            throw new ServiceException(message + "（" + siblingKey + " = " + sibling.getParamValue() + "）");
        }
    }

    /**
     * 静默解析数值。
     *
     * @param raw 原始取值
     * @return 数值；无法解析时返回null
     */
    private Double parseQuietly(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        try {
            return Double.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 按值类型格式化默认值。
     *
     * @param value 默认值
     * @param valueType 值类型
     * @return 格式化后的字符串
     */
    private String formatDefault(Double value, String valueType) {
        if (TYPE_INT.equals(valueType)) {
            return String.valueOf((long) Math.round(value));
        }
        return String.valueOf(value);
    }
}
