package com.dianli.dc.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 导入错误明细
 */
@Data
public class ImportError implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Excel 行号（从 1 开始） */
    private Integer row;

    /** 错误信息 */
    private String message;

    public ImportError(Integer row, String message) {
        this.row = row;
        this.message = message;
    }
}
