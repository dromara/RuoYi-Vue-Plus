package org.dromara.gis.service;

import java.util.List;

/**
 * GIS Excel批量入库函数。
 *
 * @param <T> 导入行类型
 * @author Liu Hao
 */
@FunctionalInterface
public interface GisExcelBatchImporter<T> {

    /**
     * 执行批量入库。
     *
     * @param rows 导入行列表
     * @return true 表示入库成功
     */
    Boolean importRows(List<T> rows);
}
