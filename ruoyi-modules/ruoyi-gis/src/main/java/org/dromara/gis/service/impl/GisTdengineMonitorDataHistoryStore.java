package org.dromara.gis.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaosTable;
import org.dromara.gis.domain.vo.GisDashboardChartItemVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper;
import org.dromara.gis.service.GisMonitorDataHistoryStore;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * TDengine历史监测数据存储实现。
 *
 * @author Liu Hao
 */
@Service
@DS("tdengine")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
@Order(0)
public class GisTdengineMonitorDataHistoryStore implements GisMonitorDataHistoryStore, ApplicationRunner {

    private final GisMonitorDataHistoryTaosMapper historyMapper;
    private final GisMonitorDataHistoryTaosService taosService;
    private volatile boolean stableReady;

    /**
     * 创建TDengine历史数据存储。
     *
     * @param historyMapper TDengine历史数据Mapper
     * @param taosService TDengine通用历史数据服务
     */
    public GisTdengineMonitorDataHistoryStore(
        GisMonitorDataHistoryTaosMapper historyMapper,
        GisMonitorDataHistoryTaosService taosService) {
        this.historyMapper = historyMapper;
        this.taosService = taosService;
    }

    /**
     * 按TDengine实体携带的子表名称分组批量写入。
     *
     * @param rows TDengine历史数据实体
     */
    public void insertBatch(List<GisMonitorDataHistoryTaos> rows) {
        taosService.insertBatch(rows);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryHistory(
        GisMonitorDataHistoryBo bo, List<String> deviceCodes, int offset, Integer limit) {
        normalizeTimeParams(bo);
        return historyMapper.selectHistory(bo, deviceCodes, offset, limit);
    }

    @Override
    public long countHistory(GisMonitorDataHistoryBo bo, List<String> deviceCodes) {
        normalizeTimeParams(bo);
        return historyMapper.countHistory(bo, deviceCodes);
    }

    /**
     * 将查询条件params中的字符串时间归一化为{@link LocalDateTime}。
     *
     * <p>后台列表的时间范围以{@code params[beginTime]}/{@code params[endTime]}字符串形式传入，
     * 而TDengine时间TypeHandler要求参数为LocalDateTime，字符串会导致ClassCastException。</p>
     *
     * @param bo 查询条件，空安全
     */
    private void normalizeTimeParams(GisMonitorDataHistoryBo bo) {
        if (bo == null || bo.getParams() == null) {
            return;
        }
        Map<String, Object> params = bo.getParams();
        for (String key : List.of("beginTime", "endTime")) {
            Object value = params.get(key);
            if (value instanceof String text && !text.isBlank()) {
                params.put(key, LocalDateTime.parse(text.trim(), TIME_PARAM_FORMATTER));
            }
        }
    }

    /** params时间参数格式。 */
    private static final DateTimeFormatter TIME_PARAM_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Override
    public List<GisMonitorDataHistoryVo> queryDeviceHistory(String deviceCode, String metricCode, String type,
                                                             LocalDateTime beginTime, LocalDateTime endTime,
                                                             int offset, int limit) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return List.of();
        }
        return historyMapper.selectDeviceHistory(deviceCode, metricCode, beginTime, endTime, offset, limit);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryBucket(String deviceCode, String metricCode,
                                                       LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank() || metricCode == null || metricCode.isBlank()) {
            return List.of();
        }
        return historyMapper.selectBucket(deviceCode, metricCode, beginTime, endTime);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryDeviceAverage(String deviceCode, String metricCode, String type,
                                                              LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank()) return List.of();
        return historyMapper.selectDeviceAverage(deviceCode, metricCode, type, beginTime, endTime);
    }

    @Override
    public long countDeviceHistory(String deviceCode, String metricCode, LocalDateTime beginTime, LocalDateTime endTime) {
        if (deviceCode == null || deviceCode.isBlank()) return 0L;
        return historyMapper.countDeviceHistory(deviceCode, metricCode, beginTime, endTime);
    }

    @Override
    public Double sumMetricValue(String metricCode, GisDashboardQueryBo query) {
        return historyMapper.sumMetricValue(metricCode, query);
    }

    @Override
    public Long countExceededToday(GisDashboardQueryBo query) {
        LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
        return historyMapper.countExceeded(today, today.plusDays(1), query);
    }

    @Override
    public List<GisDashboardChartItemVo> selectDrainageRank(GisDashboardQueryBo query) {
        return historyMapper.selectDrainageRank(query);
    }

    @Override
    public List<GisMonitorDataHistoryVo> queryTarget(String targetType, Long targetId) {
        return historyMapper.selectTargetHistory(targetType, targetId);
    }

    @Override
    public void run(ApplicationArguments args) {
        initializeTaosService();
    }

    /** 委托通用Taos服务初始化数据库和超级表。 */
    private synchronized void initializeTaosService() {
        if (stableReady) return;
        taosService.initialize();
        stableReady = true;
    }

    /** 生成安全的子表名称。 */
    public static String childTable(String deviceCode, String metricCode) {
        return GisMonitorDataHistoryTaosTable.childTable(deviceCode, metricCode);
    }

}
