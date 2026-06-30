package org.dromara.job.snailjob;

import com.aizuda.snailjob.client.job.core.annotation.JobExecutor;
import com.aizuda.snailjob.client.job.core.dto.JobArgs;
import com.aizuda.snailjob.model.dto.ExecuteResult;
import org.dromara.system.service.ISysFormLockService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("local")
@Tag("dev")
class FormLockCleanJobTest {

    @Test
    void jobExecuteCleansExpiredLocksAndReturnsCount() {
        ISysFormLockService formLockService = mock(ISysFormLockService.class);
        when(formLockService.cleanExpiredLocks()).thenReturn(3);
        FormLockCleanJob job = new FormLockCleanJob(formLockService);

        ExecuteResult result = job.jobExecute(new JobArgs());

        verify(formLockService).cleanExpiredLocks();
        assertThat(result.getResult()).isEqualTo("清理过期表单编辑锁 3 条");
        assertThat(result.getMessage()).isEqualTo("Task executed successfully");
    }

    @Test
    void jobExecutorNameMatchesBrief() {
        JobExecutor annotation = FormLockCleanJob.class.getAnnotation(JobExecutor.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.name()).isEqualTo("formLockCleanJobExecutor");
    }
}
