package org.dromara.gis.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisLayerBo;
import org.dromara.gis.domain.bo.GisMapLayerPreferenceBo;
import org.dromara.gis.domain.bo.PipelinePublishBo;
import org.dromara.gis.domain.bo.PointPublishBo;
import org.dromara.gis.domain.vo.GisLayerVo;
import org.dromara.gis.domain.vo.ShpImportResultVo;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Collection;
import java.util.List;

/**
 * GIS图层发布配置Service接口。
 *
 * @author Liu Hao
 */
public interface IGisLayerService {

    /**
     * 查询GIS图层发布配置。
     *
     * @param id 主键
     * @return GIS图层发布配置
     */
    GisLayerVo queryById(Long id);

    /**
     * 分页查询GIS图层发布配置列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return GIS图层发布配置分页列表
     */
    PageResult<GisLayerVo> queryPageList(GisLayerBo bo, PageQuery pageQuery);

    /**
     * 查询GIS图层发布配置列表。
     *
     * @param bo 查询条件
     * @return GIS图层发布配置列表
     */
    List<GisLayerVo> queryList(GisLayerBo bo);

    /**
     * 查询已发布的图层列表。
     *
     * @return 已发布图层列表
     */
    List<GisLayerVo> queryPublishedLayers();

    /**
     * 保存当前用户图层偏好。
     *
     * @param bo 图层偏好
     * @return 是否保存成功
     */
    Boolean saveLayerPreference(GisMapLayerPreferenceBo bo);

    /**
     * 新增GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否新增成功
     */
    Boolean insertByBo(GisLayerBo bo);

    /**
     * 修改GIS图层发布配置。
     *
     * @param bo GIS图层发布配置
     * @return 是否修改成功
     */
    Boolean updateByBo(GisLayerBo bo);

    /**
     * 修改图层可见状态。
     *
     * @param id     图层ID
     * @param visible 是否可见
     * @return 是否修改成功
     */
    Boolean updateVisible(Long id, Boolean visible);

    /**
     * 修改图层发布状态。
     *
     * @param id        图层ID
     * @param published 是否已发布
     * @return 是否修改成功
     */
    Boolean updatePublished(Long id, Boolean published);

    /**
     * 校验并批量删除GIS图层发布配置。
     *
     * @param ids     图层ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);

    /**
     * 发布管线数据到 GeoServer。
     * <p>
     * 将管线数据生成 Shapefile 并发布到 GeoServer，同时保存图层配置到数据库。
     * </p>
     *
     * @param bo 管线发布请求（包含 layerName、layerCode、pipelines 等）
     * @return 发布后的图层信息
     */
    GisLayerVo publishPipelineData(PipelinePublishBo bo);

    /**
     * 发布管点数据到 GeoServer。
     * <p>
     * 将管点数据生成 Shapefile 并发布到 GeoServer，同时保存图层配置到数据库。
     * </p>
     *
     * @param bo 管点发布请求（包含 layerName、layerCode、points 等）
     * @return 发布后的图层信息
     */
    GisLayerVo publishPointData(PointPublishBo bo);

    /**
     * 从 Excel 文件导入并发布管线数据。
     * <p>
     * 解析上传的 Excel 文件，生成 Shapefile 并发布到 GeoServer。
     * </p>
     *
     * @param file       Excel 文件（.xlsx/.xls）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码（数据库唯一标识）
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param srs        坐标系（可选，默认 EPSG:4548）
     * @return 发布后的图层信息
     */
    GisLayerVo importAndPublishPipeline(MultipartFile file, String layerName, String layerCode, String workspace, String srs) throws IOException;

    /**
     * 从 Excel 文件导入并发布 GIS 数据（通用方法）。
     * <p>
     * 解析上传的 Excel 文件，生成 Shapefile 并发布到 GeoServer。
     * 支持管线数据（dataType=pipeline）和管点数据（dataType=point）。
     * </p>
     *
     * @param file       Excel 文件（.xlsx/.xls）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码（数据库唯一标识）
     * @param dataType   数据类型：pipeline（管线）或 point（管点）
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param srs        坐标系（可选，默认 EPSG:4548）
     * @return 发布后的图层信息
     */
    GisLayerVo importAndPublishGisData(MultipartFile file, String layerName, String layerCode, String dataType,String wellType, String workspace, String srs) throws IOException;

    /**
     * SHP ZIP 导入并发布。
     * <p>解析 SHP 后批量写入管点/管线业务库（编码已存在跳过），
     * 并用原始 ZIP 直接发布 GeoServer 图层。</p>
     *
     * @param file       SHP ZIP 文件（内含 .shp/.shx/.dbf/.prj）
     * @param layerName  图层名称（GeoServer 发布名称）
     * @param layerCode  图层编码
     * @param workspace  工作区名称（可选，默认 nandaGIS）
     * @param regionName 区域名称（可选，回填业务表 region_name）
     * @return 导入统计结果
     * @throws IOException 文件读取异常
     */
    ShpImportResultVo importShpAndPublish(MultipartFile file, String layerName, String layerCode,
                                          String workspace, String regionName) throws IOException;

    Object layerInfo(String id, String type);

    Object dataList(String bizType);

    Object dataInfo(Long id, String bizType);

    /**
     * 解析 GeoServer 图层坐标。
     *
     * @param typeName 图层名称（如 nandaGIS:hxq_ws_xian）
     */
    void parseCoordinatesUpdateLonLat(String typeName,String workspaceName,String regionName);
}
