package org.dromara.job.snailjob;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.common.log.SnailJobLog;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import lombok.RequiredArgsConstructor;
import org.dromara.system.service.ISysFormLockService;
import org.springframework.stereotype.Component;

/**
 * 清理过期表单编辑锁任务。
 *
 * @author Codex
 */
@Component
@RequiredArgsConstructor
@JobExecutor(name = "formLockCleanJobExecutor")
public class FormLockCleanJob {

    private final ISysFormLockService formLockService;

    /**
     * 执行过期表单编辑锁清理。
     *
     * @param jobArgs 任务参数
     * @return 执行结果
     */
    public ExecuteResult jobExecute(JobArgs jobArgs) {
        int count = formLockService.cleanExpiredLocks();
        SnailJobLog.LOCAL.info("清理过期表单编辑锁 {} 条", count);
        SnailJobLog.REMOTE.info("清理过期表单编辑锁 {} 条", count);
        return ExecuteResult.success("清理过期表单编辑锁 " + count + " 条");
    }
}
