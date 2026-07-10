package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.springframework.web.multipart.MultipartFile;

import java.util.Collection;
import java.util.List;

/**
 * 管网基础信息Service接口。
 *
 * @author Liu Hao
 */
public interface IGisPipelineService {

    /**
     * 查询管网基础信息。
     *
     * @param pipelineId 管网ID
     * @return 管网基础信息
     */
    GisPipelineVo queryById(Long pipelineId);

    /**
     * 分页查询管网基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 管网基础信息分页列表
     */
    PageResult<GisPipelineVo> queryPageList(GisPipelineBo bo, PageQuery pageQuery);

    /**
     * 查询管网基础信息列表。
     *
     * @param bo 查询条件
     * @return 管网基础信息列表
     */
    List<GisPipelineVo> queryList(GisPipelineBo bo);

    /**
     * 新增管网基础信息。
     *
     * @param bo 管网基础信息
     * @return 是否新增成功
     */
    Boolean insertByBo(GisPipelineBo bo);

    /**
     * 修改管网基础信息。
     *
     * @param bo 管网基础信息
     * @return 是否修改成功
     */
    Boolean updateByBo(GisPipelineBo bo);

    /**
     * 修改管网状态。
     *
     * @param pipelineId 管网ID
     * @param status     状态
     * @return 是否修改成功
     */
    Boolean updateStatus(Long pipelineId, String status);

    /**
     * 校验并批量删除管网基础信息。
     *
     * @param ids     管网ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 按管网ID或起终点节点编号查询管网基础信息。
     *
     * @param gisPipelineBo 查询条件
     * @return 管网基础信息
     */
    GisPipelineVo getInfo(GisPipelineBo gisPipelineBo);

    /**
     * 导入官网数据
     *
     * @param file 文件信息
     * @throws Exception 导入异常
     */
    void importExcel(MultipartFile file) throws Exception;
}
