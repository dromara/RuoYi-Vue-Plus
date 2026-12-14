package org.dromara.gis.service.impl;

import cn.hutool.core.io.FileUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.client.GeoServerRestClient;
import org.dromara.gis.config.GeoServerProperties;
import org.dromara.gis.domain.*;
import org.dromara.gis.domain.bo.*;
import org.dromara.gis.domain.vo.*;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisImportModeEnum;
import org.dromara.gis.enums.GisLayerGeometryTypeEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.dromara.gis.mapper.*;
import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.gis.service.IGisLayerService;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.dromara.gis.service.IGisPipelineService;
import org.dromara.gis.service.IGisRiverService;
import org.dromara.gis.service.cache.GisLayerCacheService;
import org.dromara.gis.util.MercatorToLonLatUtil;
import org.dromara.gis.util.ShpFileParser;
import org.dromara.gis.util.ShapefileGeneratorUtil;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * GIS图层发布配置Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisLayerServiceImpl implements IGisLayerService {

    private final GisLayerMapper layerMapper;
    private final GisLayerCacheService layerCacheService;
    private final GeoServerRestClient geoServerClient;
    private final GeoServerProperties geoServerProperties;
    private final GisPipelineMapper gisPipelineMapper;
    private final GisPipelineNodeMapper gisPipelineNodeMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper gisEmergencyPoolMapper;
    private final GisHydraulicFacilityMapper gisHydraulicFacilityMapper;
    private final GisMarkerMapper markerMapper;
    private final GisUserLayerPreferenceMapper preferenceMapper;
    private final IGisPipelineService pipelineService;
    private final IGisPipelineNodeService pipelineNodeService;
    private final IGisRiverService riverService;
    private final IGisEnterpriseService enterpriseService;

    /**
     * 查询GIS图层发布配置。
     *
     * @param id 主键
     * @return GIS图层发布配置
     */
    @Override
    public GisLayerVo queryById(Long id) {
        return layerMapper.selectVoById(id);
    }

    /**
     * 分页查询GIS图层发布配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS图层发布配置分页列表
     */
    @Override
    public PageResult<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery) {
        Page<GisLayerVo> result = layerMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询GIS图层发布配置列表。
     *
     * @param bo 查询条件
     * @return GIS图层发布配置列表
     */
    @Override
    public List<GisLayerVo> queryList(GisLayerBo bo) {
        return layerMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 查询已发布的图层列表。
     *
     * @return 已发布图层列表
     */
    @Override
    public List<GisLayerVo> queryPublishedLayers() {
        List<GisLayerVo> layers = layerCacheService.selectPublishedBaseLayers().getItems().stream()
            .map(this::copyLayer)
            .toList();
        fillCurrentUserLayerState(layers);
        return layers;
    }

    /**
     * 保存当前用户图层偏好。
     *
     * @param bo 图层偏好
     * @return 是否保存成功
     */
    @Override
    public Boolean saveLayerPreference(GisMapLayerPreferenceBo bo) {
        if (bo == null || StringUtils.isBlank(bo.getLayerCode())) {
            throw new ServiceException("图层编码不能为空");
        }
        validVisible(bo.getVisible());
        GisLayerVo layer = layerMapper.selectByLayerCode(bo.getLayerCode());
        if (layer == null) {
            throw new ServiceException("图层不存在");
        }
        Long userId = currentUserId();
        GisUserLayerPreferenceVo existing = preferenceMapper.selectByUserIdAndLayerCode(userId, bo.getLayerCode());
        GisUserLayerPreference preference = new GisUserLayerPreference();
        preference.setUserId(userId);
        preference.setLayerCode(bo.getLayerCode());
        preference.setVisible(bo.getVisible());
        preference.setUpdateTime(LocalDateTime.now());
        if (existing != null) {
            preference.setPreferenceId(existing.getPreferenceId());
            return preferenceMapper.updateById(preference) > 0;
        }
        return preferenceMapper.insert(preference) > 0;
    }

    /**
     * 构建GIS图层发布配置查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisLayer> buildQueryWrapper(GisLayerBo bo) {
        GisLayerBo query = bo == null ? new GisLayerBo() : bo;
        return Wrappers.lambdaQuery(GisLayer.class)
            .eq(StringUtils.isNotBlank(query.getLayerCode()), GisLayer::getLayerCode, query.getLayerCode())
            .like(StringUtils.isNotBlank(query.getLayerName()), GisLayer::getLayerName, query.getLayerName())
            .eq(StringUtils.isNotBlank(query.getWorkspace()), GisLayer::getWorkspace, query.getWorkspace())
            .eq(StringUtils.isNotBlank(query.getGeometryType()), GisLayer::getGeometryType, query.getGeometryType())
            .eq(query.getVisible() != null, GisLayer::getVisible, query.getVisible())
            .eq(query.getPublished() != null, GisLayer::getPublished, query.getPublished())
            .orderByAsc(GisLayer::getSortOrder)
            .orderByAsc(GisLayer::getId);
    }

    /**
     * 新增GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisLayerBo bo) {
        GisLayer add = MapstructUtils.convert(bo, GisLayer.class);
        validEntityBeforeSave(add);
        // 设置默认值
        if (add.getVisible() == null) {
            add.setVisible(true);
        }
        if (add.getOpacity() == null) {
            add.setOpacity(BigDecimal.ONE);
        }
        if (add.getPublished() == null) {
            add.setPublished(false);
        }
        if (add.getVersion() == null) {
            add.setVersion(1L);
        }
        if (add.getSortOrder() == null) {
            add.setSortOrder(0);
        }
        if (StringUtils.isBlank(add.getSrs())) {
            add.setSrs("EPSG:4326");
        }
        boolean flag = layerMapper.insert(add) > 0;
        if (flag) {
            layerCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisLayerBo bo) {
        GisLayer update = MapstructUtils.convert(bo, GisLayer.class);
        validEntityBeforeSave(update);
        boolean flag = layerMapper.updateById(update) > 0;
        if (flag) {
            layerCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改图层可见状态。
     *
     * @param id      图层ID
     * @param visible 是否可见
     * @return 是否修改成功
     */
    @Override
    public Boolean updateVisible(Long id, Boolean visible) {
        boolean flag = layerMapper.lambda()
            .set(GisLayer::getVisible, visible)
            .eq(GisLayer::getId, id)
            .update();
        if (flag) {
            layerCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 修改图层发布状态。
     *
     * @param id        图层ID
     * @param published 是否已发布
     * @return 是否修改成功
     */
    @Override
    public Boolean updatePublished(Long id, Boolean published) {
        boolean flag = layerMapper.lambda()
            .set(GisLayer::getPublished, published)
            .eq(GisLayer::getId, id)
            .update();
        if (flag) {
            layerCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 保存前校验GIS图层发布配置。
     *
     * @param entity GIS图层发布配置
     */
    private void validEntityBeforeSave(GisLayer entity) {
        if (entity == null) {
            throw new ServiceException("图层配置不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerCode())) {
            throw new ServiceException("图层编码不能为空");
        }
        if (StringUtils.isBlank(entity.getLayerName())) {
            throw new ServiceException("图层名称不能为空");
        }
        if (StringUtils.isBlank(entity.getWorkspace())) {
            throw new ServiceException("工作区不能为空");
        }
        // 图层编码允许重复，不做唯一性校验
        // 校验几何类型
        validGeometryType(entity.getGeometryType());
        // 校验透明度范围
        validOpacity(entity.getOpacity());
    }

    /**
     * 校验几何类型。
     *
     * @param geometryType 几何类型
     */
    private void validGeometryType(String geometryType) {
        if (StringUtils.isBlank(geometryType)) {
            return;
        }
        if (!GisLayerGeometryTypeEnum.isValid(geometryType)) {
            throw new ServiceException("几何类型不正确，必须为 POINT/LINESTRING/POLYGON");
        }
    }

    /**
     * 校验透明度范围。
     *
     * @param opacity 透明度
     */
    private void validOpacity(BigDecimal opacity) {
        if (opacity != null && (opacity.compareTo(BigDecimal.ZERO) < 0 || opacity.compareTo(BigDecimal.ONE) > 0)) {
            throw new ServiceException("透明度必须在0到1之间");
        }
    }

    /**
     * 校验并批量删除GIS图层发布配置。
     * <p>先同步删除 GeoServer 上的 DataStore 与图层（严格模式：删除失败则中止，
     * 本地记录保留），再删除本地记录与用户偏好。</p>
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (ids == null || ids.isEmpty()) {
            throw new ServiceException("图层ID不能为空");
        }
        List<GisLayerVo> layers = layerMapper.selectVoByIds(ids);
        // 先删 GeoServer 数据（无 workspace 的记录跳过）；失败抛异常，本地不删
        for (GisLayerVo layer : layers) {
            if (StringUtils.isNotBlank(layer.getWorkspace()) && StringUtils.isNotBlank(layer.getLayerName())) {
                geoServerClient.deleteDataStoreIfExists(layer.getWorkspace(), layer.getLayerName());
            }
        }
        List<String> layerCodes = layers.stream()
            .map(GisLayerVo::getLayerCode)
            .filter(StringUtils::isNotBlank)
            .toList();
        if (!layerCodes.isEmpty()) {
            preferenceMapper.deleteByLayerCodes(layerCodes);
        }
        boolean flag = layerMapper.deleteByIds(ids) > 0;
        if (flag) {
            layerCacheService.clearAll();
        }
        return flag;
    }

    /**
     * 发布管线数据到 GeoServer。
     * <p>
     * 将管线数据生成 Shapefile 并发布到 GeoServer，同时保存图层配置到数据库。
     * </p>
     *
     * @param bo 管线发布请求（包含 layerName、layerCode、pipelines 等）
     * @return 发布后的图层信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisLayerVo publishPipelineData(PipelinePublishBo bo) {
        // 1. 参数校验和默认值设置
        String workspace = StringUtils.isNotBlank(bo.getWorkspace())
            ? bo.getWorkspace() : "nandaGIS";
        String srs = StringUtils.isNotBlank(bo.getSrs())
            ? bo.getSrs() : "EPSG:4548";
        String styleName = StringUtils.isNotBlank(bo.getStyleName())
            ? bo.getStyleName() : geoServerProperties.getDefaultStyle();

        // 2. 清理和校验图层名称（移除非法字符）
        String layerName = sanitizeLayerName(bo.getLayerName());

        // 3. 校验管线数据
        if (bo.getPipelines() == null || bo.getPipelines().isEmpty()) {
            throw new ServiceException("管线数据不能为空");
        }

        // 4. 确保工作区存在
        geoServerClient.ensureWorkspaceExists(workspace);

        // 5. 生成临时目录和 Shapefile
        String tempPath = ShapefileGeneratorUtil.createTempOutputPath();
        try {
            File shpFile = ShapefileGeneratorUtil.generatePipelineShapefile(
                bo.getPipelines(), tempPath, layerName, srs
            );

            // 6. 打包为 ZIP（GeoServer 上传需要）
            File zipFile = ShapefileGeneratorUtil.packageShapefileZip(shpFile);

            // 7. 上传 ZIP 到 OSS（可选，用于备份）


            // 8. 在 GeoServer 创建 DataStore
            geoServerClient.createShapefileDataStore(workspace, layerName, zipFile);

            // 9. 生成预览 URL（图层真实 WGS84 范围）
            double[] bbox = geoServerClient.fetchLatLonBoundingBox(workspace, layerName);
            String previewUrl = geoServerClient.buildPreviewUrl(workspace, layerName, bbox);

            // 10. 保存图层配置到数据库
            GisLayer layer = new GisLayer();
            layer.setLayerCode(bo.getLayerCode().replace(",", ""));
            layer.setLayerName(layerName.replace(",", ""));
            layer.setWorkspace(workspace);
            layer.setPublishShpPath(zipFile.getAbsolutePath());
            layer.setGeometryType(GisLayerGeometryTypeEnum.LINESTRING.getCode());
            layer.setDataType(ShpFileParser.DATA_TYPE_PIPELINE);
            layer.setSrs(srs);
            layer.setStyleName(styleName);
            layer.setVisible(true);
            layer.setOpacity(BigDecimal.ONE);
            layer.setPublished(true);
            layer.setVersion(1L);
            layer.setSortOrder(bo.getSortOrder() != null ? bo.getSortOrder() : 0);
            layer.setPreviewUrl(previewUrl);
            layer.setRemark(bo.getRemark());
            int inserted = layerMapper.insert(layer);
            if (inserted > 0) {
                layerCacheService.clearAll();
            }

            log.info("管线数据发布成功: layerName={}, workspace={}, previewUrl={}",
                layerName, workspace, previewUrl);

            return MapstructUtils.convert(layer, GisLayerVo.class);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            // 11. 清理临时文件
            ShapefileGeneratorUtil.cleanupTempFiles(tempPath);
        }
    }

    /**
     * 从 Excel 文件导入并发布管线数据。
     * <p>
     * 解析上传的 Excel 文件，生成 Shapefile 并发布到 GeoServer。
     * </p>
     *
     * @param file      Excel 文件（.xlsx/.xls）
     * @param layerName 图层名称（GeoServer 发布名称）
     * @param layerCode 图层编码（数据库唯一标识）
     * @param workspace 工作区名称（可选，默认 nandaGIS）
     * @param srs       坐标系（可选，默认 EPSG:4548）
     * @return 发布后的图层信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisLayerVo importAndPublishPipeline(MultipartFile file, String layerName, String layerCode, String workspace, String srs) throws IOException {
        // 1. 校验文件
        validateImportFile(file);

        // 2. 解析 Excel 文件
        ExcelResult<GisPipelineExcelBo> result = ExcelBuilder.read(file.getInputStream(), GisPipelineExcelBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        if (result.getList().isEmpty()) {
            throw new ServiceException("Excel 文件中没有有效的管线数据");
        }
        List<GisPipelineExcelBo> pipelines = result.getList();
        // 3. 构建发布请求
        PipelinePublishBo bo = new PipelinePublishBo();
        bo.setLayerName(layerName);
        bo.setLayerCode(layerCode);
        bo.setWorkspace(workspace);
        bo.setSrs(srs);
        bo.setPipelines(pipelines);

        log.info("从 Excel 导入管线数据: fileName={}, count={}", file.getOriginalFilename(), pipelines.size());

        // 4. 调用发布方法
        return publishPipelineData(bo);
    }

    /**
     * 从 Excel 文件导入并发布 GIS 数据（通用方法）。
     *
     * @param file Excel 文件
     * @param bo   导入请求参数（图层名称/编码、数据类型、井类型、工作区、坐标系）
     * @return 发布后的图层信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisLayerVo importExcelGisData(MultipartFile file, GisExcelImportBo bo) throws IOException {
        // 1. 校验文件
        validateImportFile(file);
        // 2. 根据数据类型解析 Excel 并发布（默认管线）
        String dataType = StringUtils.isNotBlank(bo.getDataType()) ? bo.getDataType() : "pipeline";
        long importStart = System.currentTimeMillis();
        log.info("Excel 导入开始: fileName={}, 大小={}KB, dataType={}",
            file.getOriginalFilename(), file.getSize() / 1024, dataType);
        if ("point".equalsIgnoreCase(dataType)) {
            // 解析管点数据
            ExcelResult<PipelineNodeExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineNodeExcelBo.class)
                .validate(false)
                .failFast(false)
                .doRead();
            if (result.getList().isEmpty()) {
                throw new ServiceException("Excel 文件中没有有效的管点数据");
            }
            List<PipelineNodeExcelBo> points = result.getList();
            if (StringUtils.isEmpty(bo.getWellType())){
                throw new ServiceException("wellType不能为空");
            }

            points = filterPointsByWellType(points, bo.getWellType());

            log.info("从 Excel 导入管点数据: fileName={}, count={}", file.getOriginalFilename(), points.size());

            // 构建发布请求并发布
            PointPublishBo publishBo = new PointPublishBo();
            publishBo.setLayerName(bo.getLayerName());
            publishBo.setLayerCode(bo.getLayerCode());
            publishBo.setWorkspace(bo.getWorkspace());
            publishBo.setSrs(bo.getSrs());
            publishBo.setPoints(points);
            GisLayerVo published = publishPointData(publishBo);
            log.info("Excel 导入完成: layerName={}, 管点 {} 条, 总耗时 {}ms",
                bo.getLayerName(), points.size(), System.currentTimeMillis() - importStart);
            return published;
        } else {
            // 默认处理管线数据
            ExcelResult<GisPipelineExcelBo> result = ExcelBuilder.read(file.getInputStream(), GisPipelineExcelBo.class)
                .validate(false)
                .failFast(false)
                .doRead();
            if (result.getList().isEmpty()) {
                throw new ServiceException("Excel 文件中没有有效的管线数据");
            }
            List<GisPipelineExcelBo> pipelines = result.getList();
            log.info("从 Excel 导入管线数据: fileName={}, count={}", file.getOriginalFilename(), pipelines.size());

            // 构建发布请求并发布
            PipelinePublishBo publishBo = new PipelinePublishBo();
            publishBo.setLayerName(bo.getLayerName());
            publishBo.setLayerCode(bo.getLayerCode());
            publishBo.setWorkspace(bo.getWorkspace());
            publishBo.setSrs(bo.getSrs());
            publishBo.setPipelines(pipelines);
            GisLayerVo published = publishPipelineData(publishBo);
            log.info("Excel 导入完成: layerName={}, 管线 {} 条, 总耗时 {}ms",
                bo.getLayerName(), pipelines.size(), System.currentTimeMillis() - importStart);
            return published;
        }
    }

    /**
     * SHP ZIP 导入并发布：解析 → 按导入方式分支（仅导入 / 仅发布 / 导入并发布）。
     * <p>导入并发布模式下，发布失败不影响已入库数据（业务库事务与发布解耦）。</p>
     */
    @Override
    public ShpImportResultVo importShpAndPublish(MultipartFile file, GisShpImportBo bo) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("文件不能为空");
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".zip")) {
            throw new ServiceException("请上传 SHP ZIP 文件（需包含 .shp/.shx/.dbf/.prj）");
        }
        GisImportModeEnum importMode = GisImportModeEnum.resolveOrDefault(bo.getImportMode());
        String actualWorkspace = StringUtils.isNotBlank(bo.getWorkspace()) ? bo.getWorkspace() : "nandaGIS";
        String sanitizedLayerName = sanitizeLayerName(bo.getLayerName());
        long importStart = System.currentTimeMillis();
        log.info("【importShpAndPublish】SHP 导入开始: layerName={}, 文件大小={}KB, importMode={}",
            bo.getLayerName(), file.getSize() / 1024, importMode.getCode());

        Path tempDir = Files.createTempDirectory("shp-import-");
        try {
            // originalFilename 由客户端可控，不能用于构造落盘路径（防路径穿越），仅做 .zip 后缀校验
            File zipFile = tempDir.resolve("import-" + System.currentTimeMillis() + ".zip").toFile();
            file.transferTo(zipFile);

            ShpFileParser.ParseResult parsed = ShpFileParser.parse(zipFile, bo.getDataType());

            int total = 0;
            int imported = 0;
            if (importMode != GisImportModeEnum.PUBLISH) {
                // 导入业务库（仅导入 / 导入并发布）
                long importDbStart = System.currentTimeMillis();
                if (ShpFileParser.DATA_TYPE_POINT.equals(parsed.getDataType())) {
                    parsed.getNodes().forEach(node -> node.setRegionName(bo.getRegionName()));
                    total = parsed.getNodes().size();
                    imported = pipelineNodeService.importShpNodes(parsed.getNodes());
                } else if (ShpFileParser.DATA_TYPE_RIVER.equals(parsed.getDataType())) {
                    total = parsed.getRivers().size();
                    imported = riverService.importShpRivers(parsed.getRivers());
                } else if (ShpFileParser.DATA_TYPE_ENTERPRISE.equals(parsed.getDataType())) {
                    total = parsed.getEnterpriseParts().size();
                    imported = enterpriseService.importShpEnterprises(parsed.getEnterpriseParts(), parsed.getWarnings());
                } else {
                    parsed.getPipelines().forEach(pipeline -> pipeline.setRegionName(bo.getRegionName()));
                    total = parsed.getPipelines().size();
                    imported = pipelineService.importShpPipelines(parsed.getPipelines());
                }
                if (total == 0) {
                    throw new ServiceException("SHP 文件中没有可导入的数据");
                }
                log.info("【importShpAndPublish】SHP 业务库入库耗时: {}ms", System.currentTimeMillis() - importDbStart);
            }

            ShpImportResultVo result = new ShpImportResultVo();
            result.setDataType(parsed.getDataType());
            result.setTotal(total);
            result.setImported(imported);
            result.setSkippedDuplicate(total - imported);
            result.setSkippedNoGeometry(parsed.getSkippedNoGeometry());
            result.setSkippedNoCode(parsed.getSkippedNoCode());
            result.setWarnings(new ArrayList<>(parsed.getWarnings()));

            if (importMode != GisImportModeEnum.IMPORT) {
                // 发布到 GeoServer（仅发布 / 导入并发布）。上传前重打包为平铺同名 ZIP：
                // GeoServer 在 .shp 位于子目录时只建 DataStore 不发布图层，且发布图层名取 .shp 文件名
                long publishStart = System.currentTimeMillis();
                GisLayer layer = new GisLayer();
                layer.setLayerCode(bo.getLayerCode());
                layer.setLayerName(sanitizedLayerName);
                layer.setWorkspace(actualWorkspace);
                layer.setPublishShpPath(zipFile.getAbsolutePath());
                layer.setGeometryType(resolveGeometryType(parsed.getDataType(), parsed.getGeometryType()));
                layer.setDataType(parsed.getDataType());
                layer.setSrs(parsed.getSrs());
                layer.setStyleName(geoServerProperties.getDefaultStyle());
                layer.setVisible(true);
                layer.setOpacity(BigDecimal.ONE);
                layer.setVersion(1L);
                layer.setSortOrder(0);
                try {
                    geoServerClient.ensureWorkspaceExists(actualWorkspace);
                    File publishZip = ShpFileParser.repackShapefileZip(zipFile, sanitizedLayerName, tempDir);
                    layer.setPublishShpPath(publishZip.getAbsolutePath());
                    geoServerClient.createShapefileDataStore(actualWorkspace, sanitizedLayerName, publishZip);
                    double[] bbox = geoServerClient.fetchLatLonBoundingBox(actualWorkspace, sanitizedLayerName);
                    String previewUrl = geoServerClient.buildPreviewUrl(actualWorkspace, sanitizedLayerName, bbox);
                    layer.setPreviewUrl(previewUrl);
                    layer.setPublished(true);
                    result.setPublishUrl(previewUrl);
                    log.info("【importShpAndPublish】GeoServer 发布完成: {}, 耗时 {}ms", sanitizedLayerName,
                        System.currentTimeMillis() - publishStart);
                } catch (ServiceException e) {
                    if (importMode == GisImportModeEnum.PUBLISH) {
                        // 仅发布模式：发布失败整体失败
                        throw e;
                    }
                    // 导入并发布模式：发布失败不影响已入库数据，图层落库为未发布并给出警告
                    layer.setPublished(false);
                    result.getWarnings().add("GeoServer 发布失败：" + e.getMessage());
                    log.warn("【importShpAndPublish】GeoServer 发布失败: layerName={}, 原因={}",
                        sanitizedLayerName, e.getMessage());
                }
                layerMapper.insert(layer);
                layerCacheService.clearAll();
            }
            log.info("【importShpAndPublish】SHP 导入完成: layerName={}, importMode={}, dataType={}, total={}, imported={}, 总耗时 {}ms",
                sanitizedLayerName, importMode.getCode(), parsed.getDataType(), total, imported,
                System.currentTimeMillis() - importStart);
            return result;
        } finally {
            FileUtil.del(tempDir.toFile());
        }
    }

    /**
     * 查询图层详情。
     *
     * @param id   业务ID或编码
     * @param type 业务类型
     * @return 业务详情
     */
    @Override
    public Object layerInfo(String id, String type) {
        GisPipelineNodeTypeEnum nodeType = GisPipelineNodeTypeEnum.fromCode(type).orElse(null);
        if (nodeType == GisPipelineNodeTypeEnum.SEWAGE_WELL || nodeType == GisPipelineNodeTypeEnum.RAIN_WELL
            || nodeType == GisPipelineNodeTypeEnum.RAIN_GRATE) {
            return gisPipelineNodeMapper.selectOne(new LambdaQueryWrapper<GisPipelineNode>().eq(GisPipelineNode::getNodeCode, id).eq(GisPipelineNode::getNodeType, type));
        }
        GisPipelineTypeEnum pipelineType = GisPipelineTypeEnum.fromCode(type).orElse(null);
        if (pipelineType == GisPipelineTypeEnum.RAIN || pipelineType == GisPipelineTypeEnum.SEWAGE) {
            return gisPipelineMapper.selectOne(new LambdaQueryWrapper<GisPipeline>().eq(GisPipeline::getPipelineCode, id).eq(GisPipeline::getPipelineType, type));
        }
        return GisMapBizTypeEnum.fromCode(type)
            .map(bizType -> switch (bizType) {
                case ENTERPRISE ->
                    enterpriseMapper.selectOne(new LambdaQueryWrapper<GisEnterprise>().eq(GisEnterprise::getEnterpriseId, id));
                case OUTFALL ->
                    outfallMapper.selectOne(new LambdaQueryWrapper<GisOutfall>().eq(GisOutfall::getOutfallId, id));
                case EMERGENCY_POOL ->
                    gisEmergencyPoolMapper.selectOne(new LambdaQueryWrapper<GisEmergencyPool>().eq(GisEmergencyPool::getPoolId, id));
                case HYDRAULIC_FACILITY ->
                    gisHydraulicFacilityMapper.selectOne(new LambdaQueryWrapper<GisHydraulicFacility>().eq(GisHydraulicFacility::getFacilityId, id));
                case MARKER ->
                    markerMapper.selectOne(new LambdaQueryWrapper<GisMarker>().eq(GisMarker::getMarkerId, id));
                default -> null;
            })
            .orElse(null);
    }

    @Override
    public Object dataList(String bizType) {
        return GisMapBizTypeEnum.fromCode(bizType)
            .map(type -> switch (type) {
                case ENTERPRISE -> {
                    List<GisEnterpriseVo> gisEnterpriseVos = enterpriseMapper.selectVoList();
                    gisEnterpriseVos.forEach(vo -> {
                        vo.setId(vo.getEnterpriseId());
                        vo.setBizType(bizType);
                        vo.setName(vo.getEnterpriseName());
                    });
                    yield gisEnterpriseVos;
                }
                case OUTFALL -> {
                    yield outfallMapper.selectVoList();
                }
                case EMERGENCY_POOL -> {
                    List<GisEmergencyPoolVo> gisEmergencyPoolVos = gisEmergencyPoolMapper.selectVoList();
                    gisEmergencyPoolVos.forEach(vo -> {
                        vo.setId(vo.getPoolId());
                        vo.setBizType(bizType);
                        vo.setName(vo.getPoolName());
                    });
                    yield gisEmergencyPoolVos;
                }
                case HYDRAULIC_FACILITY -> {
                    List<GisHydraulicFacilityVo> gisHydraulicFacilityVos = gisHydraulicFacilityMapper.selectVoList();
                    gisHydraulicFacilityVos.forEach(vo -> {
                        vo.setId(vo.getFacilityId());
                        vo.setBizType(bizType);
                        vo.setName(vo.getFacilityName());
                    });
                    yield gisHydraulicFacilityVos;
                }
                case MARKER -> {
                    List<GisMarkerVo> gisMarkerVos = markerMapper.selectVoList();
                    gisMarkerVos.forEach(vo -> {
                        vo.setId(vo.getMarkerId());
                        vo.setBizType(bizType);
                        vo.setName(vo.getMarkerName());
                    });
                    yield gisMarkerVos;
                }
                default -> null;
            })
            .orElse(null);
    }

    @Override
    public Object dataInfo(Long id, String bizType) {
        return GisMapBizTypeEnum.fromCode(bizType)
            .filter(GisMapBizTypeEnum.ENTERPRISE::equals)
            .map(type -> enterpriseMapper.selectVoById(id))
            .orElse(null);
    }

    /**
     * 发布管点数据到 GeoServer。
     *
     * @param bo 管点发布请求
     * @return 发布后的图层信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisLayerVo publishPointData(PointPublishBo bo) {
        // 1. 参数校验和默认值设置
        String workspace = StringUtils.isNotBlank(bo.getWorkspace())
            ? bo.getWorkspace() : "nandaGIS";
        String srs = StringUtils.isNotBlank(bo.getSrs())
            ? bo.getSrs() : "EPSG:4548";
        String styleName = StringUtils.isNotBlank(bo.getStyleName())
            ? bo.getStyleName() : geoServerProperties.getDefaultStyle();

        // 2. 清理和校验图层名称
        String layerName = sanitizeLayerName(bo.getLayerName());

        // 3. 校验管点数据
        if (bo.getPoints() == null || bo.getPoints().isEmpty()) {
            throw new ServiceException("管点数据不能为空");
        }

        // 4. 确保工作区存在
        geoServerClient.ensureWorkspaceExists(workspace);

        // 5. 生成临时目录和 Shapefile
        String tempPath = ShapefileGeneratorUtil.createTempOutputPath();
        try {
            File shpFile = ShapefileGeneratorUtil.generatePointShapefile(
                bo.getPoints(), tempPath, layerName, srs
            );

            // 6. 打包为 ZIP
            File zipFile = ShapefileGeneratorUtil.packageShapefileZip(shpFile);

            // 7. 在 GeoServer 创建 DataStore
            geoServerClient.createShapefileDataStore(workspace, layerName, zipFile);

            // 8. 生成预览 URL（图层真实 WGS84 范围）
            double[] bbox = geoServerClient.fetchLatLonBoundingBox(workspace, layerName);
            String previewUrl = geoServerClient.buildPreviewUrl(workspace, layerName, bbox);

            // 9. 保存图层配置到数据库
            GisLayer layer = new GisLayer();
            layer.setLayerCode(bo.getLayerCode());
            layer.setLayerName(layerName);
            layer.setWorkspace(workspace);
            layer.setPublishShpPath(zipFile.getAbsolutePath());
            layer.setGeometryType(GisLayerGeometryTypeEnum.POINT.getCode());
            layer.setDataType(ShpFileParser.DATA_TYPE_POINT);
            layer.setSrs(srs);
            layer.setStyleName(styleName);
            layer.setVisible(true);
            layer.setOpacity(BigDecimal.ONE);
            layer.setPublished(true);
            layer.setVersion(1L);
            layer.setSortOrder(bo.getSortOrder() != null ? bo.getSortOrder() : 0);
            layer.setPreviewUrl(previewUrl);
            layer.setRemark(bo.getRemark());
            int inserted = layerMapper.insert(layer);
            if (inserted > 0) {
                layerCacheService.clearAll();
            }

            log.info("管点数据发布成功: layerName={}, workspace={}, previewUrl={}",
                layerName, workspace, previewUrl);

            return MapstructUtils.convert(layer, GisLayerVo.class);
        } catch (IOException e) {
            throw new RuntimeException(e);
        } finally {
            // 10. 清理临时文件
            ShapefileGeneratorUtil.cleanupTempFiles(tempPath);
        }
    }

    /**
     * 按井篦类型过滤管点。
     * wellType 1-雨水篦（RAIN_GRATE），2-雨水井（RAIN_WELL）。
     * 优先按节点类型字段判断（兼容中文“雨水篦/雨水井”），类型缺失时回退按附属物含不含“篦”判断。
     *
     * @param points   管点列表
     * @param wellType 井篦类型
     * @return 过滤后的管点列表
     */
    List<PipelineNodeExcelBo> filterPointsByWellType(List<PipelineNodeExcelBo> points, String wellType) {
        if ("1".equals(wellType)) {
            // 雨水篦图层：按节点类型 RAIN_GRATE 筛选，类型缺失时回退按附属物含“篦”判断
            return points.stream()
                .filter(point -> isRainGrate(point.getType())
                    || (StringUtils.isBlank(point.getType()) && containsGrate(point.getAnnex())))
                .collect(Collectors.toList());
        }
        if ("2".equals(wellType)) {
            // 雨水井图层：按节点类型 RAIN_WELL 筛选，类型缺失时回退按附属物不含“篦”判断
            return points.stream()
                .filter(point -> isRainWell(point.getType())
                    || (StringUtils.isBlank(point.getType()) && !containsGrate(point.getAnnex())))
                .collect(Collectors.toList());
        }
        return points;
    }

    /**
     * 判断管点是否为雨水篦（节点类型 RAIN_GRATE，兼容中文“雨水篦”）。
     *
     * @param type 节点类型
     * @return true 表示雨水篦
     */
    private boolean isRainGrate(String type) {
        return GisPipelineNodeTypeEnum.RAIN_GRATE.getCode().equalsIgnoreCase(type)
            || GisPipelineNodeTypeEnum.RAIN_GRATE.getInfo().equals(type);
    }

    /**
     * 判断管点是否为雨水井（节点类型 RAIN_WELL，兼容中文“雨水井”）。
     *
     * @param type 节点类型
     * @return true 表示雨水井
     */
    private boolean isRainWell(String type) {
        return GisPipelineNodeTypeEnum.RAIN_WELL.getCode().equalsIgnoreCase(type)
            || GisPipelineNodeTypeEnum.RAIN_WELL.getInfo().equals(type);
    }

    /**
     * 判断附属物是否含“篦”（历史数据兼容兜底）。
     *
     * @param annex 附属物
     * @return true 表示含“篦”
     */
    private boolean containsGrate(String annex) {
        return StringUtils.isNotBlank(annex) && annex.contains("篦");
    }

    /**
     * 校验导入文件。
     *
     * @param file 上传的文件
     */
    private void validateImportFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("导入文件不能为空");
        }
        String filename = file.getOriginalFilename();
        if (filename == null) {
            throw new ServiceException("文件名不能为空");
        }
        String lowerName = filename.toLowerCase();
        if (!lowerName.endsWith(".xlsx") && !lowerName.endsWith(".xls")) {
            throw new ServiceException("文件格式不正确，仅支持 Excel 格式（.xlsx/.xls）");
        }
        if (file.getSize() > 50 * 1024 * 1024) {
            throw new ServiceException("文件大小不能超过50MB");
        }
    }

    /**
     * 合并当前用户图层偏好。
     *
     * @param layers 图层列表
     */
    private void fillCurrentUserLayerState(List<GisLayerVo> layers) {
        if (layers == null || layers.isEmpty()) {
            return;
        }
        Long userId = currentUserId();
        Map<String, String> preferenceMap = preferenceMapper.selectByUserId(userId).stream()
            .collect(Collectors.toMap(GisUserLayerPreferenceVo::getLayerCode, GisUserLayerPreferenceVo::getVisible, (a, b) -> b));
        for (GisLayerVo layer : layers) {
            layer.setPreferenceVisible(preferenceMap.getOrDefault(layer.getLayerCode(), Boolean.FALSE.equals(layer.getVisible()) ? "0" : "1"));
        }
    }

    /**
     * 复制图层响应对象，避免用户偏好覆盖污染缓存对象。
     *
     * @param source 基础图层
     * @return 图层副本
     */
    private GisLayerVo copyLayer(GisLayerVo source) {
        GisLayerVo target = new GisLayerVo();
        BeanUtils.copyProperties(source, target);
        return target;
    }

    /**
     * 校验图层偏好可见状态。
     *
     * @param visible 可见状态
     */
    private void validVisible(String visible) {
        if (!"0".equals(visible) && !"1".equals(visible)) {
            throw new ServiceException("图层可见状态不正确");
        }
    }

    /**
     * 获取当前用户ID。
     *
     * @return 当前用户ID
     */
    private Long currentUserId() {
        Long userId = LoginHelper.getUserId();
        if (userId == null) {
            throw new ServiceException("未获取到当前用户");
        }
        return userId;
    }

    /**
     * 按解析数据类型与实际几何映射 gis_layer 几何类型。
     *
     * <p>河道同时支持线（中心线）与面（水域图斑），以 SHP 文件实际几何为准；其余数据类型按数据类型固定映射。</p>
     *
     * @param dataType     解析数据类型（point/pipeline/river/enterprise）
     * @param geometryType 文件实际几何类型（POINT/LINESTRING/POLYGON）
     * @return 几何类型（POINT/LINESTRING/POLYGON）
     */
    private String resolveGeometryType(String dataType, String geometryType) {
        if (ShpFileParser.DATA_TYPE_POINT.equals(dataType)) {
            return GisLayerGeometryTypeEnum.POINT.getCode();
        }
        if (ShpFileParser.DATA_TYPE_RIVER.equals(dataType)) {
            return GisLayerGeometryTypeEnum.LINESTRING.getCode().equals(geometryType)
                ? GisLayerGeometryTypeEnum.LINESTRING.getCode()
                : GisLayerGeometryTypeEnum.POLYGON.getCode();
        }
        if (ShpFileParser.DATA_TYPE_ENTERPRISE.equals(dataType)) {
            return GisLayerGeometryTypeEnum.POLYGON.getCode();
        }
        return GisLayerGeometryTypeEnum.LINESTRING.getCode();
    }

    /**
     * 清理图层名称，移除非法字符。
     * <p>
     * GeoServer DataStore 名称只能包含字母、数字、下划线和连字符，
     * 且不能以特殊字符开头。
     * </p>
     *
     * @param rawName 原始名称
     * @return 清理后的合法名称
     * @throws ServiceException 名称清理后为空时抛出
     */
    private String sanitizeLayerName(String rawName) {
        if (StringUtils.isBlank(rawName)) {
            throw new ServiceException("图层名称不能为空");
        }
        // 移除前后的逗号和其他非法字符，只保留字母、数字、下划线、连字符
        String sanitized = rawName.trim()
            // 移除开头的非法字符
            .replaceAll("^[^a-zA-Z0-9]+", "")
            // 将中间的非法字符替换为下划线
            .replaceAll("[^a-zA-Z0-9_-]", "_");
        if (StringUtils.isBlank(sanitized)) {
            throw new ServiceException("图层名称清理后为空，请使用合法的名称（字母、数字、下划线、连字符）");
        }
        return sanitized;
    }

    @Override
    public void parseCoordinatesUpdateLonLat(String typeName,String workapceName,String regionName) {
        try {
            // GeoServer WFS 请求地址
            typeName = workapceName+":"+typeName;
            String geoServerUrl = geoServerProperties.getUrl()+"/nandaGIS/ows"
                + "?service=WFS&version=1.0.0&request=GetFeature"
                + "&typeName=" + java.net.URLEncoder.encode(typeName, java.nio.charset.StandardCharsets.UTF_8)
                + "&outputFormat=application/json&srsName=EPSG:3857";

            log.info("请求GeoServer URL: {}", geoServerUrl);

            // 发送请求
            org.springframework.web.client.RestTemplate restTemplate = new org.springframework.web.client.RestTemplate();
            org.springframework.http.ResponseEntity<String> response = restTemplate.getForEntity(java.net.URI.create(geoServerUrl), String.class);

            // 解析 JSON
            com.fasterxml.jackson.databind.ObjectMapper objectMapper = new com.fasterxml.jackson.databind.ObjectMapper();
            com.fasterxml.jackson.databind.JsonNode root = objectMapper.readTree(response.getBody());
            com.fasterxml.jackson.databind.JsonNode features = root.path("features");

            // 遍历所有 feature
            if (features.isArray()) {
                for (com.fasterxml.jackson.databind.JsonNode feature : features) {
                    com.fasterxml.jackson.databind.JsonNode geometry = feature.path("geometry");
                    String type = geometry.path("type").asText();
                    com.fasterxml.jackson.databind.JsonNode coordinates = geometry.path("coordinates");
                    String pointNo = feature.path("properties").get("POINT_NO").asText();
                    double x = coordinates.get(0).asDouble();
                    double y = coordinates.get(1).asDouble();
                    // 转换为经纬度
                    double[] lonLat = MercatorToLonLatUtil.toLonLat(x, y);
                    gisPipelineNodeMapper.update(new LambdaUpdateWrapper<GisPipelineNode>().eq(GisPipelineNode::getNodeCode,pointNo).set(GisPipelineNode::getLongitude,lonLat[0]).set(GisPipelineNode::getLatitude,lonLat[1]).set(GisPipelineNode::getRegionName,regionName));
                }
            }

        } catch (Exception e) {
            log.error("解析坐标失败", e);
            throw new ServiceException("解析失败: " + e.getMessage());
        }
    }


}
