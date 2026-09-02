package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisAttachment;
import org.dromara.gis.domain.vo.GisAttachmentVo;

import java.util.Collection;

/**
 * GIS通用附件Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisAttachmentMapper extends BaseMapperPlus<GisAttachment, GisAttachmentVo> {

    /**
     * 统计业务对象指定类型的附件数量。
     *
     * @param bizType        关联业务类型
     * @param bizId          关联业务标识
     * @param attachmentType 附件业务类型
     * @return 附件数量
     */
    default Long countByBiz(String bizType, String bizId, String attachmentType) {
        return selectCount(Wrappers.lambdaQuery(GisAttachment.class)
            .eq(GisAttachment::getBizType, bizType)
            .eq(GisAttachment::getBizId, bizId)
            .eq(GisAttachment::getAttachmentType, attachmentType));
    }

    /**
     * 物理删除附件记录，直接移除数据行而不写删除标志。
     *
     * @param attachmentIds 附件ID集合
     * @return 删除记录数
     */
    @Delete("""
        <script>
        delete from gis_attachment
        where attachment_id in
        <foreach collection="attachmentIds" item="attachmentId" open="(" separator="," close=")">
        #{attachmentId}
        </foreach>
        </script>
        """)
    int physicalDeleteByIds(@Param("attachmentIds") Collection<Long> attachmentIds);
}
