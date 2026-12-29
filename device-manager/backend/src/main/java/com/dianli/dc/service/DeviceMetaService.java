package com.dianli.dc.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.dianli.dc.common.BizException;
import com.dianli.dc.entity.DcDeviceMeta;
import com.dianli.dc.mapper.DcDeviceMetaMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 设备元数据服务：设备类型 + 品牌 + 型号 作为一条档案维护
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceMetaService {

    private final DcDeviceMetaMapper metaMapper;

    /**
     * 查询全部元数据（按类型、品牌、型号排序，供前端级联下拉与管理界面使用）
     *
     * @return 元数据列表
     */
    public List<DcDeviceMeta> listAll() {
        return metaMapper.selectList(new QueryWrapper<DcDeviceMeta>()
                .orderByAsc("device_type")
                .orderByAsc("brand")
                .orderByAsc("model"));
    }

    /**
     * 新增元数据档案：三者组合不允许重复
     *
     * @param deviceType 设备类型
     * @param brand      品牌
     * @param model      型号
     * @return 新增后的档案
     */
    public DcDeviceMeta add(String deviceType, String brand, String model) {
        String type = deviceType.trim();
        String b = brand.trim();
        String m = model.trim();
        Long count = metaMapper.selectCount(new QueryWrapper<DcDeviceMeta>()
                .eq("device_type", type)
                .eq("brand", b)
                .eq("model", m));
        if (count != null && count > 0) {
            throw BizException.of(400, "相同的 类型+品牌+型号 档案已存在");
        }
        DcDeviceMeta meta = new DcDeviceMeta();
        meta.setDeviceType(type);
        meta.setBrand(b);
        meta.setModel(m);
        meta.setCreateTime(LocalDateTime.now());
        metaMapper.insert(meta);
        return meta;
    }

    /**
     * 删除元数据档案（设备上已录入的文本不受影响）
     *
     * @param id 档案 ID
     */
    public void deleteById(Long id) {
        int deleted = metaMapper.deleteById(id);
        if (deleted == 0) {
            throw BizException.of(400, "档案不存在或已被删除");
        }
    }

    /**
     * 元数据自动 upsert：保存设备时，新出现的 类型+品牌+型号 组合自动沉淀为档案；
     * 三者任一为空则跳过；任何异常仅记录日志，不影响主流程
     *
     * @param deviceType 设备类型
     * @param brand      品牌
     * @param model      型号
     */
    public void upsertQuietly(String deviceType, String brand, String model) {
        if (isBlank(deviceType) || isBlank(brand) || isBlank(model)) {
            return;
        }
        try {
            String type = deviceType.trim();
            String b = brand.trim();
            String m = model.trim();
            Long count = metaMapper.selectCount(new QueryWrapper<DcDeviceMeta>()
                    .eq("device_type", type)
                    .eq("brand", b)
                    .eq("model", m));
            if (count == null || count == 0) {
                DcDeviceMeta meta = new DcDeviceMeta();
                meta.setDeviceType(type);
                meta.setBrand(b);
                meta.setModel(m);
                meta.setCreateTime(LocalDateTime.now());
                metaMapper.insert(meta);
            }
        } catch (Exception e) {
            log.warn("设备元数据自动写入失败：type={}, brand={}, model={}", deviceType, brand, model, e);
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
