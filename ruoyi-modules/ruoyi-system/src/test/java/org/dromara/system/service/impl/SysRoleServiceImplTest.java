package org.dromara.system.service.impl;

import org.dromara.common.core.utils.CopyUtils;
import cn.hutool.extra.spring.SpringUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.event.OnlineUserCleanEvent;
import org.springframework.context.ApplicationContext;
import java.util.List;
import org.dromara.system.api.domain.RoleDTO;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.vo.SysRoleVo;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.system.domain.SysUserRole;
import org.dromara.system.domain.SysRole;
import org.dromara.system.domain.SysRoleMenu;
import org.dromara.system.domain.bo.SysRoleBo;
import org.dromara.system.mapper.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SysRoleServiceImplTest {

    private final SysRoleMapper roles = mock(SysRoleMapper.class);
    private final SysRoleMenuMapper menus = mock(SysRoleMenuMapper.class, RETURNS_DEEP_STUBS);
    private final SysRoleDeptMapper depts = mock(SysRoleDeptMapper.class, RETURNS_DEEP_STUBS);
    private final SysUserRoleMapper users = mock(SysUserRoleMapper.class);
    private final SysRoleServiceImpl service = new SysRoleServiceImpl(roles, menus, users, depts, mock());
    private final SysRoleBo bo = new SysRoleBo();
    private final SysRole role = new SysRole();

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void emptyUserSelectionChangesNoAssignments(boolean grant) {
        var context = mock(ApplicationContext.class);
        try (var login = mockStatic(LoginHelper.class); var spring = mockStatic(SpringUtils.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1L);
            spring.when(SpringUtils::context).thenReturn(context);
            var ids = List.<Long>of();
            int rows = grant ? service.insertAuthUsers(9L, ids) : service.deleteAuthUsers(9L, ids);
            assertEquals(0, rows);
            verifyNoInteractions(users, context);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void grantsNotifySelectedUsersOnlyAfterSuccessfulWrite(boolean saved) {
        var context = mock(ApplicationContext.class);
        var normal = new SysRoleVo();
        normal.setRoleId(9L);
        when(roles.selectRoleById(9L)).thenReturn(normal);
        var ids = List.of(12L, 13L);
        when(users.insertBatch(anyList())).thenReturn(saved);
        try (var login = mockStatic(LoginHelper.class); var spring = mockStatic(SpringUtils.class)) {
            login.when(LoginHelper::getUserId).thenReturn(1L);
            spring.when(SpringUtils::context).thenReturn(context);
            assertEquals(saved ? 2 : 0, service.insertAuthUsers(9L, ids));
            if (saved) {
                verify(context).publishEvent(OnlineUserCleanEvent.byUsers(ids));
            } else {
                verifyNoInteractions(context);
            }
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void selectionContainingCurrentAccountRejectsEntireChange(boolean grant) {
        var normal = new SysRoleVo();
        normal.setRoleId(9L);
        when(roles.selectRoleById(9L)).thenReturn(normal);
        var ids = List.of(12L, 13L);
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(13L);
            assertThrows(ServiceException.class, () -> {
                if (grant) {
                    service.insertAuthUsers(9L, ids);
                } else {
                    service.deleteAuthUsers(9L, ids);
                }
            });
            verifyNoInteractions(users);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"id", "key", "invisible"})
    void rejectsProtectedOrInaccessibleRoleChanges(String reason) {
        Long id = "id".equals(reason) ? SystemConstants.SUPER_ADMIN_ROLE_ID : 9L;
        if (!"invisible".equals(reason)) {
            var protectedRole = new SysRoleVo();
            protectedRole.setRoleId(id);
            protectedRole.setRoleKey("key".equals(reason) ? SystemConstants.SUPER_ADMIN_ROLE_KEY : "other");
            assertFalse(protectedRole.isEditable());
            when(roles.selectRoleById(id)).thenReturn(protectedRole);
        }
        var link = new SysUserRole();
        link.setRoleId(id);
        link.setUserId(12L);
        assertThrows(ServiceException.class, () -> service.insertAuthUsers(id, List.of(12L)));
        assertThrows(ServiceException.class, () -> service.deleteAuthUsers(id, List.of(12L)));
        assertThrows(ServiceException.class, () -> service.deleteAuthUser(link));
        verifyNoInteractions(users);
    }

    @Test
    void zeroInsertedRolesCannotCreateMenuLinks() {
        bo.setMenuIds(new Long[0]);
        assertEquals(0, save(true));
        verifyNoInteractions(menus);
    }

    @Test
    void zeroUpdatedRolesCannotReplaceLinks() {
        bo.setMenuIds(new Long[0]);
        bo.setDeptIds(new Long[0]);
        assertEquals(0, save(false));
        verifyNoInteractions(menus, depts);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void failedLinkBatchAbortsPermissionUpdate(boolean failMenu) {
        bo.setMenuIds(new Long[]{5L});
        bo.setDeptIds(new Long[]{6L});
        when(roles.updateById(any(SysRole.class))).thenReturn(1);
        when(menus.insertBatch(anyList())).thenReturn(!failMenu);
        when(depts.insertBatch(anyList())).thenReturn(failMenu);
        assertThrows(ServiceException.class, () -> save(false));
        if (failMenu) {
            verifyNoInteractions(depts);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void rejectExcessiveGrantsBeforeWriting(boolean create) {
        var operator = new LoginUser();
        var department = new RoleDTO();
        department.setRoleId(7L);
        department.setStatus("0");
        department.setDataScope("3");
        operator.setDeptId(8L);
        operator.setRoles(List.of(department));
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getLoginUser).thenReturn(operator);
            var menuQuery = menus.lambda();
            when(menuQuery.in(any(), anyCollection())).thenReturn(menuQuery);
            when(menuQuery.list()).thenReturn(List.of());
            var deptQuery = depts.lambda();
            when(deptQuery.in(any(), anyCollection())).thenReturn(deptQuery);
            when(deptQuery.list()).thenReturn(List.of());
            Runnable saveRole = () -> {
                if (create) {
                    service.insertRole(bo);
                } else {
                    service.updateRolePermission(bo);
                }
            };
            bo.setMenuIds(new Long[0]);
            bo.setDataScope("1");
            assertThrows(ServiceException.class, saveRole::run);
            bo.setDataScope("2");
            bo.setDeptIds(new Long[]{9L});
            assertThrows(ServiceException.class, saveRole::run);
            bo.setDataScope("3");
            bo.setMenuIds(new Long[]{10L});
            assertThrows(ServiceException.class, saveRole::run);
            var other = new RoleDTO();
            other.setStatus("0");
            other.setDataScope("1");
            other.setRoleId(11L);
            operator.setRoles(List.of(department, other));
            var link = new SysRoleMenu();
            link.setMenuId(10L);
            link.setRoleId(7L);
            when(menuQuery.list()).thenReturn(List.of(link));
            bo.setDataScope("1");
            assertThrows(ServiceException.class, saveRole::run);
            verifyNoInteractions(roles);
        }
    }

    @Test
    void cannotReplaceOwnRoles() {
        var accounts = new SysUserServiceImpl(mock(), mock(), roles, mock(), users, mock());
        try (var login = mockStatic(LoginHelper.class)) {
            login.when(LoginHelper::getUserId).thenReturn(8L);
            when(roles.selectRoleCount(List.of(7L))).thenReturn(1L);
            assertThrows(ServiceException.class, () -> accounts.insertUserAuth(8L, new Long[]{7L}));
            verifyNoInteractions(users);
        }
    }

    private int save(boolean create) {
        var menuQuery = menus.lambda();
        var deptQuery = depts.lambda();
        when(menuQuery.eq(any(), any())).thenReturn(menuQuery);
        when(deptQuery.eq(any(), any())).thenReturn(deptQuery);
        clearInvocations(menus, depts);
        bo.setDataScope(create ? "5" : "2");
        role.setRoleId(2L);
        bo.setRoleId(2L);
        try (var login = mockStatic(LoginHelper.class); var spring = mockStatic(SpringUtil.class); var mapping = mockStatic(CopyUtils.class)) {
            login.when(LoginHelper::isSuperAdmin).thenReturn(true);
            mapping.when(() -> CopyUtils.copy(bo, SysRole.class)).thenReturn(role);
            return create ? service.insertRole(bo) : service.updateRolePermission(bo);
        }
    }
}
