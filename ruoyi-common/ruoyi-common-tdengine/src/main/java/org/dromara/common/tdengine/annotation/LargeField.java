package org.dromara.common.tdengine.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 超大数据字段注解
 *
 * @author gssong
 * @since 2025-10-21 10:21
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface LargeField {

    int length() default 16384;
}
