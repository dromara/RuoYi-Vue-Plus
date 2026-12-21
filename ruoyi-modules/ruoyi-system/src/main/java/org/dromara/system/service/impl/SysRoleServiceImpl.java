package org.dromara.system.service.impl;

import org.dromara.common.core.utils.CopyUtils;
import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.stp.StpUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.constant.CacheNames;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.core.utils.StreamUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.ThreadUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.common.mybatis.enums.DataScopeType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.api.RoleService;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.SysRole;
import org.dromara.system.domain.SysRoleDept;
import org.dromara.system.domain.SysRoleMenu;
import org.dromara.system.domain.SysUserRole;
import org.dromara.system.domain.bo.SysRoleBo;
import org.dromara.system.domain.vo.SysRoleVo;
import org.dromara.system.event.OnlineUserCleanEvent;
import org.dromara.system.mapper.SysDeptMapper;
import org.dromara.system.mapper.SysRoleDeptMapper;
import org.dromara.system.mapper.SysRoleMapper;
import org.dromara.system.mapper.SysRoleMenuMapper;
import org.dromara.system.mapper.SysUserRoleMapper;
import org.dromara.system.service.ISysRoleService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 角色 业务层处理
 *
 * @author Lion Li
 */
@RequiredArgsConstructor
@Service
public class SysRoleServiceImpl implements ISysRoleService, RoleService {

    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysRoleDeptMapper roleDeptMapper;
    private final SysDeptMapper deptMapper;

    /**
     * 分页查询角色列表
     *
     * @param role      查询条件
     * @param pageQuery 分页参数
     * @return 角色分页列表
     */
    @Override
    public PageResult<SysRoleVo> selectPageRoleList(SysRoleBo role, PageQuery pageQuery) {
        Page<SysRoleVo> page = roleMapper.selectPageRoleList(pageQuery.build(), this.buildQueryWrapper(role));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    /**
     * 根据条件查询角色数据
     *
     * @param role 角色信息
     * @return 角色数据集合信息
     */
    @Override
    public List<SysRoleVo> selectRoleList(SysRoleBo role) {
        return roleMapper.selectRoleList(this.buildQueryWrapper(role));
    }

    /**
     * 构造角色列表查询条件。
     *
     * @param bo 角色筛选条件
     * @return 包含名称、权限字符、状态和创建时间区间的查询包装器
     */
    private Wrapper<SysRole> buildQueryWrapper(SysRoleBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(SysRole.class)
            .eqIfPresent(SysRole::getRoleId, bo.getRoleId())
            .likeIfText(SysRole::getRoleName, bo.getRoleName())
            .eqIfText(SysRole::getStatus, bo.getStatus())
            .likeIfText(SysRole::getRoleKey, bo.getRoleKey())
            .betweenParams(SysRole::getCreateTime, params, "beginTime", "endTime")
            .orderByAsc(SysRole::getRoleSort, SysRole::getCreateTime)
            .build();
    }

    /**
     * 根据用户ID查询角色
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    @Override
    public List<SysRoleVo> selectRolesByUserId(Long userId) {
        return roleMapper.selectRolesByUserId(userId);
    }

    /**
     * 根据用户ID查询角色列表(包含被授权状态)
     *
     * @param userId 用户ID
     * @return 角色列表
     */
    @Override
    public List<SysRoleVo> selectRolesAuthByUserId(Long userId) {
        List<SysRoleVo> userRoles = roleMapper.selectRolesByUserId(userId);
        List<SysRoleVo> roles = selectRoleAll();
        // 使用HashSet提高查找效率
        Set<Long> userRoleIds = StreamUtils.toSet(userRoles, SysRoleVo::getRoleId);
        for (SysRoleVo role : roles) {
            if (userRoleIds.contains(role.getRoleId())) {
                role.setFlag(true);
            }
        }
        return roles;
    }

    /**
     * 根据用户ID查询权限
     *
     * @param userId 用户ID
     * @return 权限列表
     */
    @Override
    public Set<String> selectRolePermissionByUserId(Long userId) {
        List<SysRoleVo> perms = roleMapper.selectRolesByUserId(userId);
        Set<String> permsSet = new HashSet<>();
        for (SysRoleVo perm : perms) {
            if (ObjectUtil.isNotNull(perm)) {
                permsSet.addAll(StringUtils.splitList(perm.getRoleKey().trim()));
            }
        }
        return permsSet;
    }

    /**
     * 查询所有角色
     *
     * @return 角色列表
     */
    @Override
    public List<SysRoleVo> selectRoleAll() {
        return this.selectRoleList(new SysRoleBo());
    }

    /**
     * 根据用户ID获取角色选择框列表
     *
     * @param userId 用户ID
     * @return 选中角色ID列表
     */
    @Override
    public List<Long> selectRoleListByUserId(Long userId) {
        List<SysRoleVo> list = roleMapper.selectRolesByUserId(userId);
        return StreamUtils.toList(list, SysRoleVo::getRoleId);
    }

    /**
     * 通过角色ID查询角色
     *
     * @param roleId 角色ID
     * @return 角色对象信息
     */
    @Override
    public SysRoleVo selectRoleById(Long roleId) {
        return roleMapper.selectRoleById(roleId);
    }

    /**
     * 通过角色ID串查询角色
     *
     * @param roleIds 角色ID串
     * @return 角色列表信息
     */
    @Override
    public List<SysRoleVo> selectRoleByIds(Collection<Long> roleIds) {
        return roleMapper.selectRoleList(roleMapper.lambda()
            .eq(SysRole::getStatus, SystemConstants.NORMAL)
            .inIfNotEmpty(SysRole::getRoleId, roleIds)
            .build());
    }

    /**
     * 校验角色名称是否唯一
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    public boolean checkRoleNameUnique(SysRoleBo role) {
        boolean exist = roleMapper.lambda()
            .eq(SysRole::getRoleName, role.getRoleName())
            .neIfPresent(SysRole::getRoleId, role.getRoleId())
            .exists();
        return !exist;
    }

    /**
     * 校验角色权限是否唯一
     *
     * @param role 角色信息
     * @return 结果
     */
    @Override
    public boolean checkRoleKeyUnique(SysRoleBo role) {
        boolean exist = roleMapper.lambda()
            .eq(SysRole::getRoleKey, role.getRoleKey())
            .neIfPresent(SysRole::getRoleId, role.getRoleId())
            .exists();
        return !exist;
    }

    /**
     * 校验角色是否允许操作
     *
     * @param role 角色信息
     */
    @Override
    public void checkRoleAllowed(SysRoleBo role) {
        if (ObjectUtil.isNotNull(role.getRoleId()) && SystemConstants.SUPER_ADMIN_ROLE_ID.equals(role.getRoleId())) {
            throw new ServiceException("不允许操作超级管理员角色");
        }
        String[] keys = new String[]{SystemConstants.SUPER_ADMIN_ROLE_KEY};
        // 新增不允许使用 管理员标识符
        if (ObjectUtil.isNull(role.getRoleId())
            && StringUtils.equalsAny(role.getRoleKey(), keys)) {
            throw new ServiceException("不允许使用系统内置管理员角色标识符!");
        }
        // 修改不允许修改 管理员标识符
        if (ObjectUtil.isNotNull(role.getRoleId())) {
            SysRole sysRole = roleMapper.selectById(role.getRoleId());
            // 如果标识符不相等 判断为修改了管理员标识符
            if (!StringUtils.equals(sysRole.getRoleKey(), role.getRoleKey())) {
                if (StringUtils.equalsAny(sysRole.getRoleKey(), keys)) {
                    throw new ServiceException("不允许修改系统内置管理员角色标识符!");
                } else if (StringUtils.equalsAny(role.getRoleKey(), keys)) {
                    throw new ServiceException("不允许使用系统内置管理员角色标识符!");
                }
            }
        }
    }

    /**
     * 校验角色是否有数据权限
     *
     * @param roleId 角色id
     */
    @Override
    public void checkRoleDataScope(Long roleId) {
        if (ObjectUtil.isNull(roleId)) {
            return;
        }
        this.checkRoleDataScope(Collections.singletonList(roleId));
    }

    /**
     * 校验角色是否有数据权限
     *
     * @param roleIds 角色ID列表（支持传单个ID）
     */
    @Override
    public void checkRoleDataScope(Collection<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds) || LoginHelper.isSuperAdmin()) {
            return;
        }
        long count = roleMapper.selectRoleCount(roleIds);
        if (count != roleIds.size()) {
            throw new ServiceException("没有权限访问部分角色数据！");
        }
    }

    /**
     * 通过角色ID查询角色使用数量
     *
     * @param roleId 角色ID
     * @return 结果
     */
    @Override
    public long countUserRoleByRoleId(Long roleId) {
        return userRoleMapper.lambda().eq(SysUserRole::getRoleId, roleId).count();
    }

    /**
     * 新增保存角色信息
     *
     * @param bo 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int insertRole(SysRoleBo bo) {
        if (StringUtils.isBlank(bo.getDataScope())) {
            bo.setDataScope(DataScopeType.SELF.getCode());
        }
        checkRoleGrant(bo);
        SysRole role = CopyUtils.copy(bo, SysRole.class);
        // 新增角色信息
        if (roleMapper.insert(role) == 0) {
            return 0;
        }
        bo.setRoleId(role.getRoleId());
        if (DataScopeType.CUSTOM.getCode().equals(bo.getDataScope())) {
            insertRoleDept(bo);
        }
        return insertRoleMenu(bo);
    }

    /**
     * 校验可委派的菜单和数据范围。部门树和自定义范围按实际部门 ID 校验。
     *
     * @param bo 待保存的角色权限
     */
    private void checkRoleGrant(SysRoleBo bo) {
        DataScopeType target = DataScopeType.findCode(bo.getDataScope());
        if (target == null || bo.getMenuIds() == null) {
            throw new ServiceException("请指定有效的数据范围和菜单权限");
        }
        if (target != DataScopeType.CUSTOM) {
            bo.setDeptIds(new Long[0]);
        } else if (bo.getDeptIds() == null) {
            throw new ServiceException("请指定自定义部门范围");
        }
        if (LoginHelper.isSuperAdmin()) {
            return;
        }
        LoginUser user = LoginHelper.getLoginUser();
        if (user == null || CollUtil.isEmpty(user.getRoles())) {
            throw new ServiceException("没有角色授权权限");
        }
        List<RoleDTO> roles = user.getRoles().stream()
            .filter(r -> SystemConstants.NORMAL.equals(r.getStatus())).toList();
        if (roles.isEmpty()) {
            throw new ServiceException("没有角色授权权限");
        }
        List<Long> roleIds = StreamUtils.toList(roles, RoleDTO::getRoleId);
        Map<Long, List<SysRoleMenu>> byMenu = Map.of();
        if (bo.getMenuIds().length > 0) {
            List<SysRoleMenu> menus = roleMenuMapper.lambda().in(SysRoleMenu::getRoleId, roleIds).list();
            byMenu = StreamUtils.groupByKey(menus, SysRoleMenu::getMenuId);
            if (!byMenu.keySet().containsAll(Arrays.asList(bo.getMenuIds()))) {
                throw new ServiceException("不能授予超出自身权限的菜单");
            }
        }
        Map<Long, List<SysRoleDept>> custom = Map.of();
        List<Long> treeIds = List.of();
        if (target == DataScopeType.CUSTOM) {
            custom = StreamUtils.groupByKey(roleDeptMapper.lambda().in(SysRoleDept::getRoleId, roleIds).list(),
                SysRoleDept::getRoleId);
            if (user.getDeptId() != null && roles.stream().anyMatch(r ->
                DataScopeType.DEPT_AND_CHILD.getCode().equals(r.getDataScope())
                    || DataScopeType.DEPT_AND_CHILD_OR_SELF.getCode().equals(r.getDataScope()))) {
                treeIds = deptMapper.selectDeptAndChildById(user.getDeptId());
            }
        }
        if (bo.getMenuIds().length == 0) {
            checkGrantScope(target, roles, bo.getDeptIds(), user.getDeptId(), treeIds, custom);
        }
        // 每个菜单只合并持有该菜单的角色范围，避免跨角色拼接权限。
        for (Long menuId : bo.getMenuIds()) {
            Set<Long> owners = StreamUtils.toSet(byMenu.get(menuId), SysRoleMenu::getRoleId);
            checkGrantScope(target, roles.stream().filter(r -> owners.contains(r.getRoleId())).toList(),
                bo.getDeptIds(), user.getDeptId(), treeIds, custom);
        }
    }

    /**
     * 按当前菜单对应的角色集合校验数据范围。
     */
    private void checkGrantScope(DataScopeType target, List<RoleDTO> roles, Long[] deptIds, Long deptId,
                                 List<Long> treeIds, Map<Long, List<SysRoleDept>> custom) {
        Set<String> scopes = StreamUtils.toSet(roles, RoleDTO::getDataScope);
        if (scopes.contains(DataScopeType.ALL.getCode()) || target == DataScopeType.SELF) {
            return;
        }
        boolean tree = scopes.contains(DataScopeType.DEPT_AND_CHILD.getCode())
            || scopes.contains(DataScopeType.DEPT_AND_CHILD_OR_SELF.getCode());
        boolean dept = tree || scopes.contains(DataScopeType.DEPT.getCode());
        boolean allowed = switch (target) {
            case DEPT -> dept;
            case DEPT_AND_CHILD -> tree;
            case DEPT_AND_CHILD_OR_SELF -> tree && (scopes.contains(target.getCode())
                || scopes.contains(DataScopeType.SELF.getCode()));
            case CUSTOM -> {
                Set<Long> ids = new HashSet<>();
                if (tree) {
                    ids.addAll(treeIds);
                } else if (dept && deptId != null) {
                    ids.add(deptId);
                }
                for (RoleDTO role : roles) {
                    if (DataScopeType.CUSTOM.getCode().equals(role.getDataScope())) {
                        custom.getOrDefault(role.getRoleId(), List.of()).forEach(link -> ids.add(link.getDeptId()));
                    }
                }
                yield ids.containsAll(Arrays.asList(deptIds));
            }
            default -> false;
        };
        if (!allowed) {
            throw new ServiceException("不能授予超出自身权限的数据范围");
        }
    }

    /**
     * 修改角色基础信息（不更新菜单与数据权限）。
     *
     * @param bo 角色信息
     * @return 结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateRoleBaseInfo(SysRoleBo bo) {
        SysRole role = CopyUtils.copy(bo, SysRole.class);

        role.setDataScope(null);
        role.setMenuCheckStrictly(null);
        role.setDeptCheckStrictly(null);
        if (SystemConstants.DISABLE.equals(role.getStatus()) && this.countUserRoleByRoleId(role.getRoleId()) > 0) {
            throw new ServiceException("角色已分配，不能禁用!");
        }
        // 仅更新角色基础字段，避免影响权限分配。
        return roleMapper.updateById(role);
    }

    /**
     * 修改角色权限信息（菜单权限 + 数据权限）。
     *
     * @param bo 角色权限参数
     * @return 结果
     */
    @CacheEvict(cacheNames = CacheNames.SYS_ROLE_CUSTOM, key = "#bo.roleId")
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int updateRolePermission(SysRoleBo bo) {
        checkRoleGrant(bo);
        SysRole role = new SysRole();
        role.setRoleId(bo.getRoleId());
        role.setDataScope(bo.getDataScope());
        role.setMenuCheckStrictly(bo.getMenuCheckStrictly());
        role.setDeptCheckStrictly(bo.getDeptCheckStrictly());
        // 更新权限相关配置字段（数据范围、树联动）。
        if (roleMapper.updateById(role) == 0) {
            return 0;
        }
        // 先清理旧菜单权限，再重建。
        roleMenuMapper.lambda().eq(SysRoleMenu::getRoleId, role.getRoleId()).delete();
        insertRoleMenu(bo);
        // 先清理旧数据权限，再按当前配置重建。
        roleDeptMapper.lambda().eq(SysRoleDept::getRoleId, role.getRoleId()).delete();
        return insertRoleDept(bo);
    }

    /**
     * 修改角色状态
     *
     * @param roleId 角色ID
     * @param status 角色状态
     * @return 结果
     */
    @Override
    public int updateRoleStatus(Long roleId, String status) {
        if (SystemConstants.DISABLE.equals(status) && this.countUserRoleByRoleId(roleId) > 0) {
            throw new ServiceException("角色已分配，不能禁用!");
        }
        return roleMapper.lambda()
            .set(SysRole::getStatus, status)
            .eq(SysRole::getRoleId, roleId)
            .updateCount();
    }


    /**
     * 新增角色菜单信息
     *
     * @param role 角色对象
     */
    private int insertRoleMenu(SysRoleBo role) {
        int rows = 1;
        // 新增用户与角色管理
        List<SysRoleMenu> list = new ArrayList<>();
        for (Long menuId : role.getMenuIds()) {
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(role.getRoleId());
            rm.setMenuId(menuId);
            list.add(rm);
        }
        if (CollUtil.isNotEmpty(list)) {
            if (!roleMenuMapper.insertBatch(list)) {
                throw new ServiceException("保存角色菜单关联失败");
            }
            rows = list.size();
        }
        return rows;
    }

    /**
     * 新增角色部门信息(数据权限)
     *
     * @param role 角色对象
     */
    private int insertRoleDept(SysRoleBo role) {
        int rows = 1;
        // 新增角色与部门（数据权限）管理
        List<SysRoleDept> list = new ArrayList<>();
        for (Long deptId : role.getDeptIds()) {
            SysRoleDept rd = new SysRoleDept();
            rd.setRoleId(role.getRoleId());
            rd.setDeptId(deptId);
            list.add(rd);
        }
        if (CollUtil.isNotEmpty(list)) {
            if (!roleDeptMapper.insertBatch(list)) {
                throw new ServiceException("保存角色部门关联失败");
            }
            rows = list.size();
        }
        return rows;
    }

    /**
     * 通过角色ID删除角色
     *
     * @param roleId 角色ID
     * @return 结果
     */
    @CacheEvict(cacheNames = CacheNames.SYS_ROLE_CUSTOM, key = "#roleId")
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteRoleById(Long roleId) {
        // 删除角色与菜单关联
        roleMenuMapper.lambda().eq(SysRoleMenu::getRoleId, roleId).delete();
        // 删除角色与部门关联
        roleDeptMapper.lambda().eq(SysRoleDept::getRoleId, roleId).delete();
        return roleMapper.deleteById(roleId);
    }

    /**
     * 批量删除角色信息
     *
     * @param roleIds 需要删除的角色ID
     * @return 结果
     */
    @CacheEvict(cacheNames = CacheNames.SYS_ROLE_CUSTOM, allEntries = true)
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteRoleByIds(Collection<Long> roleIds) {
        this.checkRoleDataScope(roleIds);
        List<SysRole> roles = roleMapper.selectByIds(roleIds);
        Set<Long> assignedRoleIds = new HashSet<>(userRoleMapper.lambda()
            .select(SysUserRole::getRoleId)
            .in(SysUserRole::getRoleId, roleIds)
            .list().stream().map(SysUserRole::getRoleId).toList());
        for (SysRole role : roles) {
            checkRoleAllowed(CopyUtils.copy(role, SysRoleBo.class));
            if (assignedRoleIds.contains(role.getRoleId())) {
                throw new ServiceException(String.format("%1$s已分配，不能删除!", role.getRoleName()));
            }
        }
        // 删除角色与菜单关联
        roleMenuMapper.lambda().in(SysRoleMenu::getRoleId, roleIds).delete();
        // 删除角色与部门关联
        roleDeptMapper.lambda().in(SysRoleDept::getRoleId, roleIds).delete();
        return roleMapper.deleteByIds(roleIds);
    }

    /**
     * 取消授权用户角色
     *
     * @param userRole 用户和角色关联信息
     * @return 结果
     */
    @Override
    public int deleteAuthUser(SysUserRole userRole) {
        if (LoginHelper.getUserId().equals(userRole.getUserId())) {
            throw new ServiceException("不允许修改当前用户角色!");
        }
        int rows = userRoleMapper.lambda()
            .eq(SysUserRole::getRoleId, userRole.getRoleId())
            .eq(SysUserRole::getUserId, userRole.getUserId())
            .deleteCount();
        if (rows > 0) {
            SpringUtils.context().publishEvent(OnlineUserCleanEvent.byUsers(List.of(userRole.getUserId())));
        }
        return rows;
    }

    /**
     * 批量取消授权用户角色
     *
     * @param roleId  角色ID
     * @param userIds 需要取消授权的用户数据ID
     * @return 结果
     */
    @Override
    public int deleteAuthUsers(Long roleId, Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return 0;
        }
        if (userIds.contains(LoginHelper.getUserId())) {
            throw new ServiceException("不允许修改当前用户角色!");
        }
        int rows = userRoleMapper.lambda()
            .eq(SysUserRole::getRoleId, roleId)
            .in(SysUserRole::getUserId, userIds)
            .deleteCount();
        if (rows > 0) {
            SpringUtils.context().publishEvent(OnlineUserCleanEvent.byUsers(userIds));
        }
        return rows;
    }

    /**
     * 批量选择授权用户角色
     *
     * @param roleId  角色ID
     * @param userIds 需要授权的用户数据ID
     * @return 结果
     */
    @Override
    public int insertAuthUsers(Long roleId, Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return 0;
        }
        if (userIds.contains(LoginHelper.getUserId())) {
            throw new ServiceException("不允许修改当前用户角色!");
        }
        List<SysUserRole> list = StreamUtils.toList(userIds, userId -> {
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            return ur;
        });
        if (!userRoleMapper.insertBatch(list)) {
            return 0;
        }
        SpringUtils.context().publishEvent(OnlineUserCleanEvent.byUsers(userIds));
        return list.size();
    }

    /**
     * 根据角色ID清除该角色关联的所有在线用户的登录状态（踢出在线用户）
     *
     * <p>
     * 先判断角色是否绑定用户，若无绑定则直接返回
     * 然后遍历当前所有在线Token，查找拥有该角色的用户并强制登出
     * 注意：在线用户量过大时，操作可能导致 Redis 阻塞，需谨慎调用
     * </p>
     *
     * @param roleId 角色ID
     */
    @Override
    public void cleanOnlineUserByRole(Long roleId) {
        // 如果角色未绑定用户 直接返回
        Long num = userRoleMapper.lambda().eq(SysUserRole::getRoleId, roleId).count();
        if (num == 0) {
            return;
        }
        List<String> keys = StpUtil.searchTokenValue("", 0, -1, false);
        if (CollUtil.isEmpty(keys)) {
            return;
        }
        // 角色关联的在线用户量过大会导致redis阻塞卡顿 谨慎操作
        ThreadUtils.virtualInvokeAll(keys.stream().map(key -> (Runnable) () -> {
                String token = StringUtils.substringAfterLast(key, StringUtils.COLON);
                if (StpUtil.stpLogic.getTokenActiveTimeoutByToken(token) < -1) {
                    return;
                }
                LoginUser loginUser = LoginHelper.getLoginUser(token);
                if (ObjectUtil.isNull(loginUser) || CollUtil.isEmpty(loginUser.getRoles())) {
                    return;
                }
                if (loginUser.getRoles().stream().anyMatch(r -> r.getRoleId().equals(roleId))) {
                    try {
                        StpUtil.logoutByTokenValue(token);
                    } catch (NotLoginException ignored) {
                    }
                }
            }).toArray(Runnable[]::new));
    }

    /**
     * 根据用户ID列表清除对应在线用户的登录状态（踢出指定用户）
     *
     * <p>
     * 遍历当前所有在线Token，匹配用户ID列表中的用户，强制登出
     * 注意：在线用户量过大时，操作可能导致 Redis 阻塞，需谨慎调用
     * </p>
     *
     * @param userIds 需要清除的用户ID列表
     */
    @Override
    public void cleanOnlineUser(Collection<Long> userIds) {
        if (CollUtil.isEmpty(userIds)) {
            return;
        }
        Set<Long> userIdSet = new HashSet<>(userIds);
        List<String> keys = StpUtil.searchTokenValue("", 0, -1, false);
        if (CollUtil.isEmpty(keys)) {
            return;
        }
        // 角色关联的在线用户量过大会导致redis阻塞卡顿 谨慎操作
        ThreadUtils.virtualInvokeAll(keys.stream().map(key -> (Runnable) () -> {
                String token = StringUtils.substringAfterLast(key, StringUtils.COLON);
                if (StpUtil.stpLogic.getTokenActiveTimeoutByToken(token) < -1) {
                    return;
                }
                LoginUser loginUser = LoginHelper.getLoginUser(token);
                if (ObjectUtil.isNull(loginUser)) {
                    return;
                }
                if (userIdSet.contains(loginUser.getUserId())) {
                    try {
                        StpUtil.logoutByTokenValue(token);
                    } catch (NotLoginException ignored) {
                    }
                }
            }).toArray(Runnable[]::new));
    }

    /**
     * 根据角色 ID 列表查询角色名称映射关系
     *
     * @param roleIds 角色 ID 列表
     * @return Map，其中 key 为角色 ID，value 为对应的角色名称
     */
    @Override
    public Map<Long, String> selectRoleNamesByIds(Collection<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds)) {
            return Collections.emptyMap();
        }
        List<SysRole> list = roleMapper.lambda()
            .select(SysRole::getRoleId, SysRole::getRoleName)
            .in(SysRole::getRoleId, roleIds)
            .list();
        return StreamUtils.toMap(list, SysRole::getRoleId, SysRole::getRoleName);
    }

    /**
     * 根据角色ID查询角色信息
     *
     * @param roleId 角色ID
     * @return 角色信息
     */
    @Override
    public RoleDTO selectById(Long roleId) {
        if (roleId == null) {
            return null;
        }
        SysRoleVo role = roleMapper.selectRoleById(roleId);
        return CopyUtils.copy(role, RoleDTO.class);
    }

    /**
     * 根据ID集合查询角色
     *
     * @param roleIds 角色ID 集合
     * @return 查询范围内的角色列表
     */
    @Override
    public List<RoleDTO> selectListByIds(Collection<Long> roleIds) {
        if (CollUtil.isEmpty(roleIds)) {
            return List.of();
        }
        List<SysRoleVo> list = roleMapper.selectRoleList(roleMapper.lambda()
            .select(SysRole::getRoleId, SysRole::getRoleName, SysRole::getRoleKey,
                SysRole::getDataScope, SysRole::getStatus)
            .in(SysRole::getRoleId, roleIds)
            .build());
        return CopyUtils.copy(list, RoleDTO.class);
    }

    /**
     * 查询用户关联的角色
     *
     * @param userId 用户ID
     * @return 用户关联的角色列表
     */
    @Override
    public List<RoleDTO> selectListByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }
        List<SysRoleVo> list = selectRolesByUserId(userId);
        return CopyUtils.copy(list, RoleDTO.class);
    }

}
