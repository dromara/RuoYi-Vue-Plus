package org.dromara.system.mapper;

import org.apache.ibatis.annotations.Param;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.api.reference.OssReferencePoint;
import org.dromara.system.domain.SysOss;
import org.dromara.system.domain.vo.OssReferenceCountVo;
import org.dromara.system.domain.vo.SysOssVo;

import java.util.Collection;
import java.util.List;

/**
 * 文件上传 数据层
 *
 * @author Lion Li
 */
public interface SysOssMapper extends BaseMapperPlus<SysOss, SysOssVo> {

    /**
     * 批量统计一组 ossId 在各引用点下的引用条数。
     *
     * <p>按引用点注册表动态拼装 UNION ALL 子查询，表名与列名均取自注册表常量（白名单），
     * 不接收外部输入。调用方需保证 ossIds 非空。</p>
     *
     * @param ossIds 一组 OSS 对象主键
     * @param points 引用点列表
     * @return 引用计数行（仅返回有引用的 ossId）
     */
    List<OssReferenceCountVo> selectReferenceCounts(@Param("ossIds") Collection<Long> ossIds,
                                                    @Param("points") List<OssReferencePoint> points);

    /**
     * 查询某 ossId 在指定引用点下的引用记录摘要。
     *
     * <p>仅当引用点声明了 {@code labelColumn} 时可用。</p>
     *
     * @param point 引用点
     * @param ossId OSS 对象主键
     * @param limit 摘要条数上限
     * @return 引用记录摘要列表
     */
    List<String> selectReferenceSamples(@Param("point") OssReferencePoint point,
                                        @Param("ossId") Long ossId,
                                        @Param("limit") int limit);

}
