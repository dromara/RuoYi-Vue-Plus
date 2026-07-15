package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.domain.vo.SysDeptVo;
import org.dromara.system.service.ISysDeptService;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * GIS所属园区部门解析器。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Component
public class GisParkDeptResolver {

    private static final String REGION_DEPT_CATEGORY = "region";

    private final ISysDeptService sysDeptService;

    /**
     * 解析当前登录用户对应的所属园区部门ID。
     *
     * @return 所属园区部门ID
     */
    public Long resolveCurrentParkDeptId() {
        Long currentDeptId = LoginHelper.getDeptId();
        if (currentDeptId == null) {
            throw new ServiceException("当前登录用户部门为空，无法确定所属园区");
        }
        if (isRegion(LoginHelper.getDeptCategory())) {
            return currentDeptId;
        }
        return resolveRegionDeptId(currentDeptId);
    }

    /**
     * 从指定部门开始向上查找最近的园区部门。
     *
     * @param deptId 起始部门ID
     * @return 园区部门ID
     */
    private Long resolveRegionDeptId(Long deptId) {
        Set<Long> visitedDeptIds = new HashSet<>();
        Long cursor = deptId;
        while (cursor != null && visitedDeptIds.add(cursor)) {
            SysDeptVo dept = sysDeptService.selectDeptById(cursor);
            if (dept == null) {
                break;
            }
            if (isRegion(dept.getDeptCategory())) {
                return dept.getDeptId();
            }
            if (Objects.equals(cursor, dept.getParentId())) {
                break;
            }
            cursor = dept.getParentId();
        }
        throw new ServiceException("当前登录部门未归属园区，无法导入GIS数据");
    }

    /**
     * 判断部门类别是否为园区。
     *
     * @param deptCategory 部门类别编码
     * @return true 表示园区部门
     */
    private boolean isRegion(String deptCategory) {
        return REGION_DEPT_CATEGORY.equalsIgnoreCase(deptCategory);
    }
}
