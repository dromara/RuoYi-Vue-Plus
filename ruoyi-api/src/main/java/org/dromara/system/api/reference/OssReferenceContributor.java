package org.dromara.system.api.reference;

import java.util.List;

/**
 * OSS 引用点贡献者。
 *
 * <p>由各业务模块实现并注册为 Spring Bean，声明本模块中所有引用 {@code sys_oss.oss_id} 的表与列。
 * {@code ruoyi-system} 聚合全部贡献者，作为反向查询的唯一来源。</p>
 *
 * <p><b>约定：业务模块新增保存 ossId 的列时，必须同步实现或扩展本接口，否则该引用不会被识别，
 * 对应文件可能被误判为「无引用」而遭删除。</b></p>
 *
 * @author Liu Hao
 */
public interface OssReferenceContributor {

    /**
     * 声明本模块的 OSS 引用点。
     *
     * @return 引用点列表，无引用时返回空列表
     */
    List<OssReferencePoint> points();
}
