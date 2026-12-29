package com.dianli.dc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dianli.dc.common.BizException;
import com.dianli.dc.entity.DcDevice;
import com.dianli.dc.entity.DcRoom;
import com.dianli.dc.entity.DcRack;
import com.dianli.dc.entity.DcRegion;
import com.dianli.dc.mapper.DcDeviceMapper;
import com.dianli.dc.mapper.DcRackMapper;
import com.dianli.dc.mapper.DcRegionMapper;
import com.dianli.dc.mapper.DcRoomMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 基础数据服务：机房 / 区域 / 机架 三级 CRUD
 */
@Service
@RequiredArgsConstructor
public class BaseDataService {

    private final DcRoomMapper roomMapper;
    private final DcRegionMapper regionMapper;
    private final DcRackMapper rackMapper;
    private final DcDeviceMapper deviceMapper;

    // ---------------- 机房 ----------------

    public List<DcRoom> listRooms() {
        return roomMapper.selectList(new QueryWrapper<DcRoom>().orderByAsc("id"));
    }

    public DcRoom createRoom(String roomName) {
        checkRoomNameUnique(roomName, null);
        DcRoom room = new DcRoom();
        room.setRoomName(roomName);
        room.setCreateTime(LocalDateTime.now());
        roomMapper.insert(room);
        return room;
    }

    public DcRoom updateRoom(Long id, String roomName) {
        DcRoom room = requireRoom(id);
        checkRoomNameUnique(roomName, id);
        room.setRoomName(roomName);
        roomMapper.updateById(room);
        return room;
    }

    public void deleteRoom(Long id) {
        requireRoom(id);
        if (regionMapper.selectCount(new QueryWrapper<DcRegion>().eq("room_id", id)) > 0
                || deviceMapper.selectCount(new QueryWrapper<DcDevice>().eq("room_id", id)) > 0) {
            throw BizException.of(400, "存在下级数据/设备，无法删除");
        }
        roomMapper.deleteById(id);
    }

    // ---------------- 区域 ----------------

    public List<DcRegion> listRegions(Long roomId) {
        QueryWrapper<DcRegion> qw = new QueryWrapper<>();
        if (roomId != null) {
            qw.eq("room_id", roomId);
        }
        return regionMapper.selectList(qw.orderByAsc("id"));
    }

    public DcRegion createRegion(Long roomId, String regionName) {
        requireRoom(roomId);
        checkRegionNameUnique(roomId, regionName, null);
        DcRegion region = new DcRegion();
        region.setRoomId(roomId);
        region.setRegionName(regionName);
        region.setCreateTime(LocalDateTime.now());
        regionMapper.insert(region);
        return region;
    }

    public DcRegion updateRegion(Long id, Long roomId, String regionName) {
        DcRegion region = requireRegion(id);
        requireRoom(roomId);
        checkRegionNameUnique(roomId, regionName, id);
        region.setRoomId(roomId);
        region.setRegionName(regionName);
        regionMapper.updateById(region);
        return region;
    }

    public void deleteRegion(Long id) {
        requireRegion(id);
        if (rackMapper.selectCount(new QueryWrapper<DcRack>().eq("region_id", id)) > 0
                || deviceMapper.selectCount(new QueryWrapper<DcDevice>().eq("region_id", id)) > 0) {
            throw BizException.of(400, "存在下级数据/设备，无法删除");
        }
        regionMapper.deleteById(id);
    }

    // ---------------- 机架 ----------------

    public List<DcRack> listRacks(Long regionId) {
        QueryWrapper<DcRack> qw = new QueryWrapper<>();
        if (regionId != null) {
            qw.eq("region_id", regionId);
        }
        return rackMapper.selectList(qw.orderByAsc("id"));
    }

    public DcRack createRack(Long regionId, String rackName, Integer totalUnits) {
        requireRegion(regionId);
        checkRackNameUnique(regionId, rackName, null);
        DcRack rack = new DcRack();
        rack.setRegionId(regionId);
        rack.setRackName(rackName);
        rack.setTotalUnits(totalUnits != null ? totalUnits : 47);
        rack.setCreateTime(LocalDateTime.now());
        rackMapper.insert(rack);
        return rack;
    }

    public DcRack updateRack(Long id, Long regionId, String rackName, Integer totalUnits) {
        DcRack rack = requireRack(id);
        requireRegion(regionId);
        checkRackNameUnique(regionId, rackName, id);
        rack.setRegionId(regionId);
        rack.setRackName(rackName);
        if (totalUnits != null) {
            rack.setTotalUnits(totalUnits);
        }
        rackMapper.updateById(rack);
        return rack;
    }

    public void deleteRack(Long id) {
        requireRack(id);
        if (deviceMapper.selectCount(new QueryWrapper<DcDevice>().eq("rack_id", id)) > 0) {
            throw BizException.of(400, "存在下级数据/设备，无法删除");
        }
        rackMapper.deleteById(id);
    }

    // ---------------- 供设备模块复用的查询 ----------------

    public DcRoom requireRoom(Long id) {
        DcRoom room = roomMapper.selectById(id);
        if (room == null) {
            throw BizException.of(400, "机房不存在");
        }
        return room;
    }

    public DcRegion requireRegion(Long id) {
        DcRegion region = regionMapper.selectById(id);
        if (region == null) {
            throw BizException.of(400, "区域不存在");
        }
        return region;
    }

    public DcRack requireRack(Long id) {
        DcRack rack = rackMapper.selectById(id);
        if (rack == null) {
            throw BizException.of(400, "机架不存在");
        }
        return rack;
    }

    /** 机房名称唯一性校验（编辑时排除自身） */
    private void checkRoomNameUnique(String roomName, Long excludeId) {
        QueryWrapper<DcRoom> qw = new QueryWrapper<DcRoom>().eq("room_name", roomName);
        if (excludeId != null) {
            qw.ne("id", excludeId);
        }
        if (roomMapper.selectCount(qw) > 0) {
            throw BizException.of(400, "机房名称已存在");
        }
    }

    /** 同一机房下区域名称唯一性校验 */
    private void checkRegionNameUnique(Long roomId, String regionName, Long excludeId) {
        QueryWrapper<DcRegion> qw = new QueryWrapper<DcRegion>()
                .eq("room_id", roomId).eq("region_name", regionName);
        if (excludeId != null) {
            qw.ne("id", excludeId);
        }
        if (regionMapper.selectCount(qw) > 0) {
            throw BizException.of(400, "区域名称已存在");
        }
    }

    /** 同一区域下机架名称唯一性校验 */
    private void checkRackNameUnique(Long regionId, String rackName, Long excludeId) {
        QueryWrapper<DcRack> qw = new QueryWrapper<DcRack>()
                .eq("region_id", regionId).eq("rack_name", rackName);
        if (excludeId != null) {
            qw.ne("id", excludeId);
        }
        if (rackMapper.selectCount(qw) > 0) {
            throw BizException.of(400, "机架名称已存在");
        }
    }
}
