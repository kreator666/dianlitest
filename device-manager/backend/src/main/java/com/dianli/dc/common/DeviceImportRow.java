package com.dianli.dc.common;

import com.dianli.dc.dto.DeviceSaveDTO;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Excel 导入行对象：继承设备保存 DTO（ID 类字段），额外携带名称与行号
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DeviceImportRow extends DeviceSaveDTO {

    /** Excel 行号（从 1 开始，含表头） */
    private Integer rowNum;

    /** 所属机房名称（导入按名称 find-or-create） */
    private String roomName;

    /** 所属区域名称 */
    private String regionName;

    /** 机架名称 */
    private String rackName;
}
