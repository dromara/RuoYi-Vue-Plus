package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.gis.domain.GisEnterpriseArchive;
import org.dromara.gis.domain.bo.GisEnterpriseArchiveBo;
import org.dromara.gis.domain.vo.GisEnterpriseArchiveVo;
import org.dromara.gis.mapper.GisEnterpriseArchiveMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.service.IGisEnterpriseArchiveService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * GIS企业资料归档 服务实现
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisEnterpriseArchiveServiceImpl implements IGisEnterpriseArchiveService {

    private final GisEnterpriseArchiveMapper archiveMapper;
    private final GisEnterpriseMapper enterpriseMapper;

    @Override
    public GisEnterpriseArchiveVo queryById(Long archiveId) {
        return archiveMapper.selectVoById(archiveId);
    }

    @Override
    public PageResult<GisEnterpriseArchiveVo> queryPageList(GisEnterpriseArchiveBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<GisEnterpriseArchive> lqw = buildQueryWrapper(bo);
        Page<GisEnterpriseArchiveVo> result = archiveMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    @Override
    public List<GisEnterpriseArchiveVo> queryList(GisEnterpriseArchiveBo bo) {
        LambdaQueryWrapper<GisEnterpriseArchive> lqw = buildQueryWrapper(bo);
        return archiveMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<GisEnterpriseArchive> buildQueryWrapper(GisEnterpriseArchiveBo bo) {
        Map<String, Object> params = bo.getParams();
        return QueryBuilder.lambda(GisEnterpriseArchive.class)
            .eqIfPresent(GisEnterpriseArchive::getDeptId, bo.getDeptId())
            .eqIfPresent(GisEnterpriseArchive::getEnterpriseId, bo.getEnterpriseId())
            .eqIfText(GisEnterpriseArchive::getTargetType, bo.getTargetType())
            .eqIfPresent(GisEnterpriseArchive::getTargetId, bo.getTargetId())
            .eqIfText(GisEnterpriseArchive::getArchiveCategory, bo.getArchiveCategory())
            .likeIfText(GisEnterpriseArchive::getArchiveName, bo.getArchiveName())
            .eqIfPresent(GisEnterpriseArchive::getOssId, bo.getOssId())
            .eqIfText(GisEnterpriseArchive::getVisibleScope, bo.getVisibleScope())
            .eqIfText(GisEnterpriseArchive::getStatus, bo.getStatus())
            .betweenParams(GisEnterpriseArchive::getCreateTime, params, "beginCreateTime", "endCreateTime")
            .orderByDesc(GisEnterpriseArchive::getCreateTime)
            .build();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean insertByBo(GisEnterpriseArchiveBo bo) {
        GisEnterpriseArchive archive = MapstructUtils.convert(bo, GisEnterpriseArchive.class);
        validEntityBeforeSave(archive);
        Integer latestVersion = archiveMapper.selectLatestVersion(
            archive.getEnterpriseId(), archive.getTargetType(), archive.getTargetId(), archive.getArchiveName());
        archive.setVersionNo(latestVersion + 1);
        return archiveMapper.insert(archive) > 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean updateByBo(GisEnterpriseArchiveBo bo) {
        GisEnterpriseArchive archive = MapstructUtils.convert(bo, GisEnterpriseArchive.class);
        validEntityBeforeSave(archive);
        return archiveMapper.updateById(archive) > 0;
    }

    private void validEntityBeforeSave(GisEnterpriseArchive archive) {
        if (enterpriseMapper.selectById(archive.getEnterpriseId()) == null) {
            throw new ServiceException("所属企业不存在");
        }
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return archiveMapper.deleteByIds(ids) > 0;
    }
}
