package org.dromara.common.tdengine.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 反射获取tags注解，所有tags属性添加
 *
 * @author gssong
 * @since 2025-10-20 09:21
 */

@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Tags {

    /**
     * 标注tags的顺序
     *
     * @return 该tags的顺序
     */
    int value() default Integer.MAX_VALUE;
}
