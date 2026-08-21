package org.dromara.common.tdengine.core;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

/**
 * taos数据库操作基础类
 *
 * @author gssong
 * @since 2025-10-20 09:22
 */

public interface BaseTaosMapper<T extends BaseTaosModel<T>> extends BaseMapper<T> {

    /**
     * 创建默认数据库
     *
     * @param databaseName taos实体
     */
    default void createDatabase(String databaseName, JdbcTemplate jdbcTemplate) {
        String sql = "create database if not exists " + databaseName;
        jdbcTemplate.update(sql);
    }

    /**
     * 创建具有过期时间的数据库
     *
     * @param databaseName 数据库名
     * @param duration     过期间隔时间
     * @param keep         保留数据时间
     */
    default void createDatabaseDuration(String databaseName, String duration, String keep, JdbcTemplate jdbcTemplate) {
        String sql = "create database IF not exists " + databaseName + " duration " + duration + " keep " + keep;
        jdbcTemplate.update(sql);
    }

    /**
     * 创建超级表
     *
     * @param databaseName 数据库名
     * @param stableName   超级表名
     * @param createValues 创建超级表语句
     */
    default void createSTable(String databaseName, String stableName, String createValues, JdbcTemplate jdbcTemplate) {
        String sql = "create stable IF not exists " + databaseName + StrUtil.DOT + stableName + StrUtil.SPACE + createValues;
        jdbcTemplate.update(sql);
    }

    /**
     * 删除超级表
     *
     * @param databaseName 数据库名
     * @param stableName   超级表名
     */
    default void dropSuperTable(String databaseName, String stableName, JdbcTemplate jdbcTemplate) {
        String sql = "DROP STABLE IF EXISTS " + databaseName + StrUtil.DOT + stableName;
        jdbcTemplate.update(sql);
    }

    /**
     * 删除表
     *
     * @param databaseName 数据库名
     * @param tableName    表名
     */
    default void dropTable(String databaseName, String tableName, JdbcTemplate jdbcTemplate) {
        String sql = "DROP TABLE IF EXISTS " + databaseName + StrUtil.DOT + tableName;
        jdbcTemplate.update(sql);
    }

    /**
     * 新增数据
     *
     * @param databaseName 数据库名
     * @param tableName    表名
     * @param stableName   超级表名
     * @param insertTag    标签
     * @param insertValue  值
     * @return 影响行数
     */
    default int insert(String databaseName, String tableName, String stableName, String insertTag, String insertValue, JdbcTemplate jdbcTemplate) {
        String sql = "INSERT INTO " + databaseName + StrUtil.DOT + tableName + " using " + databaseName + StrUtil.DOT + stableName + StrUtil.SPACE + insertTag + StrUtil.SPACE + insertValue;
        return jdbcTemplate.update(sql);
    }

    /**
     * 批量新增
     *
     * @param databaseName 数据库名
     * @param tableName    表名
     * @param stableName   超级表名
     * @param insertSql    批量新增语句
     * @return 影响行数
     */
    default int insertBatch(String databaseName, String tableName, String stableName, String insertSql, JdbcTemplate jdbcTemplate) {
        String sql = "INSERT INTO " + databaseName + StrUtil.DOT + tableName + " using " + databaseName + StrUtil.DOT + stableName + StrUtil.SPACE + insertSql;
        return jdbcTemplate.update(sql);
    }

    /**
     * 获取taos所有数据库名方法
     *
     * @return 数据库名list
     */
    default List<String> showDatabases(JdbcTemplate jdbcTemplate) {
        String sql = "show databases";
        return jdbcTemplate.queryForList(sql, String.class);
    }

    /**
     * 获取实体类对应数据库下所有超级表名方法
     *
     * @param databaseName 数据库名
     * @return 数据库下所有超级表list
     */
    default List<String> showSTables(String databaseName, JdbcTemplate jdbcTemplate) {
        String sql = "show " + databaseName + ".stables";
        return jdbcTemplate.queryForList(sql, String.class);
    }

    /**
     * 获取实体类对应数据库下所有表名方法
     *
     * @param databaseName 数据库名
     * @return 数据库下所有表list
     */
    default List<String> showTables(String databaseName, JdbcTemplate jdbcTemplate) {
        String sql = "show " + databaseName + ".tables";
        return jdbcTemplate.queryForList(sql, String.class);
    }

    /**
     * 切换数据库
     *
     * @param databaseName 数据库名
     */
    default void useDatabase(String databaseName, JdbcTemplate jdbcTemplate) {
        String sql = "use " + databaseName;
        jdbcTemplate.update(sql);
    }

    /**
     * 创建数据流
     *
     * @param streamName    流名称
     * @param streamOptions 流参数
     * @param stbName       超级表名称
     * @param subquery      查询语句
     */
    default void createStream(String streamName, String streamOptions, String stbName, String subquery, JdbcTemplate jdbcTemplate) {
        String sql = "CREATE STREAM IF NOT EXISTS " + streamName + StrUtil.SPACE + streamOptions + " INTO " + stbName + " AS " + subquery;
        jdbcTemplate.update(sql);
    }
}



