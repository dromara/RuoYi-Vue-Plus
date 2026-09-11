package org.dromara.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.system.api.reference.OssReferencePoint;
import org.dromara.system.controller.system.SysOssController;
import org.dromara.system.domain.bo.SysOssBo;
import org.dromara.system.domain.vo.SysOssVo;
import org.dromara.system.enums.OssRefStatusEnum;
import org.dromara.system.reference.OssReferenceRegistry;
import org.dromara.system.reference.OssReferenceSqlBuilder;
import org.dromara.system.reference.SysUserOssReferenceContributor;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * OSS 引用点注册表与反向查询契约测试。
 *
 * <p>引用点契约是「无引用判定」正确性的根基：漏登记一个引用点就会导致在用文件被误判为游离文件。
 * 因此这里对注册表内容、逻辑删除列声明、SQL 片段形态与接口契约逐项断言。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class OssReferenceContractTest {

    @Test
    void systemContributorDeclaresUserAvatarReferencePoint() {
        OssReferenceRegistry registry = new OssReferenceRegistry(List.of(new SysUserOssReferenceContributor()));

        assertThat(registry.isEmpty()).isFalse();
        assertThat(registry.points()).extracting(OssReferencePoint::code).containsExactly("sys_user.avatar");

        OssReferencePoint avatar = registry.points().get(0);
        assertThat(avatar.label()).isEqualTo("用户头像");
        assertThat(avatar.table()).isEqualTo("sys_user");
        assertThat(avatar.ossColumn()).isEqualTo("avatar");
        assertThat(avatar.logicallyDeleted()).isTrue();
        assertThat(avatar.deleteColumn()).isEqualTo("del_flag");
        assertThat(avatar.labelled()).isTrue();
    }

    @Test
    void registryRejectsDuplicatePointCode() {
        OssReferencePoint duplicated = new OssReferencePoint("dup.oss_id", "重复", "t_dup", "oss_id", null, null);

        assertThatThrownBy(() -> new OssReferenceRegistry(List.of(
            () -> List.of(duplicated),
            () -> List.of(duplicated))))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("OSS引用点编码重复");
    }

    @Test
    void registryToleratesContributorWithoutPoints() {
        OssReferenceRegistry registry = new OssReferenceRegistry(List.of(() -> List.of()));

        assertThat(registry.isEmpty()).isTrue();
        assertThat(registry.points()).isEmpty();
    }

    @Test
    void referencePointRejectsMissingRequiredField() {
        assertThatThrownBy(() -> new OssReferencePoint("code", "label", "table", "  ", null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("ossColumn");
        assertThatThrownBy(() -> new OssReferencePoint(" ", "label", "table", "oss_id", null, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("code");
    }

    @Test
    void referencePointNormalizesBlankOptionalColumnToNull() {
        OssReferencePoint point = new OssReferencePoint("code", "label", "table", "oss_id", " ", "");

        assertThat(point.deleteColumn()).isNull();
        assertThat(point.labelColumn()).isNull();
        assertThat(point.logicallyDeleted()).isFalse();
        assertThat(point.labelled()).isFalse();
    }

    @Test
    void sqlBuilderWrapsConditionsAndFiltersLogicallyDeletedRows() {
        List<OssReferencePoint> points = List.of(
            new OssReferencePoint("t1.oss_id", "T1", "t1", "oss_id", "del_flag", "name"),
            new OssReferencePoint("t2.oss_id", "T2", "t2", "oss_id", null, null));

        String referenced = OssReferenceSqlBuilder.referencedCondition(points, "sys_oss.oss_id");

        // 必须以括号包裹，否则追加到既有 AND 条件后会因 OR 优先级导致筛选结果错误
        assertThat(referenced).startsWith("(").endsWith(")");
        assertThat(referenced).contains(
            "EXISTS (SELECT 1 FROM t1 oss_ref_0 WHERE oss_ref_0.oss_id = sys_oss.oss_id AND oss_ref_0.del_flag = '0')",
            " OR ",
            "EXISTS (SELECT 1 FROM t2 oss_ref_1 WHERE oss_ref_1.oss_id = sys_oss.oss_id)");
        // 物理删除表不得拼接删除标志过滤
        assertThat(referenced).doesNotContain("oss_ref_1.del_flag");

        String unreferenced = OssReferenceSqlBuilder.unreferencedCondition(points, "sys_oss.oss_id");

        assertThat(unreferenced).startsWith("(").endsWith(")");
        assertThat(unreferenced).contains(
            "NOT EXISTS (SELECT 1 FROM t1 oss_ref_0 WHERE oss_ref_0.oss_id = sys_oss.oss_id AND oss_ref_0.del_flag = '0')",
            " AND ",
            "NOT EXISTS (SELECT 1 FROM t2 oss_ref_1 WHERE oss_ref_1.oss_id = sys_oss.oss_id)");
        assertThat(unreferenced).doesNotContain(" OR ");
    }

    @Test
    void sqlBuilderReturnsNullWithoutReferencePoints() {
        assertThat(OssReferenceSqlBuilder.referencedCondition(List.of(), "sys_oss.oss_id")).isNull();
        assertThat(OssReferenceSqlBuilder.unreferencedCondition(null, "sys_oss.oss_id")).isNull();
    }

    @Test
    void refStatusAcceptsBlankAndRejectsUnknownValue() {
        assertThat(OssRefStatusEnum.fromCode(null)).isEqualTo(OssRefStatusEnum.ALL);
        assertThat(OssRefStatusEnum.fromCode("  ")).isEqualTo(OssRefStatusEnum.ALL);
        assertThat(OssRefStatusEnum.fromCode(" unreferenced ")).isEqualTo(OssRefStatusEnum.UNREFERENCED);

        assertThatThrownBy(() -> OssRefStatusEnum.fromCode("NOPE"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class)
            .hasMessageContaining("引用状态参数不正确");
    }

    @Test
    void queryObjectsExposeRefStatusAndReferenceFields() throws Exception {
        assertThat(SysOssBo.class.getDeclaredField("refStatus").getType()).isEqualTo(String.class);
        assertThat(SysOssVo.class.getDeclaredField("referenced").getType()).isEqualTo(Boolean.class);
        assertThat(SysOssVo.class.getDeclaredField("references").getType()).isEqualTo(List.class);
    }

    @Test
    void controllerExposesReferenceSourceEndpoint() throws Exception {
        Method method = SysOssController.class.getDeclaredMethod("references", Long.class);

        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/{ossId}/references");
        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:oss:query");
    }
}
