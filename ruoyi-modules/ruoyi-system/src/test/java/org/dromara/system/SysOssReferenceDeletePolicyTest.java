package org.dromara.system;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.system.domain.vo.OssReferenceCountVo;
import org.dromara.system.domain.vo.OssReferenceVo;
import org.dromara.system.mapper.SysOssMapper;
import org.dromara.system.reference.OssReferenceRegistry;
import org.dromara.system.reference.SysUserOssReferenceContributor;
import org.dromara.system.service.impl.SysOssServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * OSS 引用判定与删除保护策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class SysOssReferenceDeletePolicyTest {

    private static final Long OSS_ID = 1001L;

    private SysOssMapper ossMapper;

    private SysOssServiceImpl ossService;

    @BeforeEach
    void setUp() {
        ossMapper = mock(SysOssMapper.class);
        OssReferenceRegistry registry = new OssReferenceRegistry(List.of(new SysUserOssReferenceContributor()));
        ossService = new SysOssServiceImpl(ossMapper, registry);
    }

    @Test
    void deleteRejectsReferencedFileWithReferenceSource() {
        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of(referenceRow("sys_user.avatar", 2L)));

        assertThatThrownBy(() -> ossService.deleteWithValidByIds(List.of(OSS_ID), true))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("文件已被业务引用，无法删除")
            .hasMessageContaining("用户头像 2条");

        verify(ossMapper, never()).deleteByIds(any());
        verify(ossMapper, never()).selectByIds(any());
    }

    @Test
    void deleteAllowsUnreferencedFile() {
        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of());
        when(ossMapper.selectByIds(List.of(OSS_ID))).thenReturn(List.of());
        when(ossMapper.deleteByIds(List.of(OSS_ID))).thenReturn(1);

        assertThat(ossService.deleteWithValidByIds(List.of(OSS_ID), true)).isTrue();

        verify(ossMapper).deleteByIds(List.of(OSS_ID));
    }

    @Test
    void deleteWithoutValidationSkipsReferenceCheck() {
        when(ossMapper.selectByIds(List.of(OSS_ID))).thenReturn(List.of());
        when(ossMapper.deleteByIds(List.of(OSS_ID))).thenReturn(1);

        assertThat(ossService.deleteWithValidByIds(List.of(OSS_ID), false)).isTrue();

        verify(ossMapper, never()).selectReferenceCounts(any(), any());
    }

    @Test
    void deleteRejectsEmptyIds() {
        assertThatThrownBy(() -> ossService.deleteWithValidByIds(List.of(), true))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("OSS对象ID不能为空");
    }

    @Test
    void isReferencedReflectsReferenceRows() {
        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of(referenceRow("sys_user.avatar", 1L)));
        assertThat(ossService.isReferenced(OSS_ID)).isTrue();

        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of());
        assertThat(ossService.isReferenced(OSS_ID)).isFalse();

        assertThat(ossService.isReferenced(null)).isFalse();
    }

    @Test
    void listReferencesReturnsSourceWithSamples() {
        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of(referenceRow("sys_user.avatar", 3L)));
        when(ossMapper.selectReferenceSamples(any(), anyLong(), anyInt())).thenReturn(List.of("张三", "  ", "张三", "李四"));

        List<OssReferenceVo> references = ossService.listReferences(OSS_ID);

        assertThat(references).hasSize(1);
        OssReferenceVo item = references.get(0);
        assertThat(item.getPointCode()).isEqualTo("sys_user.avatar");
        assertThat(item.getPointLabel()).isEqualTo("用户头像");
        assertThat(item.getCount()).isEqualTo(3L);
        // 摘要需剔除空白并去重
        assertThat(item.getSamples()).containsExactly("张三", "李四");
    }

    @Test
    void listReferencesReturnsEmptyWhenUnreferenced() {
        when(ossMapper.selectReferenceCounts(any(), any())).thenReturn(List.of());

        assertThat(ossService.listReferences(OSS_ID)).isEmpty();
        verify(ossMapper, never()).selectReferenceSamples(any(), anyLong(), anyInt());
    }

    @Test
    void listReferencesRejectsNullOssId() {
        assertThatThrownBy(() -> ossService.listReferences(null))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("OSS对象ID不能为空");
    }

    private static OssReferenceCountVo referenceRow(String pointCode, Long refCount) {
        OssReferenceCountVo row = new OssReferenceCountVo();
        row.setPointCode(pointCode);
        row.setOssId(OSS_ID);
        row.setRefCount(refCount);
        return row;
    }
}
