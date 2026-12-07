package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.enums.OssExtBizTypeEnum;
import org.dromara.common.core.enums.OssExtSourceEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.bo.GisAttachmentQueryBo;
import org.dromara.gis.domain.vo.GisAttachmentVo;
import org.dromara.gis.enums.GisAttachmentBizTypeEnum;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.mapper.GisAttachmentMapper;
import org.dromara.gis.service.GisAttachmentBizContext;
import org.dromara.gis.service.GisAttachmentBizResolver;
import org.dromara.gis.service.IGisAttachmentService;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * GIS通用附件Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisAttachmentServiceImpl implements IGisAttachmentService {

    /**
     * 标注图片最大文件大小。
     */
    private static final long MAX_MARKER_IMAGE_SIZE = 2 * 1024 * 1024L;

    /**
     * 单个标注最大图片数量。
     */
    private static final long MAX_MARKER_IMAGE_COUNT = 9L;

    /**
     * 附件Mapper。
     */
    private final GisAttachmentMapper attachmentMapper;

    /**
     * 附件业务对象解析器。
     */
    private final GisAttachmentBizResolver bizResolver;

    /**
     * OSS服务。
     */
    private final OssService ossService;

    /**
     * 查询业务对象附件列表。
     * 仅当关联业务类型和关联业务标识同时非空时才执行业务归属与数据权限校验。
     *
     * @param bo 附件查询条件，全部字段可为空
     * @return 附件列表
     */
    @Override
    public List<GisAttachmentVo> queryList(GisAttachmentQueryBo bo) {
        validateQuery(bo);
        return attachmentMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 分页查询业务对象附件列表。
     * 仅当关联业务类型和关联业务标识同时非空时才执行业务归属与数据权限校验。
     *
     * @param bo        附件查询条件，全部字段可为空
     * @param pageQuery 分页参数
     * @return 附件分页列表
     */
    @Override
    public PageResult<GisAttachmentVo> queryPageList(GisAttachmentQueryBo bo, PageQuery pageQuery) {
        validateQuery(bo);
        Page<GisAttachmentVo> result = attachmentMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 校验附件查询条件。
     *
     * @param bo 附件查询条件
     */
    private void validateQuery(GisAttachmentQueryBo bo) {
        boolean hasBizType = StringUtils.isNotBlank(bo.getBizType());
        boolean hasBizId = StringUtils.isNotBlank(bo.getBizId());
        if (hasBizType && hasBizId) {
            bizResolver.resolve(bo.getBizType(), bo.getBizId());
        } else if (hasBizType && GisAttachmentBizTypeEnum.fromCode(bo.getBizType()).isEmpty()) {
            throw new ServiceException("附件业务类型不正确");
        }
        if (StringUtils.isNotBlank(bo.getAttachmentType())
            && !GisAttachmentTypeEnum.isValid(bo.getAttachmentType())) {
            throw new ServiceException("附件类型不正确");
        }
    }

    /**
     * 构建附件查询条件。
     *
     * @param bo 附件查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisAttachment> buildQueryWrapper(GisAttachmentQueryBo bo) {
        boolean hasBizType = StringUtils.isNotBlank(bo.getBizType());
        boolean hasBizId = StringUtils.isNotBlank(bo.getBizId());
        return Wrappers.lambdaQuery(GisAttachment.class)
            .eq(hasBizType, GisAttachment::getBizType, bo.getBizType())
            .eq(hasBizId, GisAttachment::getBizId, bo.getBizId())
            .eq(StringUtils.isNotBlank(bo.getAttachmentType()),
                GisAttachment::getAttachmentType, bo.getAttachmentType())
            .ge(bo.getBeginCreateTime() != null, GisAttachment::getCreateTime, bo.getBeginCreateTime())
            .le(bo.getEndCreateTime() != null, GisAttachment::getCreateTime, bo.getEndCreateTime())
            .orderByDesc(GisAttachment::getCreateTime)
            .orderByAsc(GisAttachment::getAttachmentId);
    }

    /**
     * 上传业务对象附件。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param file           上传文件
     * @return 附件信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisAttachmentVo upload(String bizType, String bizId, String attachmentType, String remark, MultipartFile file) {
        GisAttachmentBizContext context = bizResolver.resolve(bizType, bizId);
        validateAttachmentType(attachmentType);
        validateFile(attachmentType, file);
        Long count = attachmentMapper.countByBiz(bizType, bizId, attachmentType);
        validateMarkerImageCount(attachmentType, count);
        OssDTO oss = ossService.upload(file, buildOssExt(bizType, bizId, remark, file));
        GisAttachment add = buildAttachment(bizType, bizId, attachmentType, remark, file, oss, count, context);
        boolean saved = attachmentMapper.insert(add) > 0;
        if (!saved) {
            cleanupOss(oss.getOssId());
            throw new ServiceException("附件保存失败");
        }
        return MapstructUtils.convert(add, GisAttachmentVo.class);
    }

    /**
     * 上传字节数组附件。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param fileName       文件名
     * @param contentType    内容类型
     * @param data           文件字节
     * @return 附件信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisAttachmentVo uploadBytes(String bizType, String bizId, String attachmentType, String remark,
                                       String fileName, String contentType, byte[] data) {
        validateBizType(bizType);
        validateAttachmentType(attachmentType);
        if (data == null || data.length == 0) {
            throw new ServiceException("上传文件不能为空");
        }
        Long count = attachmentMapper.countByBiz(bizType, bizId, attachmentType);
        validateMarkerImageCount(attachmentType, count);
        String actualFileName = StringUtils.isBlank(fileName) ? "sl651-image.jpg" : fileName;
        String actualContentType = StringUtils.isBlank(contentType) ? "image/jpeg" : contentType;
        OssDTO oss = ossService.upload(data, actualFileName, actualContentType,
            buildOssExt(bizType, bizId, remark, data.length, actualContentType));
        GisAttachment add = buildAttachmentFromBytes(bizType, bizId, attachmentType, remark, actualFileName,
            actualContentType, data, oss, count);
        boolean saved = attachmentMapper.insert(add) > 0;
        if (!saved) {
            cleanupOss(oss.getOssId());
            throw new ServiceException("附件保存失败");
        }
        return MapstructUtils.convert(add, GisAttachmentVo.class);
    }

    /**
     * 下载附件。
     *
     * @param attachmentId 附件ID
     * @return 文件响应
     */
    @Override
    public ResponseEntity<byte[]> download(Long attachmentId) {
        GisAttachmentVo attachment = ensureAttachmentExists(attachmentId);
        bizResolver.resolve(attachment.getBizType(), attachment.getBizId());
        return ossService.download(attachment.getOssId());
    }

    /**
     * 删除附件（物理删除附件记录并同步清理OSS对象）。
     *
     * @param attachmentIds 附件ID集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            throw new ServiceException("附件ID不能为空");
        }
        List<GisAttachmentVo> attachments = attachmentIds.stream()
            .map(this::ensureAttachmentExists)
            .toList();
        attachments.forEach(item -> bizResolver.resolve(item.getBizType(), item.getBizId()));
        boolean deleted = attachmentMapper.physicalDeleteByIds(attachmentIds) > 0;
        if (deleted) {
            List<Long> ossIds = attachments.stream()
                .map(GisAttachmentVo::getOssId)
                .filter(Objects::nonNull)
                .toList();
            if (!ossIds.isEmpty()) {
                ossService.deleteWithValidByIds(ossIds, true);
            }
        }
        return deleted;
    }

    /**
     * 校验附件业务类型。
     *
     * @param bizType 关联业务类型
     */
    private void validateBizType(String bizType) {
        if (StringUtils.isBlank(bizType) || GisAttachmentBizTypeEnum.fromCode(bizType).isEmpty()) {
            throw new ServiceException("附件业务类型不正确");
        }
    }

    /**
     * 校验附件业务类型。
     *
     * @param attachmentType 附件业务类型
     */
    private void validateAttachmentType(String attachmentType) {
        if (StringUtils.isBlank(attachmentType) || !GisAttachmentTypeEnum.isValid(attachmentType)) {
            throw new ServiceException("附件类型不正确");
        }
    }

    /**
     * 校验上传文件。
     *
     * @param attachmentType 附件业务类型
     * @param file           上传文件
     */
    private void validateFile(String attachmentType, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        if (!GisAttachmentTypeEnum.MARKER_IMAGE.getCode().equals(attachmentType)) {
            return;
        }
        if (file.getSize() > MAX_MARKER_IMAGE_SIZE) {
            throw new ServiceException("标注图片大小不能超过2MB");
        }
        if (!isAllowedMarkerImage(file)) {
            throw new ServiceException("标注图片格式不正确");
        }
    }

    /**
     * 校验标注图片数量。
     *
     * @param attachmentType 附件业务类型
     * @param count          当前附件数量
     */
    private void validateMarkerImageCount(String attachmentType, Long count) {
        if (GisAttachmentTypeEnum.MARKER_IMAGE.getCode().equals(attachmentType)
            && count != null && count >= MAX_MARKER_IMAGE_COUNT) {
            throw new ServiceException("标注图片数量不能超过9张");
        }
    }

    /**
     * 判断是否为允许上传的标注图片。
     *
     * @param file 上传文件
     * @return true表示格式允许
     */
    private boolean isAllowedMarkerImage(MultipartFile file) {
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();
        String lowerName = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        boolean allowedContentType = "image/jpeg".equalsIgnoreCase(contentType)
            || "image/png".equalsIgnoreCase(contentType);
        boolean allowedSuffix = lowerName.endsWith(".jpg")
            || lowerName.endsWith(".jpeg")
            || lowerName.endsWith(".png");
        return allowedContentType && allowedSuffix;
    }

    /**
     * 构造OSS扩展信息。
     *
     * @param bizType 关联业务类型
     * @param bizId   关联业务标识
     * @param remark  备注说明
     * @param file    上传文件
     * @return OSS扩展信息
     */
    private OssExtDTO buildOssExt(String bizType, String bizId, String remark, MultipartFile file) {
        return buildOssExt(bizType, bizId, remark, file.getSize(), file.getContentType());
    }

    /**
     * 构造字节数组附件的OSS扩展信息。
     *
     * @param bizType     关联业务类型
     * @param bizId       关联业务标识
     * @param remark      备注说明
     * @param fileSize    文件大小
     * @param contentType 内容类型
     * @return OSS扩展信息
     */
    private OssExtDTO buildOssExt(String bizType, String bizId, String remark, long fileSize, String contentType) {
        OssExtDTO ext = new OssExtDTO();
        ext.setBizType(OssExtBizTypeEnum.GIS_ATTACHMENT.getCode());
        ext.setRefType(bizType);
        ext.setRefId(bizId);
        ext.setSource(OssExtSourceEnum.GIS.getCode());
        ext.setIsTemp(false);
        ext.setFileSize(fileSize);
        ext.setContentType(contentType);
        ext.setRemark(remark);
        return ext;
    }

    /**
     * 构造附件实体。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param file           上传文件
     * @param oss            OSS对象
     * @param count          当前附件数量
     * @param context        关联业务上下文
     * @return 附件实体
     */
    private GisAttachment buildAttachment(String bizType, String bizId, String attachmentType,
                                          String remark, MultipartFile file, OssDTO oss, Long count,
                                          GisAttachmentBizContext context) {
        GisAttachment attachment = new GisAttachment();
        attachment.setBizType(bizType);
        attachment.setBizId(bizId);
        attachment.setAttachmentType(attachmentType);
        attachment.setOssId(oss.getOssId());
        attachment.setThumbnailOssId(null);
        attachment.setFileName(StringUtils.isNotBlank(oss.getOriginalName())
            ? oss.getOriginalName() : file.getOriginalFilename());
        attachment.setFileExtension(resolveFileExtension(oss.getFileSuffix(), file.getOriginalFilename()));
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setWatermarkText(buildWatermarkText(attachmentType, context));
        attachment.setSortOrder(count == null ? 1 : Math.toIntExact(count + 1));
        attachment.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        attachment.setRemark(remark);
        return attachment;
    }

    /**
     * 构造字节数组附件实体。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @param remark         备注说明
     * @param fileName       文件名
     * @param contentType    内容类型
     * @param data           文件字节
     * @param oss            OSS对象
     * @param count          当前附件数量
     * @return 附件实体
     */
    private GisAttachment buildAttachmentFromBytes(String bizType, String bizId, String attachmentType,
                                                   String remark, String fileName, String contentType,
                                                   byte[] data, OssDTO oss, Long count) {
        GisAttachment attachment = new GisAttachment();
        attachment.setBizType(bizType);
        attachment.setBizId(bizId);
        attachment.setAttachmentType(attachmentType);
        attachment.setOssId(oss.getOssId());
        attachment.setThumbnailOssId(null);
        attachment.setFileName(StringUtils.isNotBlank(oss.getOriginalName()) ? oss.getOriginalName() : fileName);
        attachment.setFileExtension(resolveFileExtension(oss.getFileSuffix(), fileName));
        attachment.setFileSize((long) data.length);
        attachment.setContentType(contentType);
        attachment.setWatermarkText(null);
        attachment.setSortOrder(count == null ? 1 : Math.toIntExact(count + 1));
        attachment.setStatus(GisCommonStatusEnum.ENABLED.getCode());
        attachment.setRemark(remark);
        return attachment;
    }

    /**
     * 解析文件扩展名。
     *
     * @param fileSuffix OSS文件扩展名
     * @param fileName   原文件名
     * @return 带前导点的小写扩展名
     */
    private String resolveFileExtension(String fileSuffix, String fileName) {
        if (StringUtils.isNotBlank(fileSuffix)) {
            String normalized = fileSuffix.startsWith(".") ? fileSuffix : "." + fileSuffix;
            return normalized.toLowerCase(Locale.ROOT);
        }
        if (StringUtils.isBlank(fileName)) {
            return "";
        }
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(index).toLowerCase(Locale.ROOT);
    }

    /**
     * 构造水印文本元数据。
     *
     * @param attachmentType 附件业务类型
     * @param context        关联业务上下文
     * @return 水印文本，非标注图片返回空
     */
    private String buildWatermarkText(String attachmentType, GisAttachmentBizContext context) {
        if (!GisAttachmentTypeEnum.MARKER_IMAGE.getCode().equals(attachmentType)) {
            return null;
        }
        return "标注点：" + context.bizName()
            + "；上传时间：" + LocalDateTime.now()
            + "；坐标：" + context.longitude() + "," + context.latitude();
    }

    /**
     * 校验附件存在。
     *
     * @param attachmentId 附件ID
     * @return 附件信息
     */
    private GisAttachmentVo ensureAttachmentExists(Long attachmentId) {
        if (attachmentId == null) {
            throw new ServiceException("附件ID不能为空");
        }
        GisAttachmentVo attachment = attachmentMapper.selectVoById(attachmentId);
        if (attachment == null) {
            throw new ServiceException("附件不存在");
        }
        return attachment;
    }

    /**
     * 清理已上传OSS对象。
     *
     * @param ossId OSS对象ID
     */
    private void cleanupOss(Long ossId) {
        if (ossId != null) {
            ossService.deleteWithValidByIds(List.of(ossId), true);
        }
    }
}
