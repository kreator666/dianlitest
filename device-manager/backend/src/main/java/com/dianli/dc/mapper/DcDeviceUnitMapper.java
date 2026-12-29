package com.dianli.dc.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.dianli.dc.entity.DcDeviceUnit;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 设备机位明细 Mapper
 */
public interface DcDeviceUnitMapper extends BaseMapper<DcDeviceUnit> {

    /**
     * 查询指定机架中被占用的 U 位及其所属设备信息（用于冲突提示）
     *
     * @param rackId      机架 ID
     * @param unitNos     U 位列表
     * @param excludeDeviceId 编辑时排除的设备 ID，可为空
     * @return 冲突明细：unit_no / device_id / device_name / shelf_order_no
     */
    @Select("<script>" +
            "SELECT u.unit_no AS unitNo, u.device_id AS deviceId, " +
            "       d.device_name AS deviceName, d.shelf_order_no AS shelfOrderNo " +
            "FROM dc_device_unit u " +
            "JOIN dc_device d ON d.id = u.device_id " +
            "WHERE u.rack_id = #{rackId} " +
            "AND u.unit_no IN <foreach collection='unitNos' item='u' open='(' separator=',' close=')'>#{u}</foreach> " +
            "<if test='excludeDeviceId != null'>AND u.device_id != #{excludeDeviceId}</if> " +
            "ORDER BY u.unit_no" +
            "</script>")
    List<UnitConflictRow> findConflicts(@Param("rackId") Long rackId,
                                        @Param("unitNos") List<Integer> unitNos,
                                        @Param("excludeDeviceId") Long excludeDeviceId);
}
