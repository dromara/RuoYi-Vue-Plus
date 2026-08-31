package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;

import java.util.Collection;
import java.util.List;

/**
 * 排水节点Service接口。
 *
 * @author Liu Hao
 */
public interface IGisPipelineNodeService {

    /**
     * 查询排水节点。
     *
     * @param nodeId 排水节点ID
     * @return 排水节点
     */
    GisPipelineNodeVo queryById(Long nodeId);

    /**
     * 分页查询排水节点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排水节点分页列表
     */
    PageResult<GisPipelineNodeVo> queryPageList(GisPipelineNodeBo bo, PageQuery pageQuery);

    /**
     * 查询排水节点列表。
     *
     * @param bo 查询条件
     * @return 排水节点列表
     */
    List<GisPipelineNodeVo> queryList(GisPipelineNodeBo bo);

    /**
     * 新增排水节点。
     *
     * @param bo 排水节点
     * @return 是否新增成功
     */
    Boolean insertByBo(GisPipelineNodeBo bo);

    /**
     * 修改排水节点。
     *
     * @param bo 排水节点
     * @return 是否修改成功
     */
    Boolean updateByBo(GisPipelineNodeBo bo);

    /**
     * 修改排水节点状态。
     *
     * @param nodeId 排水节点ID
     * @param status 状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long nodeId, String status);

    /**
     * 校验并批量删除排水节点。
     *
     * @param ids     排水节点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 导入单条管线节点Excel行。
     *
     * @param bo 管线节点Excel行
     * @return 是否导入成功
     */
    Boolean importExcelRow(PipelineNodeExcelBo bo);

    /**
     * 批量导入管线节点Excel行。
     *
     * @param rows 管线节点Excel行列表
     * @return 是否导入成功
     */
    Boolean importExcelRows(List<PipelineNodeExcelBo> rows);

    /**
     * SHP 导入管点批量入库。
     * <p>编码已存在的记录跳过（不覆盖），自动填充当前园区部门与正常状态。</p>
     *
     * @param nodes 管点实体列表（解析器产出）
     * @return 实际插入条数
     */
    int importShpNodes(List<GisPipelineNode> nodes);
}
