package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * SHP 导入结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class ShpImportResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 数据类型：point（管点）/ pipeline（管线）/ river（河道）。
     */
    private String dataType;

    /**
     * 解析出的总记录数（扣除空几何与缺编码）。
     */
    private Integer total;

    /**
     * 实际入库条数。
     */
    private Integer imported;

    /**
     * 因编码已存在而跳过的条数。
     */
    private Integer skippedDuplicate;

    /**
     * 空几何跳过条数。
     */
    private Integer skippedNoGeometry;

    /**
     * 缺编码跳过条数。
     */
    private Integer skippedNoCode;

    /**
     * GeoServer 图层预览地址。
     */
    private String publishUrl;

    /**
     * 告警信息（未映射的枚举值等，去重）。
     */
    private List<String> warnings;
}
