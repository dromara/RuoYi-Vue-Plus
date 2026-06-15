package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisTopologyEdgeBo;
import org.dromara.gis.domain.vo.GisTopologyDetailVo;
import org.dromara.gis.domain.vo.GisTopologyEdgeVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS上下游拓扑边 服务层
 *
 * @author Liu Hao
 */
public interface IGisTopologyEdgeService {

    /**
     * 查询拓扑边。
     *
     * @param edgeId 拓扑边ID
     * @return 拓扑边
     */
    GisTopologyEdgeVo queryById(Long edgeId);

    /**
     * 分页查询拓扑边列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 拓扑边分页列表
     */
    PageResult<GisTopologyEdgeVo> queryPageList(GisTopologyEdgeBo bo, PageQuery pageQuery);

    /**
     * 查询拓扑边列表。
     *
     * @param bo 查询条件
     * @return 拓扑边列表
     */
    List<GisTopologyEdgeVo> queryList(GisTopologyEdgeBo bo);

    /**
     * 查询弹窗上下游拓扑详情。
     *
     * @param featureType 要素类型
     * @param businessId 业务ID
     * @return 上下游拓扑详情
     */
    GisTopologyDetailVo queryPopupTopology(String featureType, Long businessId);

    /**
     * 新增拓扑边。
     *
     * @param bo 拓扑边
     * @return true 新增成功，false 新增失败
     */
    Boolean insertByBo(GisTopologyEdgeBo bo);

    /**
     * 修改拓扑边。
     *
     * @param bo 拓扑边
     * @return true 修改成功，false 修改失败
     */
    Boolean updateByBo(GisTopologyEdgeBo bo);

    /**
     * 校验并批量删除拓扑边。
     *
     * @param ids 待删除的拓扑边ID集合
     * @param isValid 是否进行有效性校验
     * @return true 删除成功，false 删除失败
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
