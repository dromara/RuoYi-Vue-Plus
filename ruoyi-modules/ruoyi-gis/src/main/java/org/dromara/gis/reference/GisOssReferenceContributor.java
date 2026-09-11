package org.dromara.gis.reference;

import org.dromara.system.api.reference.OssReferenceContributor;
import org.dromara.system.api.reference.OssReferencePoint;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * GIS 模块 OSS 引用点贡献者。
 *
 * <p>登记 GIS 业务中所有保存 ossId 的列：</p>
 * <ul>
 *     <li>{@code gis_attachment.oss_id}：附件主文件</li>
 *     <li>{@code gis_attachment.thumbnail_oss_id}：附件缩略图</li>
 *     <li>{@code gis_layer.oss_id}：图层 GeoJSON 文件</li>
 * </ul>
 *
 * <p>三处所在表均为逻辑删除语义（{@code del_flag}），反向查询需过滤已删除记录，
 * 否则已删除的附件 / 图层会让游离文件永远无法被识别。</p>
 *
 * @author Liu Hao
 */
@Component
public class GisOssReferenceContributor implements OssReferenceContributor {

    /**
     * GIS 通用附件主文件引用点。
     */
    private static final OssReferencePoint ATTACHMENT_OSS = new OssReferencePoint(
        "gis_attachment.oss_id",
        "GIS通用附件",
        "gis_attachment",
        "oss_id",
        "del_flag",
        "file_name"
    );

    /**
     * GIS 通用附件缩略图引用点。
     */
    private static final OssReferencePoint ATTACHMENT_THUMBNAIL_OSS = new OssReferencePoint(
        "gis_attachment.thumbnail_oss_id",
        "GIS附件缩略图",
        "gis_attachment",
        "thumbnail_oss_id",
        "del_flag",
        "file_name"
    );

    /**
     * GIS 图层文件引用点。
     */
    private static final OssReferencePoint LAYER_OSS = new OssReferencePoint(
        "gis_layer.oss_id",
        "GIS图层文件",
        "gis_layer",
        "oss_id",
        "del_flag",
        "layer_name"
    );

    /**
     * 声明 GIS 模块的 OSS 引用点。
     *
     * @return 引用点列表
     */
    @Override
    public List<OssReferencePoint> points() {
        return List.of(ATTACHMENT_OSS, ATTACHMENT_THUMBNAIL_OSS, LAYER_OSS);
    }
}
