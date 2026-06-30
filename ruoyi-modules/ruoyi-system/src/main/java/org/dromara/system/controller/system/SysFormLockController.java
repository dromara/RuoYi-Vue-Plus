package org.dromara.system.controller.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.lock.annotation.Lock4j;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;
import org.dromara.system.domain.vo.SysFormLockVo;
import org.dromara.system.service.ISysFormLockService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 表单编辑锁管理控制器。
 *
 * @author Codex
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/form-lock")
public class SysFormLockController extends BaseController {

    private final ISysFormLockService formLockService;

    /**
     * 分页查询表单编辑锁列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 表单编辑锁分页结果
     */
    @SaCheckPermission("system:form-lock:list")
    @GetMapping("/list")
    public R<PageResult<SysFormLockVo>> list(SysFormLockBo bo, PageQuery pageQuery) {
        return R.ok(formLockService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询表单编辑锁详情。
     *
     * @param lockId 锁ID
     * @return 表单编辑锁详情
     */
    @SaCheckPermission("system:form-lock:query")
    @GetMapping("/{lockId}")
    public R<SysFormLockVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long lockId) {
        return R.ok(formLockService.queryById(lockId));
    }

    /**
     * 申请表单编辑锁。
     *
     * @param bo 申请参数
     * @return 申请结果
     */
    @PostMapping("/acquire")
    public R<SysFormLockAcquireVo> acquire(@Validated @RequestBody SysFormLockAcquireBo bo) {
        return R.ok(formLockService.acquire(bo));
    }

    /**
     * 刷新表单编辑锁心跳。
     *
     * @param bo 心跳参数
     * @return 操作结果
     */
    @PostMapping("/heartbeat")
    public R<Void> heartbeat(@Validated @RequestBody SysFormLockHeartbeatBo bo) {
        formLockService.heartbeat(bo);
        return R.ok();
    }

    /**
     * 释放表单编辑锁。
     *
     * @param bo 释放参数
     * @return 操作结果
     */
    @PostMapping("/release")
    public R<Void> release(@Validated @RequestBody SysFormLockReleaseBo bo) {
        formLockService.release(bo);
        return R.ok();
    }

    /**
     * 管理员踢出指定锁。
     *
     * @param lockId 锁ID
     * @param bo     踢出参数
     * @return 操作结果
     */
    @SaCheckPermission("system:form-lock:kick")
    @Log(title = "表单编辑锁", businessType = BusinessType.DELETE)
    @DeleteMapping("/{lockId}/kick")
    public R<Void> kick(@PathVariable Long lockId, @RequestBody(required = false) SysFormLockKickBo bo) {
        formLockService.kick(lockId, bo == null ? new SysFormLockKickBo() : bo);
        return R.ok();
    }

    /**
     * 清理全部已过期锁。
     *
     * @return 清理数量
     */
    @SaCheckPermission("system:form-lock:clean")
    @Lock4j
    @Log(title = "表单编辑锁", businessType = BusinessType.CLEAN)
    @DeleteMapping("/expired")
    public R<Integer> cleanExpired() {
        return R.ok(formLockService.cleanExpiredLocks());
    }
}
