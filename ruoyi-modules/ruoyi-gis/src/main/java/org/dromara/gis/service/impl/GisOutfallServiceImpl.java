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
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.bo.GisOutfallBo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisOutfallDischargeTypeEnum;
import org.dromara.gis.enums.GisOutfallTargetTypeEnum;
import org.dromara.gis.enums.GisOutfallTypeEnum;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.service.IGisOutfallService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 排口信息Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisOutfallServiceImpl implements IGisOutfallService {

    private final GisOutfallMapper outfallMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final BusinessCodeService businessCodeService;
    private final GisOutfallTopologyAnalysisService topologyAnalysisService;

    /**
     * 查询排口信息。
     *
     * @param outfallId 排口ID
     * @return 排口信息
     */
    @Override
    public GisOutfallVo queryById(Long outfallId) {
        GisOutfallVo vo = outfallMapper.selectVoById(outfallId);
        relationResponseAssembler.enrichOutfalls(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询排口信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排口信息分页列表
     */
    @Override
    public PageResult<GisOutfallVo> queryPageList(GisOutfallBo bo, PageQuery pageQuery) {
        Page<GisOutfallVo> result = outfallMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichOutfalls(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询排口信息列表。
     *
     * @param bo 查询条件
     * @return 排口信息列表
     */
    @Override
    public List<GisOutfallVo> queryList(GisOutfallBo bo) {
        List<GisOutfallVo> records = outfallMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichOutfalls(records);
        return records;
    }

    /**
     * 构建排口查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisOutfall> buildQueryWrapper(GisOutfallBo bo) {
        return Wrappers.lambdaQuery(GisOutfall.class)
            .like(StringUtils.isNotBlank(bo.getOutfallName()), GisOutfall::getOutfallName, bo.getOutfallName())
            .eq(StringUtils.isNotBlank(bo.getOutfallCode()), GisOutfall::getOutfallCode, bo.getOutfallCode())
            .eq(StringUtils.isNotBlank(bo.getOutfallNodeCode()), GisOutfall::getOutfallNodeCode, bo.getOutfallNodeCode())
            .eq(StringUtils.isNotBlank(bo.getTargetType()), GisOutfall::getTargetType, bo.getTargetType())
            .eq(bo.getTargetId() != null, GisOutfall::getTargetId, bo.getTargetId())
            .in(bo.getTargetId() == null && bo.getTargetIds() != null && !bo.getTargetIds().isEmpty(),
                GisOutfall::getTargetId, bo.getTargetIds())
            .eq(bo.getDeptId() != null, GisOutfall::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getOutfallType()), GisOutfall::getOutfallType, bo.getOutfallType())
            .eq(StringUtils.isNotBlank(bo.getDischargeType()), GisOutfall::getDischargeType, bo.getDischargeType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisOutfall::getStatus, bo.getStatus())
            .orderByAsc(GisOutfall::getOutfallId);
    }

    /**
     * 新增排口信息。
     *
     * @param bo 排口信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisOutfallBo bo) {
        GisOutfall add = MapstructUtils.convert(bo, GisOutfall.class);
        if (add != null) {
            add.setOutfallCode(GisBusinessCodeSupport.generateWhenBlank(add.getOutfallCode(), businessCodeService,
                GisMapBizTypeEnum.OUTFALL, code -> outfallMapper.existsByOutfallCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = outfallMapper.insert(add) > 0;
        if (flag) {
            bo.setOutfallId(add.getOutfallId());
        }
        return flag;
    }

    /**
     * 导入排口信息，按排口编号匹配后更新或新增。
     *
     * @param bo 排口信息
     * @return 是否保存成功
     */
    @Override
    public Boolean importByBo(GisOutfallBo bo) {
        String normalizedCode = StringUtils.trim(bo == null ? null : bo.getOutfallCode());
        if (bo != null) {
            bo.setOutfallCode(normalizedCode);
        }
        GisOutfall existing = StringUtils.isBlank(normalizedCode)
            ? null : outfallMapper.selectByOutfallCode(normalizedCode);
        if (existing != null) {
            bo.setOutfallId(existing.getOutfallId());
            return updateByBo(bo);
        }
        return insertByBo(bo);
    }

    /**
     * 修改排口信息。
     *
     * @param bo 排口信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisOutfallBo bo) {
        GisOutfall update = MapstructUtils.convert(bo, GisOutfall.class);
        validEntityBeforeSave(update);
        return outfallMapper.updateById(update) > 0;
    }

    /**
     * 修改排口状态。
     *
     * @param outfallId 排口ID
     * @param status    状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long outfallId, String status) {
        GisValidationSupport.validStatus(status);
        GisOutfall update = new GisOutfall();
        update.setOutfallId(outfallId);
        update.setStatus(status);
        return outfallMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验排口信息。
     *
     * @param entity 排口信息
     */
    private void validEntityBeforeSave(GisOutfall entity) {
        if (entity == null) {
            throw new ServiceException("排口信息不能为空");
        }
        if (StringUtils.isBlank(entity.getOutfallName())) {
            throw new ServiceException("排口名称不能为空");
        }
        if (StringUtils.isBlank(entity.getOutfallNodeCode())) {
            throw new ServiceException("节点编号不能为空");
        }
        if (StringUtils.isNotBlank(entity.getOutfallCode())
            && outfallMapper.existsByOutfallCode(entity.getOutfallCode(), entity.getOutfallId())) {
            throw new ServiceException("排口编号已存在");
        }
        if (outfallMapper.existsByOutfallNodeCode(entity.getOutfallNodeCode(), entity.getOutfallId())) {
            throw new ServiceException("节点编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getOutfallType()) && !GisOutfallTypeEnum.isValid(entity.getOutfallType())) {
            throw new ServiceException("排口类型不合法");
        }
        // if (StringUtils.isBlank(entity.getTargetType())) {
        //     throw new ServiceException("所属对象类型为空");
        // }
        // if (entity.getTargetId() == null) {
        //     throw new ServiceException("所属对象为空");
        // }
        if (!GisOutfallTargetTypeEnum.isValid(entity.getTargetType())) {
            throw new ServiceException("所属对象类型不合法");
        }
        if (StringUtils.isNotBlank(entity.getDischargeType()) && !GisOutfallDischargeTypeEnum.isValid(entity.getDischargeType())) {
            throw new ServiceException("排放类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
        GisValidationSupport.validNonNegative(entity.getPipeDiameter(), "管径");
        GisValidationSupport.validNonNegative(entity.getPipeBottomElevation(), "管底高程");
        GisValidationSupport.validNonNegative(entity.getDesignDischarge(), "设计排放量");
        GisValidationSupport.validNonNegative(entity.getPermittedDischarge(), "许可排放量");
    }

    /**
     * 校验并批量删除排口信息。
     *
     * @param ids     排口ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisOutfall> records = outfallMapper.selectByIds(ids);
        boolean result = outfallMapper.deleteByIds(records.stream().map(GisOutfall::getOutfallId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisOutfall::getOutfallCode, businessCodeService,
                GisMapBizTypeEnum.OUTFALL);
        }
        return result;
    }

    /**
     * 分析排口上游排水户拓扑，结果固化优先，委托拓扑分析结果固化服务处理。
     *
     * @param outfallId   排口ID
     * @param outfallCode 排口编号
     * @return 排口上游排水户拓扑分析结果
     */
    @Override
    public GisOutfallDrainageUserAnalysisVo analyzeDrainageUsers(Long outfallId, String outfallCode) {
        return topologyAnalysisService.analyze(outfallId, outfallCode);
    }

    /**
     * 按排水户ID查询直接关联的排口列表，不限制所属对象类型。
     *
     * @param enterpriseId 排水户ID
     * @return 排口列表，按排口编号、排口ID升序
     */
    @Override
    public List<GisOutfallVo> listByDrainageUser(Long enterpriseId) {
        if (enterpriseId == null) {
            return List.of();
        }
        List<GisOutfallVo> records = outfallMapper.selectByTargetId(enterpriseId);
        relationResponseAssembler.enrichOutfalls(records);
        return records;
    }
}
