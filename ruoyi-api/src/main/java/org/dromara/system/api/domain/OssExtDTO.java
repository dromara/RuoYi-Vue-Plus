package org.dromara.system.api.domain;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * OSS扩展字段对象，对应 OSS ext1 JSON 字符串。
 *
 * @author AprilWind
 */
@Data
public class OssExtDTO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属业务类型。
     */
    private String bizType;

    /**
     * 文件大小，单位字节。
     */
    private Long fileSize;

    /**
     * 文件MIME类型。
     */
    private String contentType;

    /**
     * 来源标识。
     */
    private String source;

    /**
     * 上传IP地址。
     */
    private String uploadIp;

    /**
     * 附件说明或备注。
     */
    private String remark;

    /**
     * 附件标签。
     */
    private List<String> tags;

    /**
     * 业务绑定ID。
     */
    private String refId;

    /**
     * 绑定业务类型。
     */
    private String refType;

    /**
     * 是否为临时文件。
     */
    private Boolean isTemp;

    /**
     * 文件MD5值。
     */
    private String md5;

    /**
     * 原始路径。
     */
    private String originalPath;
}
