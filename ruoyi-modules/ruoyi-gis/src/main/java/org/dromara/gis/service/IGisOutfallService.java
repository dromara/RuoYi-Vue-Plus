package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallVo;

import java.util.Collection;
import java.util.List;

/**
 * 排口信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisOutfallService {

    /**
     * 查询排口信息。
     *
     * @param outfallId 排口ID
     * @return 排口信息
     */
    GisOutfallVo queryById(Long outfallId);

    /**
     * 分页查询排口信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排口信息分页列表
     */
    PageResult<GisOutfallVo> queryPageList(GisOutfallBo bo, PageQuery pageQuery);

    /**
     * 查询排口信息列表。
     *
     * @param bo 查询条件
     * @return 排口信息列表
     */
    List<GisOutfallVo> queryList(GisOutfallBo bo);

    /**
     * 新增排口信息。
     *
     * @param bo 排口信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisOutfallBo bo);

    /**
     * 导入排口信息，按排口编号匹配后更新或新增。
     *
     * @param bo 排口信息
     * @return 是否保存成功
     */
    Boolean importByBo(GisOutfallBo bo);

    /**
     * 修改排口信息。
     *
     * @param bo 排口信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisOutfallBo bo);

    /**
     * 修改排口状态。
     *
     * @param outfallId 排口ID
     * @param status    状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long outfallId, String status);

    /**
     * 校验并批量删除排口信息。
     *
     * @param ids     排口ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 分析排口上游排水户拓扑。
     * outfallId 与 outfallCode 同时传入时优先使用 outfallId，ID 查询不到时不回退按编号查询。
     *
     * @param outfallId   排口ID，可为空
     * @param outfallCode 排口编号，仅在未传 outfallId 时使用
     * @return 排口上游排水户拓扑分析结果
     */
    GisOutfallDrainageUserAnalysisVo analyzeDrainageUsers(Long outfallId, String outfallCode);

    /**
     * 按排水户ID查询直接关联的排口列表，不限制所属对象类型。
     *
     * @param enterpriseId 排水户ID
     * @return 排口列表，按排口编号、排口ID升序
     */
    List<GisOutfallVo> listByDrainageUser(Long enterpriseId);
}
