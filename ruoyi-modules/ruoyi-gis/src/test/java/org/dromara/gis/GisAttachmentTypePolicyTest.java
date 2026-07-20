package org.dromara.gis;

import org.dromara.gis.domain.bo.GisAttachmentBo;
import org.dromara.gis.enums.GisAttachmentTypeEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS附件类型策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisAttachmentTypePolicyTest {

    @Test
    void declaresNodeImageAttachmentTypeAcrossEnumBoAndSql() throws Exception {
        assertThat(GisAttachmentTypeEnum.NODE_IMAGE.getCode()).isEqualTo("NODE_IMAGE");
        assertThat(GisAttachmentTypeEnum.isValid("NODE_IMAGE")).isTrue();

        String boSource = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java"));
        assertThat(boSource).contains("NODE_IMAGE=节点图片");

        String initSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-07-20-gis-node-image-attachment-type.sql"));
        assertThat(initSql).contains("'节点图片', 'NODE_IMAGE', 'gis_attachment_type'");
        assertThat(updateSql).contains("'节点图片', 'NODE_IMAGE', 'gis_attachment_type'");
    }

    @Test
    void declaresPipelineNodeConstructionDateAcrossModelAndSql() throws Exception {
        String entitySource = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisPipelineNode.java"));
        String boSource = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java"));
        String voSource = Files.readString(repositoryRoot()
            .resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineNodeVo.java"));
        String initSql = Files.readString(repositoryRoot().resolve("script/sql/gis.sql"));
        String updateSql = Files.readString(repositoryRoot()
            .resolve("script/sql/update/2026-07-20-gis-node-image-attachment-type.sql"));

        assertThat(entitySource).contains("private LocalDate constructionDate;");
        assertThat(boSource).contains("private LocalDate constructionDate;");
        assertThat(voSource).contains("private LocalDate constructionDate;");
        assertThat(initSql).contains("construction_date date");
        assertThat(updateSql).contains("add column construction_date date null comment ''建设时间''");
    }

    @SuppressWarnings("unused")
    private Class<?> boType() {
        return GisAttachmentBo.class;
    }

    private Path repositoryRoot() {
        Path current = Path.of("").toAbsolutePath();
        while (current != null) {
            if (Files.isRegularFile(current.resolve("script/sql/gis.sql"))) {
                return current;
            }
            current = current.getParent();
        }
        throw new IllegalStateException("未找到仓库根目录 script/sql/gis.sql");
    }
}
