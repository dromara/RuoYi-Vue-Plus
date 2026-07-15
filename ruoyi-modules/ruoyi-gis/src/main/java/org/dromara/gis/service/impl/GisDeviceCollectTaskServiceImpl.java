package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.enums.GisDeviceCollectModeEnum;
import org.dromara.gis.enums.GisDeviceCollectResultStatusEnum;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.service.IGisDeviceCollectTaskService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * GIS设备采集任务Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceCollectTaskServiceImpl implements IGisDeviceCollectTaskService {

    private final GisDeviceCollectTaskMapper collectTaskMapper;

    /**
     * 查询设备采集任务。
     *
     * @param taskId 任务ID
     * @return 设备采集任务
     */
    @Override
    public GisDeviceCollectTaskVo queryById(Long taskId) {
        return collectTaskMapper.selectVoById(taskId);
    }

    /**
     * 分页查询设备采集任务。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 设备采集任务分页列表
     */
    @Override
    public PageResult<GisDeviceCollectTaskVo> queryPageList(GisDeviceCollectTaskBo bo, PageQuery pageQuery) {
        Page<GisDeviceCollectTaskVo> result = collectTaskMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询设备采集任务列表。
     *
     * @param bo 查询条件
     * @return 设备采集任务列表
     */
    @Override
    public List<GisDeviceCollectTaskVo> queryList(GisDeviceCollectTaskBo bo) {
        return collectTaskMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建设备采集任务查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisDeviceCollectTask> buildQueryWrapper(GisDeviceCollectTaskBo bo) {
        return Wrappers.lambdaQuery(GisDeviceCollectTask.class)
            .like(StringUtils.isNotBlank(bo.getTaskName()), GisDeviceCollectTask::getTaskName, bo.getTaskName())
            .eq(StringUtils.isNotBlank(bo.getTaskCode()), GisDeviceCollectTask::getTaskCode, bo.getTaskCode())
            .eq(bo.getDeviceId() != null, GisDeviceCollectTask::getDeviceId, bo.getDeviceId())
            .eq(bo.getAccessConfigId() != null, GisDeviceCollectTask::getAccessConfigId, bo.getAccessConfigId())
            .eq(StringUtils.isNotBlank(bo.getCollectMode()), GisDeviceCollectTask::getCollectMode, bo.getCollectMode())
            .eq(StringUtils.isNotBlank(bo.getEnabled()), GisDeviceCollectTask::getEnabled, bo.getEnabled())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisDeviceCollectTask::getStatus, bo.getStatus())
            .orderByAsc(GisDeviceCollectTask::getTaskId);
    }

    /**
     * 新增设备采集任务。
     *
     * @param bo 设备采集任务
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisDeviceCollectTaskBo bo) {
        GisDeviceCollectTask add = MapstructUtils.convert(bo, GisDeviceCollectTask.class);
        validEntityBeforeSave(add);
        boolean flag = collectTaskMapper.insert(add) > 0;
        if (flag) {
            bo.setTaskId(add.getTaskId());
        }
        return flag;
    }

    /**
     * 修改设备采集任务。
     *
     * @param bo 设备采集任务
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisDeviceCollectTaskBo bo) {
        GisDeviceCollectTask update = MapstructUtils.convert(bo, GisDeviceCollectTask.class);
        validEntityBeforeSave(update);
        return collectTaskMapper.updateById(update) > 0;
    }

    /**
     * 删除设备采集任务。
     *
     * @param ids 任务ID集合
     * @param isValid 是否校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return collectTaskMapper.deleteByIds(ids) > 0;
    }

    /**
     * 手动执行一次采集任务。
     *
     * @param taskId 任务ID
     * @return 是否记录成功
     */
    @Override
    public Boolean runOnce(Long taskId) {
        GisDeviceCollectTask task = collectTaskMapper.selectById(taskId);
        if (task == null) {
            throw new ServiceException("设备采集任务不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        GisDeviceCollectTask update = new GisDeviceCollectTask();
        update.setTaskId(taskId);
        update.setLastCollectTime(now);
        update.setNextCollectTime(now.plusSeconds(task.getCollectInterval() == null ? 0L : task.getCollectInterval()));
        update.setLastResultStatus(GisDeviceCollectResultStatusEnum.NOT_EXECUTED.getCode());
        return collectTaskMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验设备采集任务。
     *
     * @param entity 设备采集任务
     */
    private void validEntityBeforeSave(GisDeviceCollectTask entity) {
        if (entity == null) {
            throw new ServiceException("设备采集任务不能为空");
        }
        if (StringUtils.isBlank(entity.getTaskCode())) {
            throw new ServiceException("任务编号不能为空");
        }
        if (StringUtils.isBlank(entity.getTaskName())) {
            throw new ServiceException("任务名称不能为空");
        }
        if (collectTaskMapper.existsByTaskCode(entity.getTaskCode(), entity.getTaskId())) {
            throw new ServiceException("采集任务编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getCollectMode()) && !GisDeviceCollectModeEnum.isValid(entity.getCollectMode())) {
            throw new ServiceException("采集模式不合法");
        }
        if (StringUtils.isNotBlank(entity.getLastResultStatus())
            && !GisDeviceCollectResultStatusEnum.isValid(entity.getLastResultStatus())) {
            throw new ServiceException("采集结果状态不合法");
        }
        GisValidationSupport.validStatus(entity.getEnabled());
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validNonNegative(entity.getCollectInterval(), "采集间隔");
    }
}
