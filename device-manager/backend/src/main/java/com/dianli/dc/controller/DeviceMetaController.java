package com.dianli.dc.controller;

import com.dianli.dc.common.Result;
import com.dianli.dc.dto.DeviceMetaSaveDTO;
import com.dianli.dc.entity.DcDeviceMeta;
import com.dianli.dc.service.DeviceMetaService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 设备元数据接口：设备类型 + 品牌 + 型号 一条档案的查询、新增、删除
 */
@RestController
@RequestMapping("/api/device-metas")
@RequiredArgsConstructor
public class DeviceMetaController {

    private final DeviceMetaService metaService;

    /**
     * 查询全部元数据档案
     *
     * @return 元数据列表
     */
    @GetMapping
    public Result<List<DcDeviceMeta>> list() {
        return Result.success(metaService.listAll());
    }

    /**
     * 新增元数据档案
     *
     * @param dto 设备类型 + 品牌 + 型号
     * @return 新增后的档案
     */
    @PostMapping
    public Result<DcDeviceMeta> add(@Validated @RequestBody DeviceMetaSaveDTO dto) {
        return Result.success(metaService.add(dto.getDeviceType(), dto.getBrand(), dto.getModel()));
    }

    /**
     * 删除元数据档案
     *
     * @param id 档案 ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        metaService.deleteById(id);
        return Result.success();
    }
}
