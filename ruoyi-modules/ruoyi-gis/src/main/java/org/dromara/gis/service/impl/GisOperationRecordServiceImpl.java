package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.enums.OssExtBizTypeEnum;
import org.dromara.common.core.enums.OssExtSourceEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.GisOperationRecord;
import org.dromara.gis.domain.bo.GisMapFeatureDetailBo;
import org.dromara.gis.domain.bo.GisOperationRecordBo;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.domain.vo.GisOperationRecordVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisAttachmentMapper;
import org.dromara.gis.mapper.GisOperationRecordMapper;
import org.dromara.gis.service.IGisOperationRecordService;
import org.dromara.gis.service.IGisMapService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS要素运维记录Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisOperationRecordServiceImpl implements IGisOperationRecordService {

    private final GisOperationRecordMapper recordMapper;

    private final GisAttachmentMapper attachmentMapper;

    private final OssService ossService;

    private final IGisMapService mapService;

    /**
     * 查询运维记录详情。
     *
     * @param recordId 运维记录ID
     * @return 运维记录
     */
    @Override
    public GisOperationRecordVo queryById(Long recordId) {
        if (recordId == null) {
            throw new ServiceException("运维记录ID不能为空");
        }
        GisOperationRecordVo vo = recordMapper.selectVoById(recordId);
        if (vo != null) {
            ensureBizTargetExists(vo.getBizType(), vo.getBizId());
        }
        return vo;
    }

    /**
     * 查询GIS要素运维记录列表。
     *
     * @param bo 查询条件
     * @return 运维记录列表
     */
    @Override
    public List<GisOperationRecordVo> queryList(GisOperationRecordBo bo) {
        validBizTarget(bo);
        ensureBizTargetExists(bo.getBizType(), bo.getBizId());
        List<GisOperationRecordVo> records = recordMapper.selectVoList(buildQueryWrapper(bo));
        fillSiteImages(records);
        return records;
    }

    /**
     * 填充运维记录现场图片。
     *
     * @param records 运维记录列表
     */
    private void fillSiteImages(List<GisOperationRecordVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<String> recordIds = records.stream()
            .map(GisOperationRecordVo::getRecordId)
            .filter(Objects::nonNull)
            .map(String::valueOf)
            .toList();
        if (recordIds.isEmpty()) {
            records.forEach(record -> record.setSiteImages(List.of()));
            return;
        }
        List<GisAttachmentVo> siteImages = attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisAttachment.class)
            .eq(GisAttachment::getBizType, GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode())
            .eq(GisAttachment::getAttachmentType, GisAttachmentTypeEnum.SITE_IMAGE.getCode())
            .in(GisAttachment::getBizId, recordIds)
            .orderByAsc(GisAttachment::getSortOrder)
            .orderByAsc(GisAttachment::getAttachmentId));
        Map<String, List<GisAttachmentVo>> imagesByBizId = siteImages.stream()
            .collect(Collectors.groupingBy(GisAttachmentVo::getBizId));
        records.forEach(record -> record.setSiteImages(
            record.getRecordId() == null
                ? List.of()
                : imagesByBizId.getOrDefault(String.valueOf(record.getRecordId()), List.of())
        ));
    }

    /**
     * 构建运维记录查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisOperationRecord> buildQueryWrapper(GisOperationRecordBo bo) {
        Map<String, Object> params = bo == null ? Map.of() : bo.getParams();
        Object beginTime = params == null ? null : params.get("beginTime");
        Object endTime = params == null ? null : params.get("endTime");
        return Wrappers.lambdaQuery(GisOperationRecord.class)
            .eq(GisOperationRecord::getBizType, bo.getBizType())
            .eq(GisOperationRecord::getBizId, bo.getBizId())
            .ge(beginTime != null, GisOperationRecord::getOperationTime, beginTime)
            .le(endTime != null, GisOperationRecord::getOperationTime, endTime)
            .orderByDesc(GisOperationRecord::getOperationTime)
            .orderByDesc(GisOperationRecord::getRecordId);
    }

    /**
     * 新增GIS要素运维记录。
     *
     * @param bo 运维记录
     * @return 是否新增成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisOperationRecordBo bo) {
        validBoBeforeSave(bo);
        ensureBizTargetExists(bo.getBizType(), bo.getBizId());
        GisOperationRecord add = MapstructUtils.convert(bo, GisOperationRecord.class);
        fillDefaultsBeforeInsert(add);
        boolean saved = recordMapper.insert(add) > 0;
        if (saved) {
            insertSiteImageAttachments(add.getRecordId(), bo.getOssIds());
        }
        return saved;
    }

    /**
     * 删除运维记录。
     *
     * @param ids     运维记录ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("运维记录ID不能为空");
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            throw new ServiceException("运维记录ID不能为空");
        }
        List<GisOperationRecord> records = recordMapper.selectByIds(distinctIds);
        if (Boolean.TRUE.equals(isValid) && records.size() != distinctIds.size()) {
            throw new ServiceException("运维记录不存在或无权访问");
        }
        return recordMapper.deleteByIds(distinctIds) > 0;
    }

    /**
     * 保存前校验运维记录。
     *
     * @param bo 运维记录
     */
    private void validBoBeforeSave(GisOperationRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("运维记录不能为空");
        }
        validBizTarget(bo);
        if (StringUtils.isBlank(bo.getOperationContent())) {
            throw new ServiceException("运维内容不能为空");
        }
    }

    /**
     * 校验业务目标参数。
     *
     * @param bo 运维记录查询或保存参数
     */
    private void validBizTarget(GisOperationRecordBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getBizType())) {
            throw new ServiceException("业务类型不能为空");
        }
        if (GisMapBizTypeEnum.fromCode(bo.getBizType()).isEmpty()) {
            throw new ServiceException("运维记录业务类型不支持");
        }
        if (bo.getBizId() == null) {
            throw new ServiceException("业务ID不能为空");
        }
    }

    /**
     * 校验GIS要素存在且可访问。
     *
     * @param bizType GIS要素类型
     * @param bizId   GIS要素ID
     */
    private void ensureBizTargetExists(String bizType, Long bizId) {
        GisOperationRecordBo target = new GisOperationRecordBo();
        target.setBizType(bizType);
        target.setBizId(bizId);
        validBizTarget(target);
        GisMapFeatureDetailBo detailBo = new GisMapFeatureDetailBo();
        detailBo.setBizType(bizType);
        detailBo.setBizId(bizId);
        if (mapService.queryFeatureDetail(detailBo) == null) {
            throw new ServiceException("业务对象不存在或无权访问");
        }
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity 运维记录
     */
    private void fillDefaultsBeforeInsert(GisOperationRecord entity) {
        if (entity.getOperationTime() == null) {
            entity.setOperationTime(LocalDateTime.now());
        }
    }

    /**
     * 新增现场图片附件关联。
     *
     * @param recordId 运维记录ID
     * @param ossIds   OSS ID集合
     */
    private void insertSiteImageAttachments(Long recordId, List<Long> ossIds) {
        if (ossIds == null || ossIds.isEmpty()) {
            return;
        }
        if (recordId == null) {
            throw new ServiceException("运维记录ID不能为空");
        }
        List<Long> distinctOssIds = ossIds.stream()
            .filter(Objects::nonNull)
            .collect(Collectors.collectingAndThen(
                Collectors.toCollection(LinkedHashSet::new),
                List::copyOf
            ));
        if (distinctOssIds.isEmpty()) {
            return;
        }
        Map<Long, OssDTO> preBindOssMap = ossService.selectByIds(StringUtils.joinComma(distinctOssIds)).stream()
            .filter(item -> item.getOssId() != null)
            .collect(Collectors.toMap(OssDTO::getOssId, Function.identity()));
        if (!preBindOssMap.keySet().containsAll(distinctOssIds)) {
            throw new ServiceException("现场图片OSS不存在");
        }
        String attachmentBizId = String.valueOf(recordId);
        distinctOssIds.forEach(ossId -> validateSiteImageOssExtBeforeBind(preBindOssMap.get(ossId), attachmentBizId));
        OssExtDTO updateExt = new OssExtDTO();
        updateExt.setBizType(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode());
        updateExt.setRefType(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode());
        updateExt.setRefId(attachmentBizId);
        updateExt.setSource(OssExtSourceEnum.GIS.getCode());
        updateExt.setIsTemp(false);
        if (!Boolean.TRUE.equals(ossService.updateExtByIds(distinctOssIds, updateExt))) {
            throw new ServiceException("现场图片OSS业务信息更新失败");
        }
        Map<Long, OssDTO> boundOssMap = ossService.selectByIds(StringUtils.joinComma(distinctOssIds)).stream()
            .filter(item -> item.getOssId() != null)
            .collect(Collectors.toMap(OssDTO::getOssId, Function.identity()));
        distinctOssIds.forEach(ossId -> validateSiteImageOssExtAfterBind(boundOssMap.get(ossId), attachmentBizId));
        long currentCount = attachmentMapper.countByBiz(
            GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(),
            attachmentBizId,
            GisAttachmentTypeEnum.SITE_IMAGE.getCode()
        );
        for (int index = 0; index < distinctOssIds.size(); index++) {
            OssDTO oss = boundOssMap.get(distinctOssIds.get(index));
            GisAttachment attachment = buildSiteImageAttachment(
                attachmentBizId,
                oss,
                Math.toIntExact(currentCount + index + 1)
            );
            if (attachmentMapper.insert(attachment) <= 0) {
                throw new ServiceException("现场图片附件保存失败");
            }
        }
    }

    /**
     * 构造现场图片附件关联。
     *
     * @param bizId     运维记录ID文本
     * @param oss       OSS信息
     * @param sortOrder 排序号
     * @return 附件实体
     */
    private GisAttachment buildSiteImageAttachment(String bizId, OssDTO oss, Integer sortOrder) {
        GisAttachment attachment = new GisAttachment();
        attachment.setBizType(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode());
        attachment.setBizId(bizId);
        attachment.setAttachmentType(GisAttachmentTypeEnum.SITE_IMAGE.getCode());
        attachment.setOssId(oss.getOssId());
        attachment.setThumbnailOssId(null);
        attachment.setFileName(
            StringUtils.isNotBlank(oss.getOriginalName()) ? oss.getOriginalName() : oss.getFileName()
        );
        attachment.setFileExtension(resolveFileExtension(oss.getFileSuffix(), attachment.getFileName()));
        attachment.setFileSize(oss.getExt() == null ? null : oss.getExt().getFileSize());
        attachment.setContentType(oss.getExt() == null ? null : oss.getExt().getContentType());
        attachment.setWatermarkText(null);
        attachment.setSortOrder(sortOrder);
        attachment.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        attachment.setRemark(null);
        return attachment;
    }

    /**
     * 校验现场图片 OSS 来自 GIS 通用附件上传链路。
     *
     * @param oss      OSS信息
     * @param recordId 运维记录ID文本
     */
    private void validateSiteImageOssExtBeforeBind(OssDTO oss, String recordId) {
        OssExtDTO ext = oss == null ? null : oss.getExt();
        if (ext == null
            || !StringUtils.equals(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode(), ext.getBizType())
            || !StringUtils.equals(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(), ext.getRefType())
            || !StringUtils.equals(OssExtSourceEnum.GIS.getCode(), ext.getSource())
            || Boolean.TRUE.equals(ext.getIsTemp())) {
            throw new ServiceException("现场图片OSS业务信息不正确");
        }
        if (StringUtils.isNotBlank(ext.getRefId()) && !StringUtils.equals(recordId, ext.getRefId())) {
            throw new ServiceException("现场图片OSS已绑定其他运维记录");
        }
    }

    /**
     * 校验现场图片 OSS 已绑定当前运维记录。
     *
     * @param oss      OSS信息
     * @param recordId 运维记录ID文本
     */
    private void validateSiteImageOssExtAfterBind(OssDTO oss, String recordId) {
        OssExtDTO ext = oss == null ? null : oss.getExt();
        if (ext == null
            || !StringUtils.equals(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode(), ext.getBizType())
            || !StringUtils.equals(GisAttachmentBizTypeEnum.OPERATION_RECORD.getCode(), ext.getRefType())
            || !StringUtils.equals(OssExtSourceEnum.GIS.getCode(), ext.getSource())
            || Boolean.TRUE.equals(ext.getIsTemp())) {
            throw new ServiceException("现场图片OSS业务信息不正确");
        }
    }

    /**
     * 解析文件扩展名。
     *
     * @param fileSuffix OSS文件后缀
     * @param fileName   文件名
     * @return 文件扩展名
     */
    private String resolveFileExtension(String fileSuffix, String fileName) {
        if (StringUtils.isNotBlank(fileSuffix)) {
            return fileSuffix.startsWith(".") ? fileSuffix : "." + fileSuffix;
        }
        if (StringUtils.isBlank(fileName) || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.'));
    }
}
