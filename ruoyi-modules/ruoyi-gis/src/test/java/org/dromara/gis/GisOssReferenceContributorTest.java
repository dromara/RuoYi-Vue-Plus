package org.dromara.gis;

import com.baomidou.mybatisplus.annotation.TableName;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.GisLayer;
import org.dromara.gis.reference.GisOssReferenceContributor;
import org.dromara.system.api.reference.OssReferencePoint;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS 模块 OSS 引用点契约测试。
 *
 * <p>引用点声明必须与实际实体映射一致：引用点漏登记或写错表名列名，都会让对应文件被误判为无引用。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisOssReferenceContributorTest {

    private static final List<OssReferencePoint> POINTS = new GisOssReferenceContributor().points();

    @Test
    void declaresAllGisOssReferencePoints() {
        assertThat(POINTS).extracting(OssReferencePoint::code)
            .containsExactly("gis_attachment.oss_id", "gis_attachment.thumbnail_oss_id", "gis_layer.oss_id");
        assertThat(POINTS).extracting(OssReferencePoint::table)
            .containsExactly("gis_attachment", "gis_attachment", "gis_layer");
        assertThat(POINTS).extracting(OssReferencePoint::ossColumn)
            .containsExactly("oss_id", "thumbnail_oss_id", "oss_id");
    }

    @Test
    void allGisReferencePointsDeclareDeleteColumnAndSummaryColumn() {
        assertThat(POINTS).allSatisfy(point -> {
            assertThat(point.deleteColumn())
                .as("引用点 %s 必须声明删除标志列", point.code())
                .isEqualTo("del_flag");
            assertThat(point.labelled())
                .as("引用点 %s 必须声明来源摘要列", point.code())
                .isTrue();
        });
    }

    @Test
    void declaredTablesMatchEntityMappings() {
        assertThat(GisAttachment.class.getAnnotation(TableName.class).value()).isEqualTo("gis_attachment");
        assertThat(GisLayer.class.getAnnotation(TableName.class).value()).isEqualTo("gis_layer");
    }

    @Test
    void declaredColumnsExistOnEntities() throws NoSuchFieldException {
        assertFieldExists(GisAttachment.class, "ossId");
        assertFieldExists(GisAttachment.class, "thumbnailOssId");
        assertFieldExists(GisAttachment.class, "delFlag");
        assertFieldExists(GisAttachment.class, "fileName");

        assertFieldExists(GisLayer.class, "ossId");
        assertFieldExists(GisLayer.class, "delFlag");
        assertFieldExists(GisLayer.class, "layerName");
    }

    private static void assertFieldExists(Class<?> entity, String fieldName) throws NoSuchFieldException {
        Field field = entity.getDeclaredField(fieldName);
        assertThat(field).as("%s 缺少字段 %s", entity.getSimpleName(), fieldName).isNotNull();
    }
}
