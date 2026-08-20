package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisInspectionRecord;
import org.dromara.gis.domain.bo.GisInspectionRecordBo;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.vo.GisInspectionRecordVo;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.mapper.GisInspectionRecordMapper;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.gis.service.IGisMapService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * GIS检测记录Service业务层处理。
 *
 * @author Liu Hao
 */
@Service
@RequiredArgsConstructor
public class GisInspectionRecordServiceImpl implements IGisInspectionRecordService {

    private final GisInspectionRecordMapper inspectionRecordMapper;
    private final IGisMapService mapService;

    @Override
    public GisInspectionRecordVo queryById(Long inspectionId) {
        if (inspectionId == null) {
            throw new ServiceException("检测记录ID不能为空");
        }
        GisInspectionRecordVo vo = inspectionRecordMapper.selectVoById(inspectionId);
        if (vo != null) {
            ensureBizTargetExists(vo.getBizType(), vo.getBizId());
        }
        return vo;
    }

    @Override
    public GisInspectionRecordVo queryByBiz(String bizType, Long bizId) {
        validBizTarget(bizType, bizId);
        ensureBizTargetExists(bizType, bizId);
        return inspectionRecordMapper.selectVoOne(Wrappers.lambdaQuery(GisInspectionRecord.class)
            .eq(GisInspectionRecord::getBizType, bizType)
            .eq(GisInspectionRecord::getBizId, bizId));
    }

    @Override
    public Boolean insertByBo(GisInspectionRecordBo bo) {
        validBeforeSave(bo);
        ensureBizTargetExists(bo.getBizType(), bo.getBizId());
        Long count = inspectionRecordMapper.selectCount(Wrappers.lambdaQuery(GisInspectionRecord.class)
            .eq(GisInspectionRecord::getBizType, bo.getBizType())
            .eq(GisInspectionRecord::getBizId, bo.getBizId()));
        if (count != null && count > 0) {
            throw new ServiceException("该对象已存在检测记录，请修改原记录");
        }
        GisInspectionRecord entity = toEntity(bo);
        return inspectionRecordMapper.insert(entity) > 0;
    }

    @Override
    public Boolean updateByBo(GisInspectionRecordBo bo) {
        if (bo == null || bo.getInspectionId() == null) {
            throw new ServiceException("检测记录ID不能为空");
        }
        GisInspectionRecord current = inspectionRecordMapper.selectById(bo.getInspectionId());
        if (current == null) {
            throw new ServiceException("检测记录不存在或无权访问");
        }
        if (StringUtils.isNotBlank(bo.getBizType()) && !StringUtils.equals(current.getBizType(), bo.getBizType())
            || bo.getBizId() != null && !Objects.equals(current.getBizId(), bo.getBizId())) {
            throw new ServiceException("检测记录关联对象不允许修改");
        }
        bo.setBizType(current.getBizType());
        bo.setBizId(current.getBizId());
        validBeforeSave(bo);
        ensureBizTargetExists(current.getBizType(), current.getBizId());
        GisInspectionRecord entity = toEntity(bo);
        return inspectionRecordMapper.updateById(entity) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        List<Long> validIds = ids == null ? List.of() : ids.stream().filter(Objects::nonNull).distinct().toList();
        if (validIds.isEmpty()) {
            throw new ServiceException("检测记录ID不能为空");
        }
        return inspectionRecordMapper.deleteByIds(validIds) > 0;
    }

    @Override
    public Boolean deleteByBiz(String bizType, Collection<Long> bizIds) {
        if (GisInspectionBizTypeEnum.fromCode(bizType).isEmpty() || bizIds == null || bizIds.isEmpty()) {
            return false;
        }
        return inspectionRecordMapper.delete(Wrappers.lambdaUpdate(GisInspectionRecord.class)
            .eq(GisInspectionRecord::getBizType, bizType)
            .in(GisInspectionRecord::getBizId, bizIds)) > 0;
    }

    private void validBeforeSave(GisInspectionRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("检测记录不能为空");
        }
        validBizTarget(bo.getBizType(), bo.getBizId());
        if (GisInspectionBizTypeEnum.PIPELINE_NODE.getCode().equals(bo.getBizType())) {
            clearPipelineFields(bo);
        } else {
            bo.setNodeDefectTypes(null);
        }
        if (bo.getStructuralDefectCount() != null && bo.getStructuralDefectCount() < 0
            || bo.getFunctionalDefectCount() != null && bo.getFunctionalDefectCount() < 0) {
            throw new ServiceException("缺陷数量不能小于0");
        }
    }

    private void clearPipelineFields(GisInspectionRecordBo bo) {
        bo.setStructuralDefectNames(null);
        bo.setStructuralDefectCount(null);
        bo.setStructuralDefectLevel(null);
        bo.setFunctionalDefectNames(null);
        bo.setFunctionalDefectCount(null);
        bo.setFunctionalDefectLevel(null);
    }

    private GisInspectionRecord toEntity(GisInspectionRecordBo bo) {
        GisInspectionRecord entity = new GisInspectionRecord();
        entity.setInspectionId(bo.getInspectionId());
        entity.setBizType(bo.getBizType());
        entity.setBizId(bo.getBizId());
        entity.setNodeDefectTypes(bo.getNodeDefectTypes());
        entity.setStructuralDefectNames(bo.getStructuralDefectNames());
        entity.setStructuralDefectCount(bo.getStructuralDefectCount());
        entity.setStructuralDefectLevel(bo.getStructuralDefectLevel());
        entity.setFunctionalDefectNames(bo.getFunctionalDefectNames());
        entity.setFunctionalDefectCount(bo.getFunctionalDefectCount());
        entity.setFunctionalDefectLevel(bo.getFunctionalDefectLevel());
        entity.setInspectionUnit(bo.getInspectionUnit());
        entity.setInspectionTime(bo.getInspectionTime());
        entity.setRemark(bo.getRemark());
        return entity;
    }

    private void validBizTarget(String bizType, Long bizId) {
        if (GisInspectionBizTypeEnum.fromCode(bizType).isEmpty()) {
            throw new ServiceException("检测记录关联对象类型不支持");
        }
        if (bizId == null) {
            throw new ServiceException("关联对象ID不能为空");
        }
    }

    private void ensureBizTargetExists(String bizType, Long bizId) {
        GisMapFeatureDetailBo detailBo = new GisMapFeatureDetailBo();
        detailBo.setBizType(bizType);
        detailBo.setBizId(bizId);
        if (mapService.queryFeatureDetail(detailBo) == null) {
            throw new ServiceException("关联对象不存在或无权访问");
        }
    }
}
