package org.dromara.system;

import org.dromara.common.core.utils.CopyUtils;
import org.dromara.common.core.domain.dto.DictDataDTO;
import org.dromara.common.core.domain.dto.DictTypeDTO;
import org.dromara.system.api.domain.DeptDTO;
import org.dromara.system.api.domain.OssDTO;
import org.dromara.system.api.domain.PostDTO;
import org.dromara.system.api.domain.UserDTO;
import org.dromara.common.log.event.OperLogEvent;
import org.dromara.system.domain.*;
import org.dromara.system.domain.bo.*;
import org.dromara.system.domain.vo.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.BeanWrapperImpl;

import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class SystemMappingContractTest {

    private static Stream<Arguments> dtoPairs() {
        return Stream.of(
            Arguments.of(SysDept.class, DeptDTO.class),
            Arguments.of(SysDeptVo.class, DeptDTO.class),
            Arguments.of(SysDictTypeVo.class, DictTypeDTO.class),
            Arguments.of(SysDictDataVo.class, DictDataDTO.class),
            Arguments.of(SysOssVo.class, OssDTO.class),
            Arguments.of(SysPost.class, PostDTO.class),
            Arguments.of(SysPostVo.class, PostDTO.class),
            Arguments.of(SysUser.class, UserDTO.class),
            Arguments.of(SysUserVo.class, UserDTO.class));
    }

    @ParameterizedTest
    @MethodSource("dtoPairs")
    void matchesHutoolDtoCopies(Class<?> sourceType, Class<?> targetType) throws Exception {
        Object source = sourceType.getConstructor().newInstance();
        var bean = new BeanWrapperImpl(source);
        for (var property : bean.getPropertyDescriptors()) {
            if (property.getWriteMethod() == null) {
                continue;
            }
            String name = property.getName();
            if (property.getPropertyType() == String.class) {
                bean.setPropertyValue(name, name);
            } else if (property.getPropertyType() == Long.class) {
                bean.setPropertyValue(name, (long) name.hashCode());
            } else if (property.getPropertyType() == java.time.LocalDateTime.class) {
                bean.setPropertyValue(name, java.time.LocalDateTime.of(2026, 1, 1, 12, 30));
            }
        }
        Object expected = cn.hutool.core.bean.BeanUtil.toBean(source, targetType);
        assertEquals(expected, CopyUtils.copy(source, targetType));
        assertEquals(expected, CopyUtils.copy(java.util.List.of(source), targetType).getFirst());
    }

    @Test
    void copiesOperationLogEventToBoForRecordOper() {
        OperLogEvent event = new OperLogEvent();
        event.setOperId(1L);
        event.setTitle("库存审核");
        event.setBusinessType(2);
        event.setBusinessTypes(new Integer[]{1, 2});
        event.setMethod("review");
        event.setRequestMethod("POST");
        event.setOperatorType(1);
        event.setOperName("auditor");
        event.setUserId(3L);
        event.setDeptId(4L);
        event.setDeptName("仓库");
        event.setClientKey("web");
        event.setDeviceType("pc");
        event.setBrowser("Firefox");
        event.setOs("Linux");
        event.setOperUrl("/review");
        event.setOperIp("192.0.2.10");
        event.setOperLocation("上海");
        event.setOperParam("id=5");
        event.setJsonResult("{}");
        event.setStatus(1);
        event.setErrorMsg("审核失败");
        event.setOperTime(java.time.LocalDateTime.of(2026, 1, 1, 12, 30));
        event.setCostTime(42L);

        SysOperLogBo actual = CopyUtils.copy(event, SysOperLogBo.class);
        var source = new BeanWrapperImpl(event);
        var target = new BeanWrapperImpl(actual);
        for (var property : source.getPropertyDescriptors()) {
            String name = property.getName();
            if (!name.equals("class") && property.getReadMethod() != null) {
                assertTrue(java.util.Objects.deepEquals(source.getPropertyValue(name), target.getPropertyValue(name)), name);
            }
        }
        assertEquals(Map.of(), actual.getParams());
    }

    @Test
    void copiesOperationLogBoToEvent() {
        SysOperLogBo source = new SysOperLogBo();
        source.setTitle("库存审核");
        source.setBusinessType(2);
        source.setBusinessTypes(new Integer[]{1, 2});
        source.setRequestMethod("POST");
        source.setOperName("auditor");
        source.setOperIp("192.0.2.10");
        source.setCostTime(42L);

        OperLogEvent target = CopyUtils.copy(source, OperLogEvent.class);

        assertEquals(source.getTitle(), target.getTitle());
        assertEquals(source.getBusinessType(), target.getBusinessType());
        assertArrayEquals(source.getBusinessTypes(), target.getBusinessTypes());
        assertEquals(source.getRequestMethod(), target.getRequestMethod());
        assertEquals(source.getOperName(), target.getOperName());
        assertEquals(source.getOperIp(), target.getOperIp());
        assertEquals(source.getCostTime(), target.getCostTime());
    }

    private static Stream<Arguments> records() {
        return Stream.of(
            Arguments.of(SysClientBo.class, SysClient.class, SysClientVo.class,
                Map.of("clientKey", "mobile", "deviceType", "android", "ipWhitelist", "192.0.2.1")),
            Arguments.of(SysConfigBo.class, SysConfig.class, SysConfigVo.class,
                Map.of("configKey", "sys.account.enabled", "configValue", "true")),
            Arguments.of(SysDeptBo.class, SysDept.class, SysDeptVo.class,
                Map.of("deptId", 21L, "parentId", 12L, "deptName", "仓储")),
            Arguments.of(SysDictDataBo.class, SysDictData.class, SysDictDataVo.class,
                Map.of("dictLabel", "启用", "dictValue", "0", "dictType", "sys_status")),
            Arguments.of(SysDictTypeBo.class, SysDictType.class, SysDictTypeVo.class,
                Map.of("dictName", "状态", "dictType", "sys_status")),
            Arguments.of(SysLoginInfoBo.class, SysLoginInfo.class, SysLoginInfoVo.class,
                Map.of("userName", "operator", "ipaddr", "192.0.2.1", "browser", "Firefox")),
            Arguments.of(SysMenuBo.class, SysMenu.class, SysMenuVo.class,
                Map.of("parentId", 52L, "path", "stock", "perms", "stock:list")),
            Arguments.of(SysNoticeBo.class, SysNotice.class, SysNoticeVo.class,
                Map.of("noticeTitle", "版本更新", "noticeType", "1")),
            Arguments.of(SysOperLogBo.class, SysOperLog.class, SysOperLogVo.class,
                Map.of("title", "调拨", "operName", "auditor", "requestMethod", "POST")),
            Arguments.of(SysOssBo.class, SysOss.class, SysOssVo.class,
                Map.of("originalName", "合同.pdf", "fileName", "2026/contract.pdf", "service", "archive")),
            Arguments.of(SysOssConfigBo.class, SysOssConfig.class, SysOssConfigVo.class,
                Map.of("configKey", "archive", "bucketName", "contracts")),
            Arguments.of(SysPostBo.class, SysPost.class, SysPostVo.class,
                Map.of("deptId", 7L, "postCode", "reviewer", "postCategory", "finance")),
            Arguments.of(SysRoleBo.class, SysRole.class, SysRoleVo.class,
                Map.of("roleName", "审核员", "roleKey", "reviewer", "dataScope", "5")),
            Arguments.of(SysUserBo.class, SysUser.class, SysUserVo.class,
                Map.of("userId", 18L, "deptId", 3L, "userName", "reviewer", "email", "reviewer@example.org"))
        );
    }

    @ParameterizedTest(name = "{0} 业务字段创建与更新")
    @MethodSource("records")
    void businessFieldsSurviveCreateUpdateAndViewConversion(Class<?> requestType, Class<?> entityType,
            Class<?> viewType, Map<String, Object> fields) throws Exception {
        Object request = requestType.getConstructor().newInstance();
        new BeanWrapperImpl(request).setPropertyValues(fields);
        Object entity = CopyUtils.copy(request, entityType);
        assertFields(entity, fields);
        Object view = CopyUtils.copy(entity, viewType);
        assertFields(view, fields);
        assertFields(CopyUtils.copy(view, entityType), fields);

        Object saved = entityType.getConstructor().newInstance();
        assertSame(saved, CopyUtils.copy(request, saved));
        assertFields(saved, fields);
        Object refreshed = viewType.getConstructor().newInstance();
        assertSame(refreshed, CopyUtils.copy(saved, refreshed));
        assertFields(refreshed, fields);
        Object restored = entityType.getConstructor().newInstance();
        assertSame(restored, CopyUtils.copy(refreshed, restored));
        assertFields(restored, fields);
    }

    private static void assertFields(Object record, Map<String, Object> fields) {
        var properties = new BeanWrapperImpl(record);
        fields.forEach((name, expected) -> assertEquals(expected, properties.getPropertyValue(name), name));
    }
}
