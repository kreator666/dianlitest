package com.dianli.dc.controller;

import com.dianli.dc.common.Result;
import com.dianli.dc.dto.RoomSaveDTO;
import com.dianli.dc.entity.DcRoom;
import com.dianli.dc.service.BaseDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 机房管理接口
 */
@RestController
@RequestMapping("/api/rooms")
@RequiredArgsConstructor
public class RoomController {

    private final BaseDataService baseDataService;

    /** 机房列表 */
    @GetMapping
    public Result<List<DcRoom>> list() {
        return Result.success(baseDataService.listRooms());
    }

    /** 新增机房 */
    @PostMapping
    public Result<DcRoom> create(@Validated @RequestBody RoomSaveDTO dto) {
        return Result.success(baseDataService.createRoom(dto.getRoomName().trim()));
    }

    /** 编辑机房 */
    @PutMapping("/{id}")
    public Result<DcRoom> update(@PathVariable Long id, @Validated @RequestBody RoomSaveDTO dto) {
        return Result.success(baseDataService.updateRoom(id, dto.getRoomName().trim()));
    }

    /** 删除机房（存在下级区域或设备时禁止删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        baseDataService.deleteRoom(id);
        return Result.success();
    }
}
