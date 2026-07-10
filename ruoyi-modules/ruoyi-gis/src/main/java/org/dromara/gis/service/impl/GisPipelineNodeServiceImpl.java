package org.dromara.gis.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.excel.core.ExcelResult;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.gis.domain.GisPipelineNode;
import org.dromara.gis.domain.bo.GisPipelineNodeBo;
import org.dromara.gis.domain.bo.PipelineNodeExcelBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisPipelineNodeTypeEnum;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.GisExcelImportService;
import org.dromara.gis.service.IGisPipelineNodeService;
import org.dromara.system.api.BusinessCodeService;
import org.dromara.system.api.model.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 排水节点Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisPipelineNodeServiceImpl implements IGisPipelineNodeService {

    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;
    private final BusinessCodeService businessCodeService;
    private final GisExcelImportService excelImportService;

    /**
     * 查询排水节点。
     *
     * @param nodeId 排水节点ID
     * @return 排水节点
     */
    @Override
    public GisPipelineNodeVo queryById(Long nodeId) {
        GisPipelineNodeVo vo = pipelineNodeMapper.selectVoById(nodeId);
        relationResponseAssembler.enrichPipelineNodes(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询排水节点列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 排水节点分页列表
     */
    @Override
    public PageResult<GisPipelineNodeVo> queryPageList(GisPipelineNodeBo bo, PageQuery pageQuery) {
        Page<GisPipelineNodeVo> result = pipelineNodeMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        relationResponseAssembler.enrichPipelineNodes(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询排水节点列表。
     *
     * @param bo 查询条件
     * @return 排水节点列表
     */
    @Override
    public List<GisPipelineNodeVo> queryList(GisPipelineNodeBo bo) {
        List<GisPipelineNodeVo> records = pipelineNodeMapper.selectVoList(buildQueryWrapper(bo));
        relationResponseAssembler.enrichPipelineNodes(records);
        return records;
    }

    /**
     * 构建排水节点查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisPipelineNode> buildQueryWrapper(GisPipelineNodeBo bo) {
        return Wrappers.lambdaQuery(GisPipelineNode.class)
            .like(StringUtils.isNotBlank(bo.getPipelineNodeName()), GisPipelineNode::getPipelineNodeName,
                bo.getPipelineNodeName())
            .eq(StringUtils.isNotBlank(bo.getNodeCode()), GisPipelineNode::getNodeCode, bo.getNodeCode())
            .eq(StringUtils.isNotBlank(bo.getNodeType()), GisPipelineNode::getNodeType, bo.getNodeType())
            .eq(bo.getDeptId() != null, GisPipelineNode::getDeptId, bo.getDeptId())
            .eq(StringUtils.isNotBlank(bo.getStatus()), GisPipelineNode::getStatus, bo.getStatus())
            .orderByAsc(GisPipelineNode::getNodeId);
    }

    /**
     * 新增排水节点。
     *
     * @param bo 排水节点
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisPipelineNodeBo bo) {
        GisPipelineNode add = MapstructUtils.convert(bo, GisPipelineNode.class);
        if (add != null) {
            add.setNodeCode(GisBusinessCodeSupport.generateWhenBlank(add.getNodeCode(), businessCodeService,
                GisMapBizTypeEnum.PIPELINE_NODE, code -> pipelineNodeMapper.existsByNodeCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = pipelineNodeMapper.insert(add) > 0;
        if (flag) {
            bo.setNodeId(add.getNodeId());
        }
        return flag;
    }

    /**
     * 修改排水节点。
     *
     * @param bo 排水节点
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisPipelineNodeBo bo) {
        GisPipelineNode update = MapstructUtils.convert(bo, GisPipelineNode.class);
        validEntityBeforeSave(update);
        return pipelineNodeMapper.updateById(update) > 0;
    }

    /**
     * 修改排水节点状态。
     *
     * @param nodeId 排水节点ID
     * @param status 状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long nodeId, String status) {
        GisValidationSupport.validStatus(status);
        GisPipelineNode update = new GisPipelineNode();
        update.setNodeId(nodeId);
        update.setStatus(status);
        return pipelineNodeMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验排水节点。
     *
     * @param entity 排水节点
     */
    private void validEntityBeforeSave(GisPipelineNode entity) {
        if (entity == null) {
            throw new ServiceException("节点信息不能为空");
        }
        if (StringUtils.isBlank(entity.getPipelineNodeName())) {
            throw new ServiceException("节点名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getNodeCode())
            && pipelineNodeMapper.existsByNodeCode(entity.getNodeCode(), entity.getNodeId())) {
            throw new ServiceException("节点编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getNodeType()) && !GisPipelineNodeTypeEnum.isValid(entity.getNodeType())) {
            throw new ServiceException("节点类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validCoordinate(entity.getLongitude(), entity.getLatitude());
        GisValidationSupport.validNonNegative(entity.getWellDepth(), "井深");
        GisValidationSupport.validNonNegative(entity.getPipeDiameter(), "管径");
        GisValidationSupport.validNonNegative(entity.getBottomElevation(), "井底高程");
        GisValidationSupport.validNonNegative(entity.getGroundElevation(), "地面高程");
        GisValidationSupport.validNonNegative(entity.getInletCount(), "接入管数量");
        GisValidationSupport.validNonNegative(entity.getOutletCount(), "接出管数量");
    }

    /**
     * 校验并批量删除排水节点。
     *
     * @param ids     排水节点ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisPipelineNode> records = pipelineNodeMapper.selectByIds(ids);
        if (Boolean.TRUE.equals(isValid)) {
            validBeforeDelete(records);
        }
        boolean result = pipelineNodeMapper.deleteByIds(records.stream().map(GisPipelineNode::getNodeId).toList()) > 0;
        if (result) {
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisPipelineNode::getNodeCode, businessCodeService,
                GisMapBizTypeEnum.PIPELINE_NODE);
        }
        return result;
    }

    @Override
    public void importExcel(MultipartFile file) throws IOException {
        ExcelResult<PipelineNodeExcelBo> result = ExcelBuilder.read(file.getInputStream(), PipelineNodeExcelBo.class)
            .validate(false)
            .failFast(false)
            .doRead();
        excelImportService.importData("pipelineNodeExcel", file.getOriginalFilename(), result, this::importPipelineNodeExcelRows);
    }

    /**
     * 导入管线节点Excel行。
     *
     * @param rows 管线节点Excel行
     * @return true 表示导入成功
     */
    private Boolean importPipelineNodeExcelRows(List<PipelineNodeExcelBo> rows) {
        LoginUser loginUser = LoginHelper.getLoginUser();
        LocalDateTime now = LocalDateTime.now();
        ArrayList<GisPipelineNode> gisPipelineNodes = new ArrayList<>();
        rows.forEach(bo -> {
            GisPipelineNode gisPipelineNode = new GisPipelineNode();
            gisPipelineNode.setNodeId(IdUtil.getSnowflakeNextId());
            gisPipelineNode.setDeptId(loginUser.getDeptId());
            gisPipelineNode.setNodeCode(bo.getPointNo());
            gisPipelineNode.setPipelineNodeName(bo.getAnnex());
            gisPipelineNode.setNodeType(bo.getType());
            gisPipelineNode.setLatitude(bo.getY());
            gisPipelineNode.setLongitude(bo.getX());
            gisPipelineNode.setWellDepth(bo.getWellDepth());
            gisPipelineNode.setChamberSize(String.valueOf(bo.getCoverSize()));
            gisPipelineNode.setGroundElevation(bo.getGroundElevation());
            gisPipelineNode.setStatus("1");
            gisPipelineNode.setCreateBy(loginUser.getUserId());
            gisPipelineNode.setCreateTime(now);
            gisPipelineNode.setUpdateTime(now);
            gisPipelineNode.setUpdateBy(loginUser.getUserId());
            gisPipelineNode.setCreateDept(loginUser.getDeptId());
            gisPipelineNode.setDelFlag("0");
            gisPipelineNodes.add(gisPipelineNode);
        });
        pipelineNodeMapper.insertOrUpdateBatchByCode(gisPipelineNodes);
        return true;
    }

    /**
     * 删除前校验节点是否被管网起终点引用。
     *
     * @param records 待删除节点
     */
    private void validBeforeDelete(List<GisPipelineNode> records) {
        for (GisPipelineNode record : records) {
            if (StringUtils.isNotBlank(record.getNodeCode())
                && pipelineMapper.existsByEndpointNodeCode(record.getNodeCode())) {
                throw new ServiceException("节点已被管网引用，不允许删除");
            }
        }
    }
}
