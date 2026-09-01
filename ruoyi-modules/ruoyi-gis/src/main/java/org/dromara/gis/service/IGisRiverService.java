package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisRiver;
import org.dromara.gis.domain.bo.GisRiverBo;
import org.dromara.gis.domain.vo.GisRiverVo;

import java.util.Collection;
import java.util.List;

/**
 * 河道基础信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisRiverService {

    /**
     * 查询河道基础信息。
     *
     * @param riverId 河道ID
     * @return 河道基础信息
     */
    GisRiverVo queryById(Long riverId);

    /**
     * 分页查询河道基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 河道基础信息分页列表
     */
    PageResult<GisRiverVo> queryPageList(GisRiverBo bo, PageQuery pageQuery);

    /**
     * 查询河道基础信息列表。
     *
     * @param bo 查询条件
     * @return 河道基础信息列表
     */
    List<GisRiverVo> queryList(GisRiverBo bo);

    /**
     * 新增河道基础信息。
     *
     * @param bo 河道基础信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisRiverBo bo);

    /**
     * 修改河道基础信息。
     *
     * @param bo 河道基础信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisRiverBo bo);

    /**
     * 修改河道状态。
     *
     * @param riverId 河道ID
     * @param status  状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long riverId, String status);

    /**
     * 校验并批量删除河道基础信息。
     *
     * @param ids     河道ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * SHP 导入河道批量入库。
     * <p>名称已存在的记录跳过（不覆盖），自动填充当前园区部门与正常状态，
     * 编码为空时自动生成。</p>
     *
     * @param rivers 河道实体列表（解析器产出）
     * @return 实际插入条数
     */
    int importShpRivers(List<GisRiver> rivers);
}
