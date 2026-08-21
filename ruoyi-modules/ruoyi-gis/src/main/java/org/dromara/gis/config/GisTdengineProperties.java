package org.dromara.gis.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * GIS TDengine历史数据路由配置。
 *
 * @author Liu Hao
 */
@Data
@Component
@ConfigurationProperties(prefix = "gis.tdengine")
public class GisTdengineProperties {

    /** 数据库名称。 */
    private String database = "gis";
    /** 历史数据超级表名称。 */
    private String stableName = "gis_monitor_history";
    /** 是否从TDengine读取历史数据。 */
    private boolean readEnabled;
}
