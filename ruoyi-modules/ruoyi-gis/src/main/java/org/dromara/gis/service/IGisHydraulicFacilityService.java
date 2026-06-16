package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;

import java.util.Collection;
import java.util.List;

/**
 * 河道水利设施Service接口。
 *
 * @author Liu Hao
 */
public interface IGisHydraulicFacilityService {

    /**
     * 查询河道水利设施。
     *
     * @param facilityId 水利设施ID
     * @return 河道水利设施
     */
    GisHydraulicFacilityVo queryById(Long facilityId);

    /**
     * 分页查询河道水利设施列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 河道水利设施分页列表
     */
    PageResult<GisHydraulicFacilityVo> queryPageList(GisHydraulicFacilityBo bo, PageQuery pageQuery);

    /**
     * 查询河道水利设施列表。
     *
     * @param bo 查询条件
     * @return 河道水利设施列表
     */
    List<GisHydraulicFacilityVo> queryList(GisHydraulicFacilityBo bo);

    /**
     * 新增河道水利设施。
     *
     * @param bo 河道水利设施
     * @return 是否新增成功
     */
    Boolean insertByBo(GisHydraulicFacilityBo bo);

    /**
     * 修改河道水利设施。
     *
     * @param bo 河道水利设施
     * @return 是否修改成功
     */
    Boolean updateByBo(GisHydraulicFacilityBo bo);

    /**
     * 修改河道水利设施状态。
     *
     * @param facilityId 水利设施ID
     * @param status     状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long facilityId, String status);

    /**
     * 校验并批量删除河道水利设施。
     *
     * @param ids     水利设施ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
