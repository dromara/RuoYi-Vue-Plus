package org.dromara.common.tdengine.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * nchar字段长度注解，用于指定String类型字段的nchar长度
 *
 * @author gssong
 * @since 2025-10-20
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface NCharLength {
    /**
     * nchar字段长度
     *
     * @return 长度值，默认255
     */
    int value() default 255;
}

