package org.dromara.gis.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * GIS 模块配置类。
 *
 * @author Liu Hao
 */
@Configuration
public class GisConfig {

    /**
     * 配置 RestTemplate 用于 GeoServer REST API 调用。
     */
    @Bean
    public RestTemplate restTemplate() {
        return new RestTemplate();
    }
}