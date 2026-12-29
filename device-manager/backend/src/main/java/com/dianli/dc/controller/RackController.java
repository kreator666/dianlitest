package com.dianli.dc.controller;

import com.dianli.dc.common.Result;
import com.dianli.dc.dto.RackSaveDTO;
import com.dianli.dc.entity.DcRack;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 机架管理接口
 */
@RestController
@RequestMapping("/api/racks")
@RequiredArgsConstructor
public class RackController {

    private final BaseDataService baseDataService;

    /** 机架列表，可按区域过滤 */
    @GetMapping
    public Result<List<DcRack>> list(@RequestParam(required = false) Long regionId) {
        return Result.success(baseDataService.listRacks(regionId));
    }

    /** 新增机架 */
    @PostMapping
    public Result<DcRack> create(@Validated @RequestBody RackSaveDTO dto) {
        return Result.success(baseDataService.createRack(dto.getRegionId(), dto.getRackName().trim(), dto.getTotalUnits()));
    }

    /** 编辑机架 */
    @PutMapping("/{id}")
    public Result<DcRack> update(@PathVariable Long id, @Validated @RequestBody RackSaveDTO dto) {
        return Result.success(baseDataService.updateRack(id, dto.getRegionId(), dto.getRackName().trim(), dto.getTotalUnits()));
    }

    /** 删除机架（存在设备时禁止删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        baseDataService.deleteRack(id);
        return Result.success();
    }
}
