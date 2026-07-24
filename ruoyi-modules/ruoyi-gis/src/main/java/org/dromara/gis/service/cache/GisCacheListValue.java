package org.dromara.gis.service.cache;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * GIS缓存列表值包装对象。
 *
 * @param <T> 列表元素类型
 * @author Liu Hao
 */
@Data
public class GisCacheListValue<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 列表项。 */
    private List<T> items = new ArrayList<>();

    /**
     * 创建缓存列表值包装对象。
     *
     * @param items 列表项
     * @param <T>   列表元素类型
     * @return 缓存列表值包装对象
     */
    public static <T> GisCacheListValue<T> of(List<T> items) {
        GisCacheListValue<T> value = new GisCacheListValue<>();
        value.setItems(items == null ? new ArrayList<>() : new ArrayList<>(items));
        return value;
    }
}
