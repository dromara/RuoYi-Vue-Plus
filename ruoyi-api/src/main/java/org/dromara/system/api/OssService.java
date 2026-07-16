package org.dromara.system.api;

import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.OssExtDTO;

import java.util.Collection;
import java.util.List;

/**
 * 通用 OSS服务
 *
 * @author Lion Li
 */
public interface OssService {

    /**
     * 通过ossId查询对应的url
     *
     * @param ossIds ossId串逗号分隔
     * @return url串逗号分隔
     */
    String selectUrlByIds(String ossIds);

    /**
     * 通过ossId查询列表
     *
     * @param ossIds ossId串逗号分隔
     * @return 列表
     */
    List<OssDTO> selectByIds(String ossIds);

    /**
     * 批量更新OSS扩展信息
     *
     * @param ids    OSS对象ID集合
     * @param ossExt 扩展信息
     * @return 结果
     */
    Boolean updateExtByIds(Collection<Long> ids, OssExtDTO ossExt);
}
