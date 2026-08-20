package org.dromara.gis.service;

import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;

import java.util.Collection;

/**
 * GIS检测记录Service接口。
 *
 * @author Liu Hao
 */
public interface IGisInspectionRecordService {

    /**
     * 查询检测记录详情并校验关联对象访问权限。
     *
     * @param inspectionId 检测记录ID
     * @return 检测记录
     */
    GisInspectionRecordVo queryById(Long inspectionId);

    /**
     * 按关联对象查询唯一检测记录。
     *
     * @param bizType 关联对象类型
     * @param bizId   关联对象ID
     * @return 检测记录，不存在时返回空
     */
    GisInspectionRecordVo queryByBiz(String bizType, Long bizId);

    /** 新增检测记录。 */
    Boolean insertByBo(GisInspectionRecordBo bo);

    /** 修改检测记录。 */
    Boolean updateByBo(GisInspectionRecordBo bo);

    /** 删除检测记录。 */
    Boolean deleteByIds(Collection<Long> ids);

    /** 按关联对象逻辑删除检测记录。 */
    Boolean deleteByBiz(String bizType, Collection<Long> bizIds);
}
