package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisTopologyResultVo;

/**
 * GIS轻量拓扑查询Service接口。
 *
 * @author Liu Hao
 */
public interface IGisTopologyService {

    /**
     * 查询指定业务对象拓扑关系。
     *
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 拓扑查询结果
     */
    GisTopologyResultVo queryTopology(String bizType, Long bizId);
}
