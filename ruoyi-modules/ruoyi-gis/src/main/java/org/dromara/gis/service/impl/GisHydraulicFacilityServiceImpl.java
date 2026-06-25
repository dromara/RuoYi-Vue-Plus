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
import org.dromara.gis.domain.GisHydraulicFacility;
import org.dromara.gis.domain.bo.GisHydraulicFacilityBo;
import org.dromara.gis.domain.vo.GisHydraulicFacilityVo;
import org.dromara.gis.enums.GisHydraulicFacilityTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisHydraulicFacilityMapper;
import org.dromara.gis.service.IGisHydraulicFacilityService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 河道水利设施Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisHydraulicFacilityServiceImpl implements IGisHydraulicFacilityService {

    private final GisHydraulicFacilityMapper hydraulicFacilityMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final BusinessCodeService businessCodeService;

    /**
     * 查询河道水利设施。
     *
     * @param facilityId 水利设施ID
     * @return 河道水利设施
     */
    @Override
    public GisHydraulicFacilityVo queryById(Long facilityId) {
        GisHydraulicFacilityVo vo = hydraulicFacilityMapper.selectVoById(facilityId);
        relationResponseAssembler.enrichHydraulicFacilities(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询河道水利设施列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 河道水利设施分页列表
     */
    @Override
    public PageResult<GisHydraulicFacilityVo> queryPageList(GisHydraulicFacilityBo bo, PageQuery pageQuery) {
        Page<GisHydraulicFacilityVo> result = hydraulicFacilityMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichHydraulicFacilities(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询河道水利设施列表。
     *
     * @param bo 查询条件
     * @return 河道水利设施列表
     */
    @Override
    public List<GisHydraulicFacilityVo> queryList(GisHydraulicFacilityBo bo) {
        List<GisHydraulicFacilityVo> records = hydraulicFacilityMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichHydraulicFacilities(records);
        return records;
    }

    /**
     * 构建河道水利设施查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisHydraulicFacility> buildQueryWrapper(GisHydraulicFacilityBo bo) {
        return Wrappers.lambdaQuery(GisHydraulicFacility.class)
            .like(StringUtils.isNotBlank(bo.getFacilityName()), GisHydraulicFacility::getFacilityName, bo.getFacilityName())
            .eq(StringUtils.isNotBlank(bo.getFacilityCode()), GisHydraulicFacility::getFacilityCode, bo.getFacilityCode())
            .eq(StringUtils.isNotBlank(bo.getFacilityType()), GisHydraulicFacility::getFacilityType, bo.getFacilityType())
            .eq(bo.getRiverId() != null, GisHydraulicFacility::getRiverId, bo.getRiverId())
            .in(bo.getRiverId() == null && bo.getRiverIds() != null && !bo.getRiverIds().isEmpty(),
                GisHydraulicFacility::getRiverId, bo.getRiverIds())
            .eq(bo.getDeptId() != null, GisHydraulicFacility::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getControlSupported()), GisHydraulicFacility::getControlSupported, bo.getControlSupported())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisHydraulicFacility::getStatus, bo.getStatus())
            .orderByAsc(GisHydraulicFacility::getFacilityId);
    }

    /**
     * 新增河道水利设施。
     *
     * @param bo 河道水利设施
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisHydraulicFacilityBo bo) {
        GisHydraulicFacility add = MapstructUtils.convert(bo, GisHydraulicFacility.class);
        if (add != null) {
            add.setFacilityCode(GisBusinessCodeSupport.generateWhenBlank(add.getFacilityCode(), businessCodeService,
                GisMapBizTypeEnum.HYDRAULIC_FACILITY, code -> hydraulicFacilityMapper.existsByFacilityCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = hydraulicFacilityMapper.insert(add) > 0;
        if (flag) {
            bo.setFacilityId(add.getFacilityId());
        }
        return flag;
    }

    /**
     * 修改河道水利设施。
     *
     * @param bo 河道水利设施
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisHydraulicFacilityBo bo) {
        GisHydraulicFacility update = MapstructUtils.convert(bo, GisHydraulicFacility.class);
        validEntityBeforeSave(update);
        return hydraulicFacilityMapper.updateById(update) > 0;
    }

    /**
     * 修改河道水利设施状态。
     *
     * @param facilityId 水利设施ID
     * @param status     状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long facilityId, String status) {
        GisValidationSupport.validStatus(status);
        GisHydraulicFacility update = new GisHydraulicFacility();
        update.setFacilityId(facilityId);
        update.setStatus(status);
        return hydraulicFacilityMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验河道水利设施。
     *
     * @param entity 河道水利设施
     */
    private void validEntityBeforeSave(GisHydraulicFacility entity) {
        if (entity == null) {
            throw new ServiceException("水利设施信息不能为空");
        }
        if (StringUtils.isBlank(entity.getFacilityName())) {
            throw new ServiceException("水利设施名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getFacilityCode())
            && hydraulicFacilityMapper.existsByFacilityCode(entity.getFacilityCode(), entity.getFacilityId())) {
            throw new ServiceException("水利设施编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getFacilityType()) && !GisHydraulicFacilityTypeEnum.isValid(entity.getFacilityType())) {
            throw new ServiceException("水利设施类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
    }

    /**
     * 校验并批量删除河道水利设施。
     *
     * @param ids     水利设施ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisHydraulicFacility> records = hydraulicFacilityMapper.selectByIds(ids);
        boolean result = hydraulicFacilityMapper.deleteByIds(records.stream().map(GisHydraulicFacility::getFacilityId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisHydraulicFacility::getFacilityCode, businessCodeService,
                GisMapBizTypeEnum.HYDRAULIC_FACILITY);
        }
        return result;
    }
}
