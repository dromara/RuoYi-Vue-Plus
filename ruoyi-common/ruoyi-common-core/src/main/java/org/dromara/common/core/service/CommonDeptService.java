package org.dromara.common.core.service;

import cn.hutool.core.lang.tree.Tree;

import java.util.List;

/**
 *
 * @author LiuHao
 */
public interface CommonDeptService {

    /**
     * 查询部门树结构信息
     *
     * @return 部门树信息集合
     */
    List<Tree<Long>> selectDeptTreeList();

}
