package org.dromara.system;

import org.dromara.common.core.utils.CopyUtils;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.bo.SysUserBo;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 校验手写赋值和工具复制的结果，交替计时仅用于本地性能观察。
 */
class ObjectCopyComparisonTest {
    private static volatile Object sink;

    @Test
    void compareCopies() {
        SysUserBo source = createSource();
        compare("single", 300000, () -> manualCopy(source), () -> CopyUtils.copy(source, SysUser.class));
        for (int size : List.of(32, 1024)) {
            List<SysUserBo> rows = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                SysUserBo row = createSource();
                row.setUserId(10000L + i);
                rows.add(row);
            }
            int count = 131072 / size;
            compare("list" + size, count, () -> manualList(rows), () -> CopyUtils.copy(rows, SysUser.class));
            compare("nested" + size, count, () -> groups(rows, false), () -> groups(rows, true));
            compare("index" + size, count, () -> {
                var result = LinkedHashMap.<Long, SysUser>newLinkedHashMap(size);
                for (SysUserBo row : rows) {
                    result.put(row.getUserId(), manualCopy(row));
                }
                return result;
            }, () -> CopyUtils.copy(rows, "userId", SysUser.class));
        }
    }

    private static List<List<SysUser>> groups(List<SysUserBo> rows, boolean useTool) {
        List<List<SysUser>> result = new ArrayList<>(4);
        int step = rows.size() / 4;
        for (int i = 0; i < rows.size(); i += step) {
            var group = rows.subList(i, i + step);
            result.add(useTool ? CopyUtils.copy(group, SysUser.class) : manualList(group));
        }
        return result;
    }

    private static List<SysUser> manualList(List<SysUserBo> rows) {
        List<SysUser> result = new ArrayList<>(rows.size());
        for (SysUserBo row : rows) {
            result.add(manualCopy(row));
        }
        return result;
    }

    private static void compare(String name, int count, Supplier<?> manual, Supplier<?> tool) {
        assertEquals(manual.get(), tool.get());
        long[][] samples = new long[2][9];
        for (int round = -6; round < 9; round++) {
            for (int i = 0; i < 2; i++) {
                int index = (round + i) & 1;
                Supplier<?> operation = index == 0 ? manual : tool;
                long start = System.nanoTime();
                for (int j = 0; j < count; j++) {
                    sink = operation.get();
                }
                if (round >= 0) {
                    samples[index][round] = System.nanoTime() - start;
                }
            }
        }
        Arrays.sort(samples[0]);
        Arrays.sort(samples[1]);
        System.out.printf("COPY %s manual/tool ns %.1f %.1f%n", name,
            samples[0][4] / (double) count, samples[1][4] / (double) count);
    }
    private static SysUserBo createSource() {
        SysUserBo source = new SysUserBo();
        source.setUserId(10001L);
        source.setDeptId(20001L);
        source.setUserName("benchmark-user");
        source.setNickName("测试用户");
        source.setUserType("00");
        source.setEmail("benchmark@example.com");
        source.setPhoneNumber("13800000000");
        source.setGender("1");
        source.setAvatar(30001L);
        source.setPassword("encoded-password");
        source.setStatus("0");
        source.setRemark("用于对象映射性能比较的备注内容");
        source.setCreateBy(40001L);
        source.setUpdateBy(50001L);
        source.setRoleIds(new Long[]{1L, 2L, 3L});
        source.setPostIds(new Long[]{10L, 20L});
        source.setRoleId(2L);
        source.setUserIds("10001,10002,10003");
        source.setExcludeUserIds("10004,10005");
        source.getParams().put("beginTime", LocalDateTime.of(2025, 1, 1, 0, 0));
        source.getParams().put("endTime", LocalDateTime.of(2025, 12, 31, 23, 59));
        return source;
    }
    private static SysUser manualCopy(SysUserBo source) {
        SysUser target = new SysUser();
        target.setCreateBy(source.getCreateBy());
        target.setUpdateBy(source.getUpdateBy());
        target.setUserId(source.getUserId());
        target.setDeptId(source.getDeptId());
        target.setUserName(source.getUserName());
        target.setNickName(source.getNickName());
        target.setUserType(source.getUserType());
        target.setEmail(source.getEmail());
        target.setPhoneNumber(source.getPhoneNumber());
        target.setGender(source.getGender());
        target.setAvatar(source.getAvatar());
        target.setPassword(source.getPassword());
        target.setStatus(source.getStatus());
        target.setRemark(source.getRemark());
        return target;
    }
}
