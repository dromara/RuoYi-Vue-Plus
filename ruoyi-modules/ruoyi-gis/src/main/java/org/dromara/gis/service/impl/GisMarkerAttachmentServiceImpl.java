package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.bo.GisMarkerAttachmentBo;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.enums.GisMarkerAttachmentTypeEnum;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.mapper.GisUserMarkerMapper;
import org.dromara.gis.service.IGisMarkerAttachmentService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS标注附件 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMarkerAttachmentServiceImpl implements IGisMarkerAttachmentService {

    private final GisMarkerAttachmentMapper attachmentMapper;
    private final GisUserMarkerMapper markerMapper;

    @Override
    public GisMarkerAttachmentVo queryById(Long attachmentId) {
        return attachmentMapper.selectVoById(attachmentId);
    }

    @Override
    public List<GisMarkerAttachmentVo> queryList(GisMarkerAttachmentBo bo) {
        LambdaQueryWrapper<GisMarkerAttachment> lqw = buildQueryWrapper(bo);
        return attachmentMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisMarkerAttachment> buildQueryWrapper(GisMarkerAttachmentBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisMarkerAttachment.class)
            .eqIfPresent(GisMarkerAttachment::getMarkerId, bo.getMarkerId())
            .eqIfPresent(GisMarkerAttachment::getOssId, bo.getOssId())
            .eqIfText(GisMarkerAttachment::getAttachmentType, bo.getAttachmentType())
            .eqIfText(GisMarkerAttachment::getStatus, bo.getStatus())
            .betweenParams(GisMarkerAttachment::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByAsc(GisMarkerAttachment::getSortOrder)
            .orderByDesc(GisMarkerAttachment::getCreateTime)
            .build();
    }

    @Override
    public Boolean insertByBo(GisMarkerAttachmentBo bo) {
        GisMarkerAttachment attachment = MapstructUtils.convert(bo, GisMarkerAttachment.class);
        validEntityBeforeSave(attachment);
        return attachmentMapper.insert(attachment) > 0;
    }

    @Override
    public Boolean updateByBo(GisMarkerAttachmentBo bo) {
        GisMarkerAttachment attachment = MapstructUtils.convert(bo, GisMarkerAttachment.class);
        validEntityBeforeSave(attachment);
        return attachmentMapper.updateById(attachment) > 0;
    }

    private void validEntityBeforeSave(GisMarkerAttachment attachment) {
        if (markerMapper.selectById(attachment.getMarkerId()) == null) {
            throw new ServiceException("标注不存在");
        }
        if (attachment.getOssId() == null) {
            throw new ServiceException("OSS文件ID不能为空");
        }
        if (!containsAttachmentType(attachment.getAttachmentType())) {
            throw new ServiceException("附件类型不合法");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return attachmentMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean deleteByMarkerIds(Collection<Long> markerIds) {
        return attachmentMapper.deleteByMarkerIds(markerIds) >= 0;
    }

    private boolean containsAttachmentType(String code) {
        return Arrays.stream(GisMarkerAttachmentTypeEnum.values()).anyMatch(value -> value.getCode().equals(code));
    }
}
