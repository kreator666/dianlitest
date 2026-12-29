package com.dianli.dc.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 设备导入结果
 */
@Data
public class ImportResult implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成功导入条数 */
    private Integer successCount = 0;

    /** 失败行明细 */
    private List<ImportError> errors;

    public void addSuccess() {
        this.successCount++;
    }
}
