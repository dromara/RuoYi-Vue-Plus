package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS轻量拓扑边关系Service接口。
 *
 * @author Liu Hao
 */
public interface IGisTopologyEdgeService {

    /**
     * 查询GIS轻量拓扑边关系。
     *
     * @param edgeId 拓扑边ID
     * @return GIS轻量拓扑边关系
     */
    GisTopologyEdgeVo queryById(Long edgeId);

    /**
     * 分页查询GIS轻量拓扑边关系列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS轻量拓扑边关系分页列表
     */
    PageResult<GisTopologyEdgeVo> queryPageList(GisTopologyEdgeBo bo, PageQuery pageQuery);

    /**
     * 查询GIS轻量拓扑边关系列表。
     *
     * @param bo 查询条件
     * @return GIS轻量拓扑边关系列表
     */
    List<GisTopologyEdgeVo> queryList(GisTopologyEdgeBo bo);

    /**
     * 新增GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 是否新增成功
     */
    Boolean insertByBo(GisTopologyEdgeBo bo);

    /**
     * 修改GIS轻量拓扑边关系。
     *
     * @param bo GIS轻量拓扑边关系
     * @return 是否修改成功
     */
    Boolean updateByBo(GisTopologyEdgeBo bo);

    /**
     * 修改GIS轻量拓扑边关系状态。
     *
     * @param edgeId 拓扑边ID
     * @param status 状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long edgeId, String status);

    /**
     * 校验并批量删除GIS轻量拓扑边关系。
     *
     * @param ids     拓扑边ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
