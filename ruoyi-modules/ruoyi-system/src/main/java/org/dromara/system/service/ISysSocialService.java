package org.dromara.system.service;

import org.dromara.system.domain.SysSocial;

import java.util.List;

/**
 * 第三方账号绑定服务层。
 *
 * @author thiszhc
 */
public interface ISysSocialService {

    /**
     * 查询用户在指定平台的账号绑定记录。
     *
     * @param userId 用户 ID
     * @param source 第三方平台标识
     * @return 账号绑定列表，无绑定时返回空列表
     */
    List<SysSocial> listByUserIdAndSource(Long userId, String source);

    /**
     * 查询用户的全部第三方账号绑定记录。
     *
     * @param userId 用户 ID
     * @return 账号绑定列表，无绑定时返回空列表
     */
    List<SysSocial> listByUserId(Long userId);

    /**
     * 按授权唯一标识查询第三方账号绑定记录。
     *
     * @param authId 平台标识与第三方用户唯一标识组成的授权 ID
     * @return 账号绑定列表，无绑定时返回空列表
     */
    List<SysSocial> listByAuthId(String authId);

    /**
     * 新增第三方账号绑定，生成的绑定记录 ID 回填到实体。
     *
     * @param social 第三方账号绑定信息
     * @return 成功新增返回 true，未新增返回 false
     */
    boolean insert(SysSocial social);

    /**
     * 按绑定记录 ID 更新第三方账号信息。
     *
     * @param social 包含绑定记录 ID 的第三方账号信息
     * @return 成功更新返回 true，未更新返回 false
     */
    boolean updateById(SysSocial social);

    /**
     * 按绑定记录 ID 和所属用户删除第三方账号绑定。
     *
     * @param id 绑定记录 ID
     * @param userId 绑定记录所属用户 ID
     * @return 成功删除返回 true，记录不存在或不属于该用户时返回 false
     */
    boolean deleteById(Long id, Long userId);
}
