package org.dromara.common.excel.core;

import cn.hutool.core.lang.tree.Tree;
import org.dromara.common.core.service.CommonDeptService;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.TreeBuildUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Excel 部门下拉选项数据源
 *
 * @author AprilWind
 */
@Component
public class DeptExcelOptions implements ExcelOptionsProvider {

    /**
     * 获取下拉选项数据
     *
     * @return 下拉选项列表
     */
    @Override
    public Set<String> getOptions() {
        CommonDeptService deptService = SpringUtils.getBean(CommonDeptService.class);
        List<Tree<Long>> trees = deptService.selectDeptTreeList();
        return TreeBuildUtils.buildTreeNodeMap(trees, "/", Tree::getName).keySet();
    }

}
