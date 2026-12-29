package com.dianli.dc.controller;

import com.dianli.dc.common.Result;
import com.dianli.dc.dto.RegionSaveDTO;
import com.dianli.dc.entity.DcRegion;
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
 * 区域管理接口
 */
@RestController
@RequestMapping("/api/regions")
@RequiredArgsConstructor
public class RegionController {

    private final BaseDataService baseDataService;

    /** 区域列表，可按机房过滤 */
    @GetMapping
    public Result<List<DcRegion>> list(@RequestParam(required = false) Long roomId) {
        return Result.success(baseDataService.listRegions(roomId));
    }

    /** 新增区域 */
    @PostMapping
    public Result<DcRegion> create(@Validated @RequestBody RegionSaveDTO dto) {
        return Result.success(baseDataService.createRegion(dto.getRoomId(), dto.getRegionName().trim()));
    }

    /** 编辑区域 */
    @PutMapping("/{id}")
    public Result<DcRegion> update(@PathVariable Long id, @Validated @RequestBody RegionSaveDTO dto) {
        return Result.success(baseDataService.updateRegion(id, dto.getRoomId(), dto.getRegionName().trim()));
    }

    /** 删除区域（存在下级机架或设备时禁止删除） */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        baseDataService.deleteRegion(id);
        return Result.success();
    }
}
