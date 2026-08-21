package org.dromara.gis.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.tdengine.core.BaseTaosServiceImpl;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * GIS历史监测数据TDengine通用服务适配。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@DS("tdengine")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class GisMonitorDataHistoryTaosService
    extends BaseTaosServiceImpl<GisMonitorDataHistoryTaosMapper, GisMonitorDataHistoryTaos> {

    /** GIS批量写入上限，适配公共模块严格大于批次判断。 */
    private static final int GIS_BATCH_LIMIT = 999;

    /**
     * 按设备指标子表批量写入历史数据。
     *
     * @param rows Taos历史实体
     */
    public int insertBatch(List<GisMonitorDataHistoryTaos> rows) {
        return super.insertBatch(rows, GIS_BATCH_LIMIT);
    }

    /**
     * 初始化历史数据库和超级表。
     */
    public void initialize() {
        GisMonitorDataHistoryTaos model = new GisMonitorDataHistoryTaos();
        model.setDatabaseName("gis");
        model.setStableName("gis_monitor_history");
        createSTable(model);
        log.info("GIS历史监测数据TDengine通用服务初始化完成");
    }
}
