package org.dromara.system.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.io.IoUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.CacheNames;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.*;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.common.oss.client.OssClient;
import org.dromara.common.oss.enums.AccessPolicy;
import org.dromara.common.oss.factory.OssFactory;
import org.dromara.common.oss.model.Options;
import org.dromara.common.oss.model.PutObjectResult;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.system.api.OssService;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;
import org.dromara.system.api.reference.OssReferencePoint;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.SysOssExt;
import org.dromara.system.domain.bo.SysOssBo;
import org.dromara.system.domain.vo.OssReferenceCountVo;
import org.dromara.system.domain.vo.OssReferenceVo;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.enums.OssRefStatusEnum;
import org.dromara.system.mapper.SysOssMapper;
import org.dromara.system.reference.OssReferenceRegistry;
import org.dromara.system.reference.OssReferenceSqlBuilder;
import org.dromara.system.service.ISysOssService;
import org.jetbrains.annotations.NotNull;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * 文件上传 服务层实现
 *
 * @author Lion Li
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysOssServiceImpl implements ISysOssService, OssService {

    /**
     * 引用来源摘要单点返回条数上限。
     */
    private static final int REFERENCE_SAMPLE_LIMIT = 3;

    /**
     * 删除被拒时最多列出的文件数。
     */
    private static final int MAX_REJECT_DETAIL = 5;

    /**
     * 反向查询中 sys_oss 主键的表达式。
     */
    private static final String SYS_OSS_ID_EXPRESSION = "sys_oss.oss_id";

    /**
     * OSS 数据层。
     */
    private final SysOssMapper ossMapper;

    /**
     * OSS 引用点注册表。
     */
    private final OssReferenceRegistry referenceRegistry;

    /**
     * 查询OSS对象存储列表
     *
     * <p>支持按引用状态筛选（{@code refStatus}），并按需为结果填充引用来源摘要。</p>
     *
     * @param bo        OSS对象存储分页查询对象
     * @param pageQuery 分页查询实体类
     * @return 结果
     */
    @Override
    public PageResult<SysOssVo> queryPageList(SysOssBo bo, PageQuery pageQuery) {
        OssRefStatusEnum refStatus = OssRefStatusEnum.fromCode(bo.getRefStatus());
        LambdaQueryWrapper<SysOss> lqw = buildQueryWrapper(bo, refStatus);
        Page<SysOssVo> result = ossMapper.selectVoPage(pageQuery.build(), lqw);
        List<SysOssVo> filterResult = StreamUtils.toList(result.getRecords(), this::matchingUrl);
        fillReferences(filterResult, refStatus);
        result.setRecords(filterResult);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 根据一组 ossIds 获取对应的 SysOssVo 列表
     *
     * @param ossIds 一组文件在数据库中的唯一标识集合
     * @return 包含 SysOssVo 对象的列表
     */
    @Override
    public List<SysOssVo> listByIds(Collection<Long> ossIds) {
        SysOssServiceImpl ossService = SpringUtils.getAopProxy(this);
        List<Supplier<SysOssVo>> suppliers = ossIds.stream().map(id -> (Supplier<SysOssVo>) () -> {
            SysOssVo vo = ossService.getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    return this.matchingUrl(vo);
                } catch (Exception ignored) {
                    // 如果oss异常无法连接则将数据直接返回
                    return vo;
                }
            }
            return null;
        }).toList();
        List<SysOssVo> list = ThreadUtils.virtualSubmitAll(suppliers);
        list.removeAll(Collections.singleton(null));
        return list;
    }

    /**
     * 根据一组 ossIds 获取对应文件的 URL 列表
     *
     * @param ossIds 以逗号分隔的 ossId 字符串
     * @return 以逗号分隔的文件 URL 字符串
     */
    @Override
    public String selectUrlByIds(String ossIds) {
        List<Long> ids = StringUtils.splitTo(ossIds, Convert::toLong);
        SysOssServiceImpl ossService = SpringUtils.getAopProxy(this);
        List<Supplier<String>> suppliers = ids.stream().map(id -> (Supplier<String>) () -> {
            SysOssVo vo = ossService.getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    return this.matchingUrl(vo).getUrl();
                } catch (Exception ignored) {
                    // 如果oss异常无法连接则将数据直接返回
                    return vo.getUrl();
                }
            }
            return null;
        }).toList();
        List<String> list = ThreadUtils.virtualSubmitAll(suppliers);
        list.removeAll(Collections.singleton(null));
        return StringUtils.joinComma(list);
    }

    /**
     * 根据逗号分隔的文件主键列表查询文件传输对象集合。
     *
     * @param ossIds 逗号分隔的文件主键字符串
     * @return 文件传输对象列表
     */
    @Override
    public List<OssDTO> selectByIds(String ossIds) {
        List<Long> ids = StringUtils.splitTo(ossIds, Convert::toLong);
        var ossService = SpringUtils.getAopProxy(this);
        List<Supplier<OssDTO>> suppliers = ids.stream().map(id -> (Supplier<OssDTO>) () -> {
            SysOssVo vo = ossService.getById(id);
            if (ObjectUtil.isNotNull(vo)) {
                try {
                    vo.setUrl(this.matchingUrl(vo).getUrl());
                    return buildOssDto(vo);
                } catch (Exception ignored) {
                    // 如果oss异常无法连接则将数据直接返回
                    return buildOssDto(vo);
                }
            }
            return null;
        }).toList();
        List<OssDTO> list = ThreadUtils.virtualSubmitAll(suppliers);
        list.removeAll(Collections.singleton(null));
        return list;
    }

    /**
     * 构造 OSS 文件列表查询条件。
     *
     * @param bo        文件筛选条件
     * @param refStatus 引用状态筛选
     * @return 包含文件名、后缀、归属服务、创建时间区间与引用状态的查询包装器
     */
    private LambdaQueryWrapper<SysOss> buildQueryWrapper(SysOssBo bo, OssRefStatusEnum refStatus) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<SysOss> wrapper = QueryBuilder.lambda(SysOss.class)
            .likeIfText(SysOss::getFileName, bo.getFileName())
            .likeIfText(SysOss::getOriginalName, bo.getOriginalName())
            .eqIfText(SysOss::getFileSuffix, bo.getFileSuffix())
            .eqIfText(SysOss::getUrl, bo.getUrl())
            .betweenParams(SysOss::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .eqIfPresent(SysOss::getCreateBy, bo.getCreateBy())
            .eqIfText(SysOss::getService, bo.getService())
            .orderByAsc(SysOss::getOssId)
            .build();
        applyRefStatus(wrapper, refStatus);
        return wrapper;
    }

    /**
     * 追加上引用状态筛选条件。
     *
     * <p>引用点为空（尚无任何模块登记引用点）时不追加条件，避免把全部文件误判为无引用。</p>
     *
     * @param wrapper   查询包装器
     * @param refStatus 引用状态
     */
    private void applyRefStatus(LambdaQueryWrapper<SysOss> wrapper, OssRefStatusEnum refStatus) {
        List<OssReferencePoint> points = referenceRegistry.points();
        String condition = switch (refStatus) {
            case REFERENCED -> OssReferenceSqlBuilder.referencedCondition(points, SYS_OSS_ID_EXPRESSION);
            case UNREFERENCED -> OssReferenceSqlBuilder.unreferencedCondition(points, SYS_OSS_ID_EXPRESSION);
            case ALL -> null;
        };
        if (condition != null) {
            wrapper.apply(condition);
        }
    }

    /**
     * 根据 ossId 从缓存或数据库中获取 SysOssVo 对象
     *
     * @param ossId 文件在数据库中的唯一标识
     * @return SysOssVo 对象，包含文件信息
     */
    @Cacheable(cacheNames = CacheNames.SYS_OSS, key = "#ossId")
    @Override
    public SysOssVo getById(Long ossId) {
        return ossMapper.selectVoById(ossId);
    }


    /**
     * 文件下载方法，支持一次性下载完整文件
     *
     * @param ossId OSS对象ID
     */
    @Override
    public ResponseEntity<byte[]> download(Long ossId) {
        SysOssVo sysOss = SpringUtils.getAopProxy(this).getById(ossId);
        if (ObjectUtil.isNull(sysOss)) {
            throw new ServiceException("文件数据不存在!");
        }
        String percentEncodedFileName = FileUtils.percentEncode(sysOss.getOriginalName());
        return OssFactory.instance(sysOss.getService())
            .download(sysOss.getFileName(), (result, inputStream) -> {
                // 尝试解析媒体类型，如果解析失败，则使用 application/octet-stream
                MediaType mediaType;
                try {
                    mediaType = MediaType.parseMediaType(result.contentType());
                } catch (Exception e) {
                    mediaType = MediaType.APPLICATION_OCTET_STREAM;
                }
                // 构建响应实体
                return ResponseEntity.ok()
                    .header(HttpHeaders.ACCESS_CONTROL_EXPOSE_HEADERS, "Content-Disposition,download-filename")
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=%s;filename*=utf-8''%s".formatted(percentEncodedFileName, percentEncodedFileName))
                    .header("download-filename", percentEncodedFileName)
                    .contentType(mediaType)
                    .contentLength(result.size())
                    .body(IoUtil.readBytes(inputStream));
            });

    }

    /**
     * 上传 MultipartFile 到对象存储服务，并保存文件信息到数据库
     *
     * @param file 要上传的 MultipartFile 对象
     * @return 上传成功后的 SysOssVo 对象，包含文件信息
     * @throws ServiceException 如果上传过程中发生异常，则抛出 ServiceException 异常
     */
    @Override
    public SysOssVo upload(MultipartFile file, SysOssExt ossExt) {
        if (ObjectUtil.isNull(file) || file.isEmpty()) {
            throw new ServiceException("上传文件不能为空");
        }
        String originalfileName = file.getOriginalFilename();
        String suffix = StringUtils.substring(originalfileName, originalfileName.lastIndexOf("."), originalfileName.length());
        OssClient instance = OssFactory.instance();
        String pathKey = instance.buildPathKey(originalfileName);
        try (InputStream inputStream = file.getInputStream()) {
            PutObjectResult result = instance.upload(pathKey, inputStream, file.getSize(), Options.builder().setContentType(file.getContentType()));
            ossExt = ossExt == null ? new SysOssExt() : ossExt;
            ossExt.setFileSize(file.getSize());
            ossExt.setContentType(file.getContentType());
            // 保存文件信息
            return buildResultEntity(originalfileName, suffix, instance.clientId(), result, ossExt);
        } catch (IOException e) {
            throw new ServiceException(e.getMessage());
        }
    }

    /**
     * 上传 MultipartFile 到对象存储服务，并返回跨模块OSS DTO。
     *
     * @param file   上传文件
     * @param ossExt 扩展信息
     * @return OSS文件信息
     */
    @Override
    public OssDTO upload(MultipartFile file, OssExtDTO ossExt) {
        SysOssVo vo = upload(file, BeanUtil.toBean(ossExt, SysOssExt.class));
        return buildOssDto(vo);
    }

    /**
     * 上传字节数组到对象存储服务，并返回跨模块OSS DTO。
     *
     * @param data         文件字节
     * @param originalName 原始文件名
     * @param contentType  内容类型
     * @param ossExt       扩展信息
     * @return OSS文件信息
     */
    @Override
    public OssDTO upload(byte[] data, String originalName, String contentType, OssExtDTO ossExt) {
        if (data == null || data.length == 0) {
            throw new ServiceException("上传文件不能为空");
        }
        String fileName = StringUtils.isBlank(originalName) ? "sl651-image.jpg" : originalName;
        String suffix = StringUtils.substring(fileName, fileName.lastIndexOf("."), fileName.length());
        OssClient instance = OssFactory.instance();
        String pathKey = instance.buildPathKey(fileName);
        PutObjectResult result = instance.upload(pathKey, data,
            Options.builder().setContentType(contentType));
        SysOssExt ext = ossExt == null ? new SysOssExt() : BeanUtil.toBean(ossExt, SysOssExt.class);
        ext.setFileSize((long) data.length);
        ext.setContentType(contentType);
        return buildOssDto(buildResultEntity(fileName, suffix, instance.clientId(), result, ext));
    }

    /**
     * 上传文件到对象存储服务，并保存文件信息到数据库
     *
     * @param file 要上传的文件对象
     * @return 上传成功后的 SysOssVo 对象，包含文件信息
     */
    @Override
    public SysOssVo upload(File file, SysOssExt ossExt) {
        if (ObjectUtil.isNull(file) || !file.isFile() || file.length() <= 0) {
            throw new ServiceException("上传文件不能为空");
        }
        String originalfileName = file.getName();
        String suffix = StringUtils.substring(originalfileName, originalfileName.lastIndexOf("."), originalfileName.length());
        OssClient instance = OssFactory.instance();
        String pathKey = instance.buildPathKey(originalfileName);
        PutObjectResult result = instance.upload(pathKey, file, Options.builder().setContentType(FileUtils.getMimeType(file.toPath())));
        SysOssExt ext1 = ossExt == null ? new SysOssExt() : ossExt;
        ext1.setFileSize(result.size());
        // 保存文件信息
        return buildResultEntity(originalfileName, suffix, instance.clientId(), result, ext1);
    }

    /**
     * 批量合并更新OSS扩展信息。
     *
     * @param ids    OSS对象ID集合
     * @param ossExt 扩展信息
     * @return 结果
     */
    @Override
    public Boolean updateOssExtByIds(Collection<Long> ids, SysOssExt ossExt) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("OSS对象ID不能为空");
        }
        if (ossExt == null) {
            throw new ServiceException("OSS扩展信息不能为空");
        }
        List<Long> distinctIds = ids.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            throw new ServiceException("OSS对象ID不能为空");
        }
        List<SysOss> list = ossMapper.selectByIds(distinctIds);
        if (list.size() != distinctIds.size()) {
            throw new ServiceException("OSS对象不存在");
        }
        for (SysOss item : list) {
            SysOssExt merged = mergeOssExt(parseSysOssExt(item.getExt1()), ossExt);
            SysOss update = new SysOss();
            update.setOssId(item.getOssId());
            update.setExt1(JsonUtils.toJsonString(merged));
            if (ossMapper.updateById(update) <= 0) {
                throw new ServiceException("OSS扩展信息更新失败");
            }
            evictOssCache(item.getOssId());
        }
        return true;
    }

    /**
     * 批量更新OSS扩展信息。
     *
     * @param ids    OSS对象ID集合
     * @param ossExt 扩展信息
     * @return 结果
     */
    @Override
    public Boolean updateExtByIds(Collection<Long> ids, OssExtDTO ossExt) {
        return updateOssExtByIds(ids, BeanUtil.toBean(ossExt, SysOssExt.class));
    }

    /**
     * 组装上传结果并持久化文件元数据。
     *
     * @param originalfileName 原始文件名
     * @param suffix           文件后缀
     * @param configKey        存储配置标识
     * @param result           上传结果
     * @param ext1             扩展属性对象
     * @return 持久化后的文件信息视图
     */
    @NotNull
    private SysOssVo buildResultEntity(String originalfileName, String suffix, String configKey, PutObjectResult result, SysOssExt ext1) {
        SysOss oss = new SysOss();
        oss.setUrl(result.url());
        oss.setFileSuffix(suffix);
        oss.setFileName(result.key());
        oss.setOriginalName(originalfileName);
        oss.setService(configKey);
        oss.setExt1(JsonUtils.toJsonString(ext1));
        ossMapper.insert(oss);
        SysOssVo sysOssVo = MapstructUtils.convert(oss, SysOssVo.class);
        return this.matchingUrl(sysOssVo);
    }

    /**
     * 解析系统OSS扩展信息。
     *
     * @param ext1 扩展信息JSON
     * @return OSS扩展信息
     */
    private SysOssExt parseSysOssExt(String ext1) {
        try {
            SysOssExt ext = JsonUtils.parseObject(ext1, SysOssExt.class);
            return ext == null ? new SysOssExt() : ext;
        } catch (Exception e) {
            log.warn("OSS ext1解析失败", e);
            return new SysOssExt();
        }
    }

    /**
     * 合并OSS扩展信息，只覆盖更新对象中非空字段。
     *
     * @param current 当前扩展信息
     * @param update  更新扩展信息
     * @return 合并后的扩展信息
     */
    private SysOssExt mergeOssExt(SysOssExt current, SysOssExt update) {
        SysOssExt merged = current == null ? new SysOssExt() : current;
        if (update.getBizType() != null) {
            merged.setBizType(update.getBizType());
        }
        if (update.getFileSize() != null) {
            merged.setFileSize(update.getFileSize());
        }
        if (update.getContentType() != null) {
            merged.setContentType(update.getContentType());
        }
        if (update.getSource() != null) {
            merged.setSource(update.getSource());
        }
        if (update.getUploadIp() != null) {
            merged.setUploadIp(update.getUploadIp());
        }
        if (update.getRemark() != null) {
            merged.setRemark(update.getRemark());
        }
        if (update.getTags() != null) {
            merged.setTags(update.getTags());
        }
        if (update.getRefId() != null) {
            merged.setRefId(update.getRefId());
        }
        if (update.getRefType() != null) {
            merged.setRefType(update.getRefType());
        }
        if (update.getIsTemp() != null) {
            merged.setIsTemp(update.getIsTemp());
        }
        if (update.getMd5() != null) {
            merged.setMd5(update.getMd5());
        }
        if (update.getOriginalPath() != null) {
            merged.setOriginalPath(update.getOriginalPath());
        }
        return merged;
    }

    /**
     * 清理OSS缓存。
     *
     * @param ossId OSS对象ID
     */
    private void evictOssCache(Long ossId) {
        try {
            CacheUtils.evict(CacheNames.SYS_OSS, ossId);
        } catch (Exception e) {
            log.debug("OSS缓存清理失败, ossId={}", ossId, e);
        }
    }

    /**
     * 判断指定文件是否仍被业务引用。
     *
     * @param ossId OSS对象ID
     * @return true 表示存在业务引用
     */
    @Override
    public boolean isReferenced(Long ossId) {
        if (ossId == null) {
            return false;
        }
        return !loadReferences(List.of(ossId), false).isEmpty();
    }

    /**
     * 查询指定文件的引用来源。
     *
     * @param ossId OSS对象ID
     * @return 引用来源列表，无引用时返回空列表
     */
    @Override
    public List<OssReferenceVo> listReferences(Long ossId) {
        if (ossId == null) {
            throw new ServiceException("OSS对象ID不能为空");
        }
        return loadReferences(List.of(ossId), true).getOrDefault(ossId, List.of());
    }

    /**
     * 删除OSS对象存储
     *
     * <p>{@code isValid = true} 时先做引用校验：只要仍被任一业务引用点使用即拒绝删除，
     * 并在异常信息中给出引用来源。业务级联清理场景（先删业务记录、再清 OSS）此时引用已不存在，
     * 校验会自然通过。</p>
     *
     * @param ids     OSS对象ID串
     * @param isValid 判断是否需要校验
     * @return 结果
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("OSS对象ID不能为空");
        }
        if (Boolean.TRUE.equals(isValid)) {
            Map<Long, List<OssReferenceVo>> references = loadReferences(ids, false);
            if (!references.isEmpty()) {
                throw new ServiceException(buildReferencedMessage(references));
            }
        }
        List<SysOss> list = ossMapper.selectByIds(ids);
        for (SysOss sysOss : list) {
            OssFactory.instance(sysOss.getService()).delete(sysOss.getFileName());
        }
        return ossMapper.deleteByIds(ids) > 0;
    }

    /**
     * 为分页结果填充引用状态与引用来源摘要。
     *
     * <p>按引用状态筛选为「无引用」时结果必然无引用，直接置空以避免多余的批量查询。</p>
     *
     * @param records   文件列表
     * @param refStatus 本次查询的引用状态
     */
    private void fillReferences(List<SysOssVo> records, OssRefStatusEnum refStatus) {
        if (records == null || records.isEmpty()) {
            return;
        }
        if (OssRefStatusEnum.UNREFERENCED == refStatus) {
            records.forEach(vo -> {
                vo.setReferenced(false);
                vo.setReferences(List.of());
            });
            return;
        }
        List<Long> ossIds = records.stream()
            .map(SysOssVo::getOssId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        Map<Long, List<OssReferenceVo>> references = loadReferences(ossIds, false);
        for (SysOssVo vo : records) {
            List<OssReferenceVo> items = references.getOrDefault(vo.getOssId(), List.of());
            vo.setReferenced(!items.isEmpty());
            vo.setReferences(items);
        }
    }

    /**
     * 批量反查引用来源，按 ossId 归组。
     *
     * @param ossIds      一组 OSS 对象主键
     * @param withSamples 是否附带引用记录摘要（仅单个文件详情场景需要）
     * @return ossId 到引用来源的映射，仅包含有引用的文件
     */
    private Map<Long, List<OssReferenceVo>> loadReferences(Collection<Long> ossIds, boolean withSamples) {
        if (ossIds == null || ossIds.isEmpty() || referenceRegistry.isEmpty()) {
            return Map.of();
        }
        List<Long> distinctIds = ossIds.stream().filter(Objects::nonNull).distinct().toList();
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        List<OssReferencePoint> points = referenceRegistry.points();
        List<OssReferenceCountVo> rows = ossMapper.selectReferenceCounts(distinctIds, points);
        if (rows == null || rows.isEmpty()) {
            return Map.of();
        }
        Map<String, OssReferencePoint> pointMap = points.stream()
            .collect(Collectors.toMap(OssReferencePoint::code, Function.identity(), (left, right) -> left, LinkedHashMap::new));
        Map<Long, List<OssReferenceVo>> grouped = new LinkedHashMap<>();
        for (OssReferenceCountVo row : rows) {
            if (row.getOssId() == null || row.getRefCount() == null || row.getRefCount() <= 0) {
                continue;
            }
            OssReferencePoint point = pointMap.get(row.getPointCode());
            OssReferenceVo item = new OssReferenceVo();
            item.setPointCode(row.getPointCode());
            item.setPointLabel(point == null ? row.getPointCode() : point.label());
            item.setCount(row.getRefCount());
            if (withSamples && point != null && point.labelled()) {
                item.setSamples(loadSamples(point, row.getOssId()));
            } else {
                item.setSamples(List.of());
            }
            grouped.computeIfAbsent(row.getOssId(), key -> new ArrayList<>()).add(item);
        }
        return grouped;
    }

    /**
     * 查询单个引用点下某文件的引用记录摘要。
     *
     * <p>摘要查询失败不影响引用判定本身，降级为空摘要。</p>
     *
     * @param point 引用点
     * @param ossId OSS对象ID
     * @return 引用记录摘要
     */
    private List<String> loadSamples(OssReferencePoint point, Long ossId) {
        try {
            List<String> samples = ossMapper.selectReferenceSamples(point, ossId, REFERENCE_SAMPLE_LIMIT);
            if (samples == null) {
                return List.of();
            }
            return samples.stream().filter(StringUtils::isNotBlank).distinct().toList();
        } catch (Exception e) {
            log.warn("OSS引用来源摘要查询失败, point={}, ossId={}", point.code(), ossId, e);
            return List.of();
        }
    }

    /**
     * 构造删除被拒的提示信息。
     *
     * @param references 被引用的文件及其引用来源
     * @return 提示信息
     */
    private String buildReferencedMessage(Map<Long, List<OssReferenceVo>> references) {
        String detail = references.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .limit(MAX_REJECT_DETAIL)
            .map(entry -> entry.getKey() + "[" + entry.getValue().stream()
                .map(item -> item.getPointLabel() + " " + item.getCount() + "条")
                .collect(Collectors.joining("、")) + "]")
            .collect(Collectors.joining("；"));
        String suffix = references.size() > MAX_REJECT_DETAIL
            ? "；等共 " + references.size() + " 个文件" : "";
        return "文件已被业务引用，无法删除：" + detail + suffix;
    }

    /**
     * 桶类型为 private 的URL 修改为临时URL时长为120s
     *
     * @param oss OSS对象
     * @return oss 匹配Url的OSS对象
     */
    private SysOssVo matchingUrl(SysOssVo oss) {
        OssClient instance = OssFactory.instance(oss.getService());
        // 仅修改桶类型为 private 的URL，临时URL时长为120s
        if (instance.verifyConfig(config -> AccessPolicy.PRIVATE.equals(config.accessControlPolicyConfig().accessPolicy()))) {
            oss.setUrl(instance.presignGetUrl(oss.getFileName(), Duration.ofSeconds(120)));
        }
        return oss;
    }

    /**
     * 将系统 OSS 视图转换为 API DTO，并解析 ext1 JSON。
     *
     * @param vo OSS视图对象
     * @return OSS API DTO
     */
    private OssDTO buildOssDto(SysOssVo vo) {
        OssDTO dto = BeanUtil.toBean(vo, OssDTO.class);
        OssExtDTO ext = null;
        try {
            ext = JsonUtils.parseObject(vo.getExt1(), OssExtDTO.class);
        } catch (Exception e) {
            log.warn("OSS ext1解析失败, ossId={}", vo.getOssId(), e);
        }
        dto.setExt(ext);
        return dto;
    }
}
