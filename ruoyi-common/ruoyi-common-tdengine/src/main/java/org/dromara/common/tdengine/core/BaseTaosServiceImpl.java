package org.dromara.common.tdengine.core;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * taos基础服务实现类
 *
 * @author gssong
 * @since 2025-10-20 09:28
 */
@Slf4j
public class BaseTaosServiceImpl<M extends BaseTaosMapper<T>, T extends BaseTaosModel<T>> extends ServiceImpl<M, T> implements BaseTaosService<T> {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    private static final Integer MAX_BATCH_SIZE = 1000;

    @Override
    public void createDatabase(T baseTaosModel) {
        baseTaosModel.init(baseTaosModel);
        baseMapper.createDatabase(baseTaosModel.getDatabaseName(), jdbcTemplate);
    }

    @Override
    public void createDatabaseDuration(T baseTaosModel, String duration, String keep) {
        baseTaosModel.init(baseTaosModel);
        baseMapper.createDatabaseDuration(baseTaosModel.getDatabaseName(), duration, keep, jdbcTemplate);
    }

    @Override
    public void createSTable(T baseTaosModel) {
        baseTaosModel.init(baseTaosModel);
        baseMapper.createDatabase(baseTaosModel.getDatabaseName(), jdbcTemplate);
        baseMapper.createSTable(baseTaosModel.getDatabaseName(), baseTaosModel.getStableName(), baseTaosModel.getCreateValues(), jdbcTemplate);
    }

    @Override
    public void dropSuperTable(T baseTaosModel) {
        baseTaosModel.init(baseTaosModel);
        baseMapper.dropSuperTable(baseTaosModel.getDatabaseName(), baseTaosModel.getStableName(), jdbcTemplate);
    }

    @Override
    public void dropTable(T baseTaosModel) {
        baseTaosModel.init(baseTaosModel);
        baseMapper.dropTable(baseTaosModel.getDatabaseName(), baseTaosModel.getTableName(), jdbcTemplate);
    }

    @Override
    public int insert(T baseTaosModel) {
        baseTaosModel.init(baseTaosModel);
        return baseMapper.insert(baseTaosModel.getDatabaseName(), baseTaosModel.getTableName(),
            baseTaosModel.getStableName(), baseTaosModel.getInsertTag(), baseTaosModel.getInsertValue(), jdbcTemplate);
    }

    @Override
    public int insertBatch(List<T> list, int count) {
        if (CollUtil.isEmpty(list)) {
            return 0;
        }
        int totalInserted = 0;

        if (count <= 0) {
            count = MAX_BATCH_SIZE;
        }

        // 根据表名转换map
        Map<String, List<T>> baseModelMap = list.stream()
            .filter(baseTaosModel -> ObjectUtils.isNotEmpty(baseTaosModel.getTableName()))
            .collect(Collectors.groupingBy(BaseTaosModel::getTableName));
        Set<String> strings = baseModelMap.keySet();
        // 不同表遍历新增
        int finalCount = count;
        strings.forEach(tableName -> {
            List<T> baseTaosModelList = baseModelMap.get(tableName);
            if (!baseTaosModelList.isEmpty()) {
                // sql字段标志位
                AtomicInteger i = new AtomicInteger(0);
                // StringJoiner无法清除字符，所以采用StringBuilder拼接空格
                StringBuilder tags = new StringBuilder();
                StringBuilder values = new StringBuilder();

                baseTaosModelList.forEach(baseTaosModel -> {
                    // 如果超过传入次数
                    if (i.get() > finalCount) {
                        String insertSql = tags.append(values).toString();
                        baseTaosModel.init(baseTaosModel);
                        baseTaosModel.setBatchSql(insertSql);
                        baseMapper.insertBatch(baseTaosModel.getDatabaseName(), baseTaosModel.getTableName(), baseTaosModel.getStableName(), insertSql, jdbcTemplate);
                        // i重新设施为0 | tags和values置空
                        i.set(0);
                        tags.delete(0, tags.length());
                        values.delete(0, values.length());
                    }
                    // 拼接新增语句
                    if (i.getAndIncrement() == 0) {
                        baseTaosModel.init(baseTaosModel);
                        tags.append(baseTaosModel.getInsertTag()).append(" ");
                        values.append(baseTaosModel.getInsertValue()).append(" ");
                    } else {
                        values.append(baseTaosModel.getValues(baseTaosModel, false)).append(" ");
                    }
                });
                String insertSql = tags.append(values).toString();
                T baseTaosModel = baseTaosModelList.get(0);
                baseTaosModel.init(baseTaosModel);
                baseTaosModel.setBatchSql(insertSql);
                baseMapper.insertBatch(baseTaosModel.getDatabaseName(), baseTaosModel.getTableName(), baseTaosModel.getStableName(), insertSql, jdbcTemplate);
            }
        });
        log.debug("批量插入数据完成，共插入{}行数据", totalInserted);
        return totalInserted;
    }

    @Override
    public int insertBatch(List<T> list) {
        if (CollUtil.isEmpty(list)) {
            return 0;
        }
        return insertBatch(list, MAX_BATCH_SIZE);
    }

    @Override
    public List<String> showDatabases() {
        return baseMapper.showDatabases(jdbcTemplate);
    }

    @Override
    public List<String> showSTables(String databaseName) {
        return baseMapper.showSTables(databaseName, jdbcTemplate);
    }

    @Override
    public List<String> showTables(String databaseName) {
        return baseMapper.showTables(databaseName, jdbcTemplate);
    }

    @Override
    public void useDatabase(String databaseName) {
        baseMapper.useDatabase(databaseName, jdbcTemplate);
    }

    @Override
    public void createStream(String streamName, String streamOptions, String stbName, String subquery) {
        baseMapper.createStream(streamName, streamOptions, stbName, subquery, jdbcTemplate);
    }
}
