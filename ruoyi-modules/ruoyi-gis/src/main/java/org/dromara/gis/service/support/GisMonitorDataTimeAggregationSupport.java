package org.dromara.gis.service.support;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * GIS监测数据时间粒度聚合辅助类。
 *
 * @author Liu Hao
 */
public final class GisMonitorDataTimeAggregationSupport {

    /**
     * 普通整数或小数格式。
     */
    private static final Pattern NUMBER_PATTERN = Pattern.compile("^-?[0-9]+([.][0-9]+)?$");

    private GisMonitorDataTimeAggregationSupport() {
    }

    /**
     * 按指定时间粒度聚合历史监测数据。
     *
     * @param records 历史监测数据
     * @param type    时间粒度
     * @return 聚合后的历史监测数据
     */
    public static List<GisMonitorDataHistoryVo> aggregate(
        List<GisMonitorDataHistoryVo> records,
        GisMonitorDataTimeTypeEnum type) {
        if (records == null || records.isEmpty()) {
            return List.of();
        }
        Map<AggregationKey, AggregationBucket> buckets = new LinkedHashMap<>();
        for (GisMonitorDataHistoryVo record : records) {
            Double value = parseMetricValue(record);
            if (value == null || record.getCollectTime() == null || StringUtils.isBlank(record.getMetricCode())) {
                continue;
            }
            LocalDateTime bucketTime = bucketTime(record.getCollectTime(), type);
            AggregationKey key = new AggregationKey(record.getDeviceId(), record.getMetricCode(), bucketTime);
            buckets.computeIfAbsent(key, item -> new AggregationBucket()).add(record, value, bucketTime);
        }
        return buckets.values().stream()
            .map(AggregationBucket::toVo)
            .sorted(Comparator.comparing(GisMonitorDataHistoryVo::getCollectTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(GisMonitorDataHistoryVo::getMetricCode, Comparator.nullsLast(String::compareTo)))
            .toList();
    }

    /**
     * 对聚合结果执行内存分页。
     *
     * @param records   聚合结果
     * @param pageQuery 分页参数
     * @return 分页结果
     */
    public static PageResult<GisMonitorDataHistoryVo> page(List<GisMonitorDataHistoryVo> records, PageQuery pageQuery) {
        List<GisMonitorDataHistoryVo> safeRecords = records == null ? List.of() : records;
        PageQuery query = pageQuery == null ? new PageQuery() : pageQuery;
        int fromIndex = Math.min(query.getFirstNum(), safeRecords.size());
        long size = query.build().getSize();
        int pageSize = size > Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.toIntExact(size);
        int toIndex = Math.min(fromIndex + pageSize, safeRecords.size());
        return PageResult.build(safeRecords.subList(fromIndex, toIndex), safeRecords.size());
    }

    /**
     * 按指标编码取最近时间桶聚合值。
     *
     * @param records 聚合结果
     * @return 指标编码到最近聚合值的映射
     */
    public static Map<String, GisMonitorDataHistoryVo> latestByMetricCode(List<GisMonitorDataHistoryVo> records) {
        Map<String, GisMonitorDataHistoryVo> result = new LinkedHashMap<>();
        if (records == null || records.isEmpty()) {
            return result;
        }
        records.stream()
            .filter(item -> StringUtils.isNotBlank(item.getMetricCode()))
            .forEach(item -> result.putIfAbsent(item.getMetricCode(), item));
        return result;
    }

    /**
     * 判断指标值是否为普通整数或小数。
     *
     * @param metricValue 指标值
     * @return true 表示数值型指标值
     */
    public static boolean isNumericMetricValue(String metricValue) {
        return StringUtils.isNotBlank(metricValue) && NUMBER_PATTERN.matcher(metricValue.trim()).matches();
    }

    /**
     * 规整数值型指标值为最多保留两位小数。
     *
     * @param metricValue 指标值
     * @return 规整后的指标值，空值或非数值原样返回
     */
    public static String formatMetricValue(String metricValue) {
        if (StringUtils.isBlank(metricValue)) {
            return metricValue;
        }
        try {
            return new BigDecimal(metricValue.trim())
                .setScale(2, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString();
        } catch (NumberFormatException ex) {
            return metricValue;
        }
    }

    /**
     * 解析数值型指标值。
     *
     * @param record 历史监测数据
     * @return 数值，非数值返回 null
     */
    private static Double parseMetricValue(GisMonitorDataHistoryVo record) {
        if (record == null || StringUtils.isBlank(record.getMetricValue())) {
            return null;
        }
        String metricValue = record.getMetricValue().trim();
        if (!isNumericMetricValue(metricValue)) {
            return null;
        }
        try {
            return Double.parseDouble(metricValue);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 计算聚合时间桶。
     *
     * @param collectTime 采集时间
     * @param type        时间粒度
     * @return 时间桶
     */
    private static LocalDateTime bucketTime(LocalDateTime collectTime, GisMonitorDataTimeTypeEnum type) {
        if (type == GisMonitorDataTimeTypeEnum.DAY) {
            return collectTime.toLocalDate().atStartOfDay();
        }
        return collectTime.truncatedTo(ChronoUnit.HOURS);
    }

    /**
     * 聚合键。
     *
     * @param deviceId    设备ID
     * @param metricCode  指标编码
     * @param collectTime 聚合时间桶
     */
    private record AggregationKey(Long deviceId, String metricCode, LocalDateTime collectTime) {
    }

    /**
     * 聚合桶。
     */
    private static final class AggregationBucket {

        /**
         * 指标值求和。
         */
        private double sum;

        /**
         * 指标值数量。
         */
        private int count;

        /**
         * 组内最新记录。
         */
        private GisMonitorDataHistoryVo latest;

        /**
         * 聚合时间桶。
         */
        private LocalDateTime bucketTime;

        /**
         * 添加历史记录。
         *
         * @param record     历史监测数据
         * @param value      指标数值
         * @param bucketTime 聚合时间桶
         */
        private void add(GisMonitorDataHistoryVo record, double value, LocalDateTime bucketTime) {
            this.sum += value;
            this.count++;
            this.bucketTime = bucketTime;
            if (latest == null || compareRecordTime(record, latest) > 0) {
                latest = record;
            }
        }

        /**
         * 转换为聚合响应对象。
         *
         * @return 聚合后的历史监测数据
         */
        private GisMonitorDataHistoryVo toVo() {
            GisMonitorDataHistoryVo item = new GisMonitorDataHistoryVo();
            item.setHistoryId(latest.getHistoryId());
            item.setDeviceId(latest.getDeviceId());
            item.setDeptId(latest.getDeptId());
            item.setEnterpriseId(latest.getEnterpriseId());
            item.setTargetType(latest.getTargetType());
            item.setTargetId(latest.getTargetId());
            item.setTargetCode(latest.getTargetCode());
            item.setTargetName(latest.getTargetName());
            item.setMetricCode(latest.getMetricCode());
            item.setMetricName(latest.getMetricName());
            item.setMetricValue(formatAverage());
            item.setMetricUnit(latest.getMetricUnit());
            item.setCollectTime(bucketTime);
            item.setDataStatus(latest.getDataStatus());
            item.setSourceType(latest.getSourceType());
            item.setRemark(latest.getRemark());
            return item;
        }

        /**
         * 格式化平均值。
         *
         * @return 平均值文本
         */
        private String formatAverage() {
            String formatted = String.format(Locale.ROOT, "%.6f", sum / count);
            return formatMetricValue(formatted);
        }

        /**
         * 比较两条记录的新旧。
         *
         * @param left  左侧记录
         * @param right 右侧记录
         * @return 正数表示左侧更新
         */
        private int compareRecordTime(GisMonitorDataHistoryVo left, GisMonitorDataHistoryVo right) {
            int timeCompare = Comparator.comparing(GisMonitorDataHistoryVo::getCollectTime, Comparator.nullsFirst(LocalDateTime::compareTo))
                .compare(left, right);
            if (timeCompare != 0) {
                return timeCompare;
            }
            return Comparator.comparing(GisMonitorDataHistoryVo::getHistoryId, Comparator.nullsFirst(Long::compareTo))
                .compare(left, right);
        }
    }
}
