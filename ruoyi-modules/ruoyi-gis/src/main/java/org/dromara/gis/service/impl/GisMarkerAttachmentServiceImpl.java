package org.dromara.gis.service.impl;

import cn.dev33.satoken.exception.NotLoginException;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisMarkerAttachment;
import org.dromara.gis.domain.vo.GisMarkerAttachmentVo;
import org.dromara.gis.domain.vo.GisMarkerVo;
import org.dromara.gis.mapper.GisMarkerAttachmentMapper;
import org.dromara.gis.service.IGisMarkerAttachmentService;
import org.dromara.gis.service.IGisMarkerService;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.service.ISysOssService;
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
 * GIS标注图片Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisMarkerAttachmentServiceImpl implements IGisMarkerAttachmentService {

    private static final long MAX_IMAGE_SIZE = 2 * 1024 * 1024L;

    private static final long MAX_IMAGE_COUNT = 9L;

    private static final String DOWNLOAD_PATH_PREFIX = "/gis/marker/attachments/";

    private static final String GIS_COMMON_STATUS_NORMAL = "0";

    private final GisMarkerAttachmentMapper attachmentMapper;

    private final IGisMarkerService markerService;

    private final ISysOssService ossService;

    /**
     * 查询标注点图片列表。
     *
     * @param markerId 标注点ID
     * @return 标注点图片列表
     */
    @Override
    public List<GisMarkerAttachmentVo> queryListByMarkerId(Long markerId) {
        ensureMarkerExists(markerId);
        List<GisMarkerAttachmentVo> list = attachmentMapper.selectVoList(Wrappers.lambdaQuery(GisMarkerAttachment.class)
            .eq(GisMarkerAttachment::getMarkerId, markerId)
            .orderByAsc(GisMarkerAttachment::getSortOrder)
            .orderByAsc(GisMarkerAttachment::getAttachmentId));
        list.forEach(this::fillDownloadUrl);
        return list;
    }

    /**
     * 上传标注点图片。
     *
     * @param markerId 标注点ID
     * @param file     上传图片文件
     * @return 标注图片信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisMarkerAttachmentVo upload(Long markerId, MultipartFile file) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        validateFile(file);
        GisMarkerVo marker = ensureMarkerExists(markerId);
        Long count = attachmentMapper.countByMarkerId(markerId);
        if (count != null && count >= MAX_IMAGE_COUNT) {
            throw new ServiceException("标注图片数量不能超过9张");
        }
        SysOssVo oss = ossService.upload(file, buildOssExt(markerId, file));
        GisMarkerAttachment add = buildAttachment(marker, file, oss, count);
        boolean saved = attachmentMapper.insert(add) > 0;
        if (!saved) {
            cleanupOss(oss.getOssId());
            throw new ServiceException("标注图片保存失败");
        }
        GisMarkerAttachmentVo vo = MapstructUtils.convert(add, GisMarkerAttachmentVo.class);
        fillDownloadUrl(vo);
        return vo;
    }

    /**
     * 下载标注图片。
     *
     * @param attachmentId 标注图片ID
     * @return 图片文件响应
     */
    @Override
    public ResponseEntity<byte[]> download(Long attachmentId) {
        GisMarkerAttachmentVo attachment = ensureAttachmentExists(attachmentId);
        ensureMarkerExists(attachment.getMarkerId());
        return ossService.download(attachment.getOssId());
    }

    /**
     * 删除标注图片。
     *
     * @param attachmentIds 标注图片ID集合
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            throw new ServiceException("标注图片ID不能为空");
        }
        List<GisMarkerAttachmentVo> attachments = attachmentIds.stream()
            .map(this::ensureAttachmentExists)
            .toList();
        attachments.forEach(item -> ensureMarkerExists(item.getMarkerId()));
        boolean deleted = attachmentMapper.deleteByIds(attachmentIds) > 0;
        if (deleted) {
            List<Long> ossIds = attachments.stream()
                .map(GisMarkerAttachmentVo::getOssId)
                .filter(Objects::nonNull)
                .toList();
            if (!ossIds.isEmpty()) {
                ossService.deleteWithValidByIds(ossIds, true);
            }
        }
        return deleted;
    }

    /**
     * 校验标注点存在。
     *
     * @param markerId 标注点ID
     * @return 标注点详情
     */
    private GisMarkerVo ensureMarkerExists(Long markerId) {
        if (markerId == null) {
            throw new ServiceException("标注点ID不能为空");
        }
        GisMarkerVo marker = markerService.queryById(markerId);
        if (marker == null) {
            throw new ServiceException("标注点不存在或无权访问");
        }
        return marker;
    }

    /**
     * 校验标注图片存在。
     *
     * @param attachmentId 标注图片ID
     * @return 标注图片详情
     */
    private GisMarkerAttachmentVo ensureAttachmentExists(Long attachmentId) {
        if (attachmentId == null) {
            throw new ServiceException("标注图片ID不能为空");
        }
        GisMarkerAttachmentVo attachment = attachmentMapper.selectVoById(attachmentId);
        if (attachment == null) {
            throw new ServiceException("标注图片不存在");
        }
        return attachment;
    }

    /**
     * 校验上传图片文件。
     *
     * @param file 上传文件
     */
    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new ServiceException("标注图片大小不能超过2MB");
        }
        if (!isAllowedImage(file)) {
            throw new ServiceException("标注图片格式不正确");
        }
    }

    /**
     * 判断是否为允许上传的图片格式。
     *
     * @param file 上传文件
     * @return true 表示格式允许
     */
    private boolean isAllowedImage(MultipartFile file) {
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();
        String lowerName = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        boolean allowedContentType = "image/jpeg".equalsIgnoreCase(contentType) || "image/png".equalsIgnoreCase(contentType);
        boolean allowedSuffix = lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png");
        return allowedContentType && allowedSuffix;
    }

    /**
     * 构造OSS扩展信息。
     *
     * @param markerId 标注点ID
     * @param file     上传文件
     * @return OSS扩展信息
     */
    private SysOssExt buildOssExt(Long markerId, MultipartFile file) {
        SysOssExt ext = new SysOssExt();
        ext.setBizType("gis_marker_attachment");
        ext.setRefType("GIS_MARKER");
        ext.setRefId(String.valueOf(markerId));
        ext.setSource("gis");
        ext.setIsTemp(false);
        ext.setFileSize(file.getSize());
        ext.setContentType(file.getContentType());
        return ext;
    }

    /**
     * 构造标注图片实体。
     *
     * @param marker 标注点详情
     * @param file   上传文件
     * @param oss    OSS对象
     * @param count  当前图片数量
     * @return 标注图片实体
     */
    private GisMarkerAttachment buildAttachment(GisMarkerVo marker, MultipartFile file, SysOssVo oss, Long count) {
        LocalDateTime uploadTime = LocalDateTime.now();
        GisMarkerAttachment attachment = new GisMarkerAttachment();
        attachment.setMarkerId(marker.getMarkerId());
        attachment.setOssId(oss.getOssId());
        attachment.setFileName(file.getOriginalFilename());
        attachment.setFileUrl(oss.getUrl());
        attachment.setThumbnailUrl(oss.getUrl());
        attachment.setFileSize(file.getSize());
        attachment.setContentType(file.getContentType());
        attachment.setWatermarkText(buildWatermarkText(marker, uploadTime));
        attachment.setUploadUserId(currentUserId());
        attachment.setUploadTime(uploadTime);
        attachment.setSortOrder(count == null ? 1 : Math.toIntExact(count + 1));
        attachment.setStatus(GIS_COMMON_STATUS_NORMAL);
        return attachment;
    }

    /**
     * 构造图片水印文本。
     *
     * @param marker     标注点详情
     * @param uploadTime 上传时间
     * @return 水印文本
     */
    private String buildWatermarkText(GisMarkerVo marker, LocalDateTime uploadTime) {
        return "标注点：" + marker.getMarkerName()
            + "；上传时间：" + uploadTime
            + "；坐标：" + marker.getLongitude() + "," + marker.getLatitude();
    }

    /**
     * 填充鉴权下载地址。
     *
     * @param vo 标注图片视图对象
     */
    private void fillDownloadUrl(GisMarkerAttachmentVo vo) {
        if (vo != null && vo.getAttachmentId() != null) {
            vo.setDownloadUrl(DOWNLOAD_PATH_PREFIX + vo.getAttachmentId() + "/download");
        }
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

    /**
     * 获取当前用户ID。
     *
     * @return 当前用户ID，未登录时返回0
     */
    private Long currentUserId() {
        try {
            return LoginHelper.getUserId();
        } catch (NotLoginException | NullPointerException e) {
            return 0L;
        }
    }
}
