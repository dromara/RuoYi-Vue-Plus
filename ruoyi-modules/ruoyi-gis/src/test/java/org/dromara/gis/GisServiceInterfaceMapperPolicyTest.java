package org.dromara.gis;

import org.apache.ibatis.annotations.Mapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS Service 接口扫描策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
public class GisServiceInterfaceMapperPolicyTest {

    @Test
    public void serviceInterfacesMustNotBeAnnotatedAsMybatisMapper() throws Exception {
        List<Class<?>> mapperAnnotatedServices = new ArrayList<>();
        for (Class<?> serviceInterface : findServiceInterfaces()) {
            if (serviceInterface.isAnnotationPresent(Mapper.class)) {
                mapperAnnotatedServices.add(serviceInterface);
            }
        }

        assertThat(mapperAnnotatedServices)
            .as("Service 接口不能标注 @Mapper，否则会被 MyBatis 代理成 mapper statement")
            .isEmpty();
    }

    private List<Class<?>> findServiceInterfaces() throws Exception {
        String packagePath = "org/dromara/gis/service";
        URL resource = Thread.currentThread().getContextClassLoader().getResource(packagePath);
        assertThat(resource).isNotNull();
        File directory = new File(resource.toURI());
        File[] files = directory.listFiles((dir, name) -> name.startsWith("I") && name.endsWith("Service.class"));
        assertThat(files).isNotNull();
        List<Class<?>> interfaces = new ArrayList<>();
        for (File file : files) {
            String className = file.getName().substring(0, file.getName().length() - ".class".length());
            Class<?> clazz = Class.forName("org.dromara.gis.service." + className);
            if (clazz.isInterface()) {
                interfaces.add(clazz);
            }
        }
        return interfaces;
    }
}
