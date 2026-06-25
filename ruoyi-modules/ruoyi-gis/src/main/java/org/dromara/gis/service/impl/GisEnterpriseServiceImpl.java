package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.gis.domain.bo.GisEnterpriseBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.enums.GisDeviceBindTargetTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.mapper.GisDeviceBindMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.service.IGisEnterpriseService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 企业基础信息Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisEnterpriseServiceImpl implements IGisEnterpriseService {

    private final GisEnterpriseMapper enterpriseMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisEmergencyPoolMapper emergencyPoolMapper;
    private final GisEnterpriseArchiveMapper archiveMapper;
    private final GisDeviceBindMapper deviceBindMapper;
    private final BusinessCodeService businessCodeService;

    /**
     * 查询企业基础信息。
     *
     * @param enterpriseId 企业ID
     * @return 企业基础信息
     */
    @Override
    public GisEnterpriseVo queryById(Long enterpriseId) {
        return enterpriseMapper.selectVoById(enterpriseId);
    }

    /**
     * 分页查询企业基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 企业基础信息分页列表
     */
    @Override
    public PageResult<GisEnterpriseVo> queryPageList(GisEnterpriseBo bo, PageQuery pageQuery) {
        Page<GisEnterpriseVo> result = enterpriseMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询企业基础信息列表。
     *
     * @param bo 查询条件
     * @return 企业基础信息列表
     */
    @Override
    public List<GisEnterpriseVo> queryList(GisEnterpriseBo bo) {
        return enterpriseMapper.selectVoList(buildQueryWrapper(bo));
    }

    /**
     * 构建企业查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisEnterprise> buildQueryWrapper(GisEnterpriseBo bo) {
        return Wrappers.lambdaQuery(GisEnterprise.class)
            .like(StringUtils.isNotBlank(bo.getEnterpriseName()), GisEnterprise::getEnterpriseName, bo.getEnterpriseName())
            .eq(StringUtils.isNotBlank(bo.getEnterpriseCode()), GisEnterprise::getEnterpriseCode, bo.getEnterpriseCode())
            .eq(StringUtils.isNotBlank(bo.getCreditCode()), GisEnterprise::getCreditCode, bo.getCreditCode())
            .eq(StringUtils.isNotBlank(bo.getIndustry()), GisEnterprise::getIndustry, bo.getIndustry())
            .eq(bo.getDeptId() != null, GisEnterprise::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisEnterprise::getStatus, bo.getStatus())
            .orderByAsc(GisEnterprise::getEnterpriseId);
    }

    /**
     * 新增企业基础信息。
     *
     * @param bo 企业基础信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisEnterpriseBo bo) {
        GisEnterprise add = MapstructUtils.convert(bo, GisEnterprise.class);
        if (add != null) {
            add.setEnterpriseCode(GisBusinessCodeSupport.generateWhenBlank(add.getEnterpriseCode(), businessCodeService,
                GisMapBizTypeEnum.ENTERPRISE, code -> enterpriseMapper.existsByEnterpriseCode(code, null)));
        }
        validEntityBeforeSave(add);
        return enterpriseMapper.insert(add) > 0;
    }

    /**
     * 修改企业基础信息。
     *
     * @param bo 企业基础信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisEnterpriseBo bo) {
        GisEnterprise update = MapstructUtils.convert(bo, GisEnterprise.class);
        validEntityBeforeSave(update);
        return enterpriseMapper.updateById(update) > 0;
    }

    /**
     * 修改企业状态。
     *
     * @param enterpriseId 企业ID
     * @param status       状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long enterpriseId, String status) {
        GisValidationSupport.validStatus(status);
        GisEnterprise update = new GisEnterprise();
        update.setEnterpriseId(enterpriseId);
        update.setStatus(status);
        return enterpriseMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验企业基础信息。
     *
     * @param entity 企业基础信息
     */
    private void validEntityBeforeSave(GisEnterprise entity) {
        if (entity == null) {
            throw new ServiceException("企业信息不能为空");
        }
        if (StringUtils.isBlank(entity.getEnterpriseName())) {
            throw new ServiceException("企业名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getEnterpriseCode())
            && enterpriseMapper.existsByEnterpriseCode(entity.getEnterpriseCode(), entity.getEnterpriseId())) {
            throw new ServiceException("企业编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getCreditCode())
            && enterpriseMapper.existsByCreditCode(entity.getCreditCode(), entity.getEnterpriseId())) {
            throw new ServiceException("统一社会信用代码已存在");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
    }

    /**
     * 校验并批量删除企业基础信息。
     *
     * @param ids     企业ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisEnterprise> records = enterpriseMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            for (GisEnterprise record : records) {
                if (hasAssociatedData(record.getEnterpriseId())) {
                    throw new ServiceException("企业存在关联数据，不允许删除");
                }
            }
        }
        boolean result = enterpriseMapper.deleteByIds(records.stream().map(GisEnterprise::getEnterpriseId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisEnterprise::getEnterpriseCode, businessCodeService,
                GisMapBizTypeEnum.ENTERPRISE);
        }
        return result;
    }

    /**
     * 判断企业是否存在排口、应急池或归档资料等关联数据。
     *
     * @param enterpriseId 企业ID
     * @return true 表示存在关联数据
     */
    private boolean hasAssociatedData(Long enterpriseId) {
        return outfallMapper.countByEnterpriseId(enterpriseId) > 0
            || emergencyPoolMapper.countByEnterpriseId(enterpriseId) > 0
            || archiveMapper.countByEnterpriseId(enterpriseId) > 0
            || deviceBindMapper.countEnabledByTarget(GisDeviceBindTargetTypeEnum.ENTERPRISE.getCode(), enterpriseId) > 0;
    }
}
