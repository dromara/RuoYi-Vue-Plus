package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMarkerBo;
import org.dromara.gis.domain.bo.GisMarkerProcessRecordBo;
import org.dromara.gis.domain.vo.GisMarkerProcessRecordVo;
import org.dromara.gis.domain.vo.GisMarkerVo;

import java.util.Collection;
import java.util.List;

/**
 * GIS用户标注点Service接口。
 *
 * @author Liu Hao
 */
public interface IGisMarkerService {

    /**
     * 查询GIS用户标注点。
     *
     * @param markerId 标注点ID
     * @return GIS用户标注点
     */
    GisMarkerVo queryById(Long markerId);

    /**
     * 分页查询GIS用户标注点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS用户标注点分页列表
     */
    PageResult<GisMarkerVo> queryPageList(GisMarkerBo bo, PageQuery pageQuery);

    /**
     * 查询GIS用户标注点列表。
     *
     * @param bo 查询条件
     * @return GIS用户标注点列表
     */
    List<GisMarkerVo> queryList(GisMarkerBo bo);

    /**
     * 新增GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否新增成功
     */
    Boolean insertByBo(GisMarkerBo bo);

    /**
     * 修改GIS用户标注点。
     *
     * @param bo GIS用户标注点
     * @return 是否修改成功
     */
    Boolean updateByBo(GisMarkerBo bo);

    /**
     * 修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long markerId, String processStatus);

    /**
     * 查询标注点处理记录列表。
     *
     * @param markerId 标注点ID
     * @return 标注点处理记录列表
     */
    List<GisMarkerProcessRecordVo> queryProcessRecords(Long markerId);

    /**
     * 新增标注点处理记录并同步标注处理状态。
     *
     * @param bo 标注处理记录
     * @return 是否新增成功
     */
    Boolean insertProcessRecord(GisMarkerProcessRecordBo bo);

    /**
     * 直接修改GIS用户标注点处理状态。
     *
     * @param markerId      标注点ID
     * @param processStatus 处理状态
     * @return 是否修改成功
     */
    Boolean updateStatusDirect(Long markerId, String processStatus);

    /**
     * 校验并批量删除GIS用户标注点。
     *
     * @param ids     标注点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
