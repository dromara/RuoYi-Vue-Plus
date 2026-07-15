package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisPipelineOperationRecord;
import org.dromara.gis.domain.bo.GisPipelineOperationRecordBo;
import org.dromara.gis.domain.vo.GisPipelineOperationRecordVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.mapper.GisPipelineOperationRecordMapper;
import org.dromara.gis.service.IGisPipelineOperationRecordService;
import org.dromara.gis.service.IGisPipelineService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * GIS管网运维记录Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisPipelineOperationRecordServiceImpl implements IGisPipelineOperationRecordService {

    private final GisPipelineOperationRecordMapper recordMapper;

    private final IGisPipelineService pipelineService;

    /**
     * 查询管网运维记录列表。
     *
     * @param pipelineId 管网ID
     * @param bo         查询条件
     * @return 管网运维记录列表
     */
    @Override
    public List<GisPipelineOperationRecordVo> queryListByPipelineId(Long pipelineId, GisPipelineOperationRecordBo bo) {
        ensurePipelineExists(pipelineId);
        return recordMapper.selectVoList(buildQueryWrapper(pipelineId, bo));
    }

    /**
     * 构建管网运维记录查询条件。
     *
     * @param pipelineId 管网ID
     * @param bo         查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisPipelineOperationRecord> buildQueryWrapper(Long pipelineId, GisPipelineOperationRecordBo bo) {
        Map<String, Object> params = bo == null ? Map.of() : bo.getParams();
        Object beginTime = params == null ? null : params.get("beginTime");
        Object endTime = params == null ? null : params.get("endTime");
        return Wrappers.lambdaQuery(GisPipelineOperationRecord.class)
            .eq(GisPipelineOperationRecord::getPipelineId, pipelineId)
            .ge(beginTime != null, GisPipelineOperationRecord::getOperationTime, beginTime)
            .le(endTime != null, GisPipelineOperationRecord::getOperationTime, endTime)
            .orderByDesc(GisPipelineOperationRecord::getOperationTime)
            .orderByDesc(GisPipelineOperationRecord::getRecordId);
    }

    /**
     * 新增管网运维记录。
     *
     * @param bo 管网运维记录
     * @return 是否新增成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisPipelineOperationRecordBo bo) {
        validBoBeforeSave(bo);
        ensurePipelineExists(bo.getPipelineId());
        GisPipelineOperationRecord add = MapstructUtils.convert(bo, GisPipelineOperationRecord.class);
        fillDefaultsBeforeInsert(add);
        return recordMapper.insert(add) > 0;
    }

    /**
     * 保存前校验管网运维记录。
     *
     * @param bo 管网运维记录
     */
    private void validBoBeforeSave(GisPipelineOperationRecordBo bo) {
        if (bo == null) {
            throw new ServiceException("运维记录不能为空");
        }
        if (bo.getPipelineId() == null) {
            throw new ServiceException("管网ID不能为空");
        }
        if (StringUtils.isBlank(bo.getOperationContent())) {
            throw new ServiceException("运维内容不能为空");
        }
    }

    /**
     * 校验管网存在。
     *
     * @param pipelineId 管网ID
     * @return 管网详情
     */
    private GisPipelineVo ensurePipelineExists(Long pipelineId) {
        if (pipelineId == null) {
            throw new ServiceException("管网ID不能为空");
        }
        GisPipelineVo pipeline = pipelineService.queryById(pipelineId);
        if (pipeline == null) {
            throw new ServiceException("管网不存在或无权访问");
        }
        return pipeline;
    }

    /**
     * 新增前填充默认值。
     *
     * @param entity 管网运维记录
     */
    private void fillDefaultsBeforeInsert(GisPipelineOperationRecord entity) {
        if (entity.getOperationTime() == null) {
            entity.setOperationTime(LocalDateTime.now());
        }
    }
}
