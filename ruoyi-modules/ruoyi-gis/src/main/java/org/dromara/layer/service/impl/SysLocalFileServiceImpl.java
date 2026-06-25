package org.dromara.layer.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.oss.constant.OssConstant;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.layer.domain.vo.UploadResult;
import org.dromara.layer.properties.LocalFileProperties;
import org.dromara.layer.service.ISysLocalFileService;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.mapper.SysOssMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Slf4j
@RequiredArgsConstructor
@Service
public class SysLocalFileServiceImpl implements ISysLocalFileService {

    private final LocalFileProperties localFileProperties;

    private final SysOssMapper ossMapper;
    /**
     * 上传文件到固定目录，不追加日期目录，不重命名文件。
     * <p>
     * 为避免同名文件和转换后的 Shapefile 混在同一目录，固定目录下会自动追加一级 UUID 目录。
     *
     * @param file 文件
     * @param folderPath 固定根目录
     * @return 文件信息
     */
    @Override
    public SysOssVo uploadFixedPath(MultipartFile file, String folderPath) {
        String originalFileName = file.getOriginalFilename();
        if (StringUtils.isBlank(originalFileName)) {
            throw new ServiceException("上传文件名不能为空");
        }
        Long deptId = LoginHelper.getLoginUser().getDeptId();
        String safeFileName = normalizeFileName(originalFileName);
        String suffix = safeFileName.contains(".") ? StringUtils.substring(safeFileName, safeFileName.lastIndexOf("."), safeFileName.length()) : StrUtil.EMPTY;
        String normalizedFolderPath = normalizeFixedFolderPath(folderPath) + StrUtil.SLASH + IdUtil.fastSimpleUUID();
        String folder = localResourceDir(String.valueOf(deptId)) + normalizedFolderPath;
        String relativeFileName = deptId + normalizedFolderPath + StrUtil.SLASH + safeFileName;
        String url = localVirtualPath(String.valueOf(deptId)) + normalizedFolderPath + StrUtil.SLASH + safeFileName;

        try {
            byte[] bytes = file.getBytes();
            createFolder(Path.of(folder));
            String containerFilePath = folder + StrUtil.SLASH + safeFileName;
            Files.write(Path.of(containerFilePath), bytes);

            SysOssExt ext1 = new SysOssExt();
            ext1.setMd5(DigestUtil.md5Hex(bytes));
            ext1.setFileSize(file.getSize());
            ext1.setContentType(file.getContentType());
            ext1.setUploadIp(ServletUtils.getClientIP());
            String hostOriginalPath = resolveHostOriginalPath(containerFilePath);
            if (StringUtils.isNotBlank(hostOriginalPath)) {
                ext1.setOriginalPath(hostOriginalPath);
            }
            UploadResult uploadResult = UploadResult.builder().url(url).filename(relativeFileName).build();
            return buildResultEntity(safeFileName, suffix, uploadResult, ext1);
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
    }

    /**
     *
     * 构建上传结果
     *
     * @param originalFileName 原文件名
     * @param suffix           文件后缀
     * @param uploadResult     上传结果
     * @param ext1             扩展字段
     * @return SysOssVo
     */
    private SysOssVo buildResultEntity(String originalFileName, String suffix, UploadResult uploadResult, SysOssExt ext1) {
        SysOss oss = new SysOss();
        oss.setUrl(uploadResult.getUrl());
        oss.setFileSuffix(suffix);
        oss.setFileName(uploadResult.getFilename());
        oss.setOriginalName(originalFileName);
        oss.setService(OssConstant.LOCAL);
//        oss.setFileSize(ext1.getFileSize());
//        oss.setMd5(ext1.getMd5());
//        oss.setContentType(ext1.getContentType());
//        oss.setUploadIp(ext1.getUploadIp());
//        oss.setIsTemp(ext1.getIsTemp());
        oss.setExt1(JsonUtils.toJsonString(ext1));
//        oss.setEntityTag(uploadResult.getETag());
        ossMapper.insert(oss);
        return MapstructUtils.convert(oss, SysOssVo.class);
    }

    /**
     * 将容器内合并后的绝对路径映射为宿主机路径（需配置 file.original-resource-dir，与数据卷主机目录对应）
     *
     * @param containerMergedFilePath 容器内合并目标文件的绝对路径
     * @return 宿主机路径；未配置或无法映射时返回 null
     */
    private String resolveHostOriginalPath(String containerMergedFilePath) {
        if (StringUtils.isBlank(localFileProperties.getOriginalResourceDir())) {
            return null;
        }
        String normalizedFile = containerMergedFilePath.replace('\\', '/');
        String base = OssConstant.LOCAL_RESOURCE_DIR.replace('\\', '/');
        if (!normalizedFile.startsWith(base)) {
            log.warn("合并文件路径不在 LOCAL_RESOURCE_DIR 下，跳过宿主机路径映射: {}", containerMergedFilePath);
            return null;
        }
        String hostBase = StringUtils.removeEnd(localFileProperties.getOriginalResourceDir().trim().replace('\\', '/'), "/");
        String tail = normalizedFile.substring(base.length());
        if (!tail.startsWith("/")) {
            tail = StrUtil.SLASH + tail;
        }
        return hostBase + tail;
    }
    /**
     * 创建文件夹
     *
     * @param path 文件夹路径
     */
    private static void createFolder(Path path) {
        if (!Files.isWritable(path)) {
            try {
                Files.createDirectories(path);
            } catch (IOException e) {
                log.error(e.getMessage(), e);
            }
        }
    }
    /**
     * 获取本地/服务器资源路径获取本地/服务器资源路径(按照部门区分)
     *
     * @param deptId 部门id(空默认当前登录人租户)
     * @return 本地资源路径
     */

    public String localResourceDir(String deptId) {
        return OssConstant.LOCAL_RESOURCE_DIR + StrUtil.SLASH + deptId;
    }

    /**
     * 资源虚拟路径(按照租户区分)
     *
     * @return 资源虚拟路径
     */

    public String localVirtualPath(String deptId) {
        return localFileProperties.getGatewayAddress() + OssConstant.LOCAL_RESOURCE_PATH + StrUtil.SLASH + deptId;
    }

    /**
     * 规范文件名，禁止通过文件名携带目录。
     *
     * @param originalFileName 原始文件名
     * @return 安全文件名
     */
    private String normalizeFileName(String originalFileName) {
        String normalizedFileName = originalFileName.trim().replace('\\', '/');
        if (normalizedFileName.contains(StrUtil.SLASH)) {
            normalizedFileName = normalizedFileName.substring(normalizedFileName.lastIndexOf(StrUtil.SLASH) + 1);
        }
        if (StringUtils.isBlank(normalizedFileName) || normalizedFileName.equals(".") || normalizedFileName.equals("..")) {
            throw new ServiceException("上传文件名不合法");
        }
        return normalizedFileName;
    }

    /**
     * 规范固定目录，避免写出租户资源目录。
     *
     * @param folderPath 固定目录
     * @return 规范后的目录
     */
    private String normalizeFixedFolderPath(String folderPath) {
        String defaultPath = StringUtils.blankToDefault(localFileProperties.getGisPath(), "/gis");
        String normalizedPath = StringUtils.blankToDefault(folderPath, defaultPath).trim().replace('\\', '/');
        if (!normalizedPath.startsWith(StrUtil.SLASH)) {
            normalizedPath = StrUtil.SLASH + normalizedPath;
        }
        while (normalizedPath.contains("//")) {
            normalizedPath = normalizedPath.replace("//", "/");
        }
        if (normalizedPath.contains("../") || normalizedPath.contains("/..") || normalizedPath.equals("/..")) {
            throw new ServiceException("固定上传目录不合法");
        }
        return StringUtils.removeEnd(normalizedPath, StrUtil.SLASH);
    }
}
