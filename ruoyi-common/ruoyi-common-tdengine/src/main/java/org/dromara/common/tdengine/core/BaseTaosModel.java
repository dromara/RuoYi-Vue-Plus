package org.dromara.common.tdengine.core;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.activerecord.AbstractModel;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.core.utils.ObjectUtils;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serial;
import java.sql.Timestamp;

/**
 * taos基础实体类
 *
 * @author gssong
 * @since 2025-10-20 09:23
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class BaseTaosModel<T extends AbstractModel<T>> extends AbstractModel<T> implements TaosBaseInterface {

    @Serial
    private static final long serialVersionUID = 2537647301574172972L;

    /**
     * 时间戳
     */
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Timestamp ts;

    /**
     * 数据库名
     */
    @JsonIgnore
    @TableField(exist = false)
    private String databaseName;

    /**
     * 超级表名
     */
    @JsonIgnore
    @TableField(exist = false)
    private String stableName;

    /**
     * 表名
     */
    @JsonIgnore
    @TableField(exist = false)
    private String tableName;

    /**
     * insertValue相关语句
     */
    @JsonIgnore
    @TableField(exist = false)
    private String insertValue;

    /**
     * insertTag相关语句
     */
    @JsonIgnore
    @TableField(exist = false)
    private String insertTag;

    /**
     * 建表相关语句
     */
    @JsonIgnore
    @TableField(exist = false)
    private String createValues;

    /**
     * 批量新增语句
     */
    @JsonIgnore
    @TableField(exist = false)
    private String batchSql;

    /**
     * 初始化相关语句方法
     *
     * @param baseTaosModel taos基础实体类
     */
    public void init(BaseTaosModel<?> baseTaosModel) {

        // 如果时间戳为空，默认当前时间
        if (ObjectUtils.isEmpty(this.ts)) {
            this.ts = new Timestamp(System.currentTimeMillis());
            baseTaosModel.setTs(this.ts);
        }

        // 如果数据库为空，默认从@TableName获取
        if (StringUtils.isEmpty(this.databaseName)) {
            this.databaseName = getDatabaseName(baseTaosModel);
            baseTaosModel.setDatabaseName(this.databaseName);
        }

        // 如果超级表为空，默认从@TableName获取
        if (StringUtils.isEmpty(this.stableName)) {
            this.stableName = getSTableName(baseTaosModel);
            baseTaosModel.setStableName(this.stableName);
        }

        // 获取value和tag语句
        this.insertValue = getInsertValue(baseTaosModel);
        this.insertTag = getInsertTag(baseTaosModel);
        this.createValues = getCreateSql();
    }

    /**
     * 重写构造方法，初始化成员变量，减少taos的null值存储
     */
    public BaseTaosModel() {
        setStringFieldsToEmpty(this);
    }

}
