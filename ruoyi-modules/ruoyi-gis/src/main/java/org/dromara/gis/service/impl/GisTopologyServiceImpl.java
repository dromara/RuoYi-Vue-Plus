package org.dromara.gis.service.impl;

import org.dromara.gis.domain.vo.GisTopologyResultVo;
import org.dromara.gis.service.IGisTopologyService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * GIS轻量拓扑查询Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
public class GisTopologyServiceImpl implements IGisTopologyService {

    /**
     * 查询指定业务对象拓扑关系。
     *
     * @param bizType 业务对象类型
     * @param bizId   业务对象ID
     * @return 拓扑查询结果
     */
    @Override
    public GisTopologyResultVo queryTopology(String bizType, Long bizId) {
        GisTopologyResultVo result = new GisTopologyResultVo();
        result.setBizType(bizType);
        result.setBizId(bizId);
        result.setGroups(List.of());
        result.setTotal(0L);
        return result;
    }
}
