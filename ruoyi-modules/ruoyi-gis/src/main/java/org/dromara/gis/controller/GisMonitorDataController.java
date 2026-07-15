package org.dromara.gis.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * GIS监测数据控制器。
 *
 * @author Liu Hao
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/gis/monitor-data")
public class GisMonitorDataController extends BaseController {

    private final IGisMonitorDataLatestService latestService;
    private final IGisMonitorDataHistoryService historyService;
    private final IGisMonitorDataWriteService writeService;

    /**
     * 查询最新监测数据列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 最新监测数据分页列表
     */
    @SaCheckPermission("gis:monitor-data:latest")
    @GetMapping("/latest/list")
    public R<PageResult<GisMonitorDataLatestVo>> latest(GisMonitorDataLatestBo bo, PageQuery pageQuery) {
        return R.ok(latestService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询历史监测数据列表。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    @SaCheckPermission("gis:monitor-data:history")
    @GetMapping("/history/list")
    public R<PageResult<GisMonitorDataHistoryVo>> history(GisMonitorDataHistoryBo bo, PageQuery pageQuery) {
        return R.ok(historyService.queryPageList(bo, pageQuery));
    }

    /**
     * 手工写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    @SaCheckPermission("gis:monitor-data:write")
    @Log(title = "监测数据", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/manual")
    public R<GisMonitorDataHistoryVo> manual(@Validated @RequestBody GisMonitorDataWriteBo bo) {
        if (StringUtils.isBlank(bo.getSourceType())) {
            bo.setSourceType(GisMonitorDataSourceTypeEnum.MANUAL.getCode());
        }
        return R.ok(writeService.write(bo));
    }

    /**
     * 模拟写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    @SaCheckPermission("gis:monitor-data:simulate")
    @Log(title = "监测数据", businessType = BusinessType.INSERT)
    @RepeatSubmit
    @PostMapping("/simulate")
    public R<GisMonitorDataHistoryVo> simulate(@Validated @RequestBody GisMonitorDataWriteBo bo) {
        if (StringUtils.isBlank(bo.getSourceType())) {
            bo.setSourceType(GisMonitorDataSourceTypeEnum.SIMULATE.getCode());
        }
        return R.ok(writeService.write(bo));
    }
}
