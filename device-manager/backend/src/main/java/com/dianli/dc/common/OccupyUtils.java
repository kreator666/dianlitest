package com.dianli.dc.common;

import java.util.Collections;
import java.util.List;

/**
 * 机位工具：一个设备只占用一个确定的 U 位，占用位置为单个数字（如 7），范围 1~机架实际 U 数。
 * 批量录入请使用 Excel 导入。
 */
public final class OccupyUtils {

    /** U 位最小值 */
    public static final int MIN_UNIT = 1;

    /** U 位默认最大值（标准机架 47U） */
    public static final int MAX_UNIT = 47;

    private OccupyUtils() {
    }

    /**
     * 解析占用位置为 U 位列表（按默认上限 47 校验）
     *
     * @param occupy 原始字符串，必须为单个数字，如 7
     * @return 单元素 U 位列表
     * @throws BizException 格式非法或越界时抛出
     */
    public static List<Integer> parse(String occupy) {
        return parse(occupy, MAX_UNIT);
    }

    /**
     * 解析占用位置为 U 位列表
     *
     * @param occupy  原始字符串，必须为单个数字，如 7
     * @param maxUnit 该机架的实际 U 位上限（一般 47）
     * @return 单元素 U 位列表
     * @throws BizException 格式非法或越界时抛出
     */
    public static List<Integer> parse(String occupy, int maxUnit) {
        if (occupy == null || occupy.trim().isEmpty()) {
            throw BizException.of(400, "占用位置不能为空");
        }
        String text = occupy.trim();
        if (!text.matches("\\d{1,2}")) {
            throw BizException.of(400,
                    "占用位置须为 1~" + maxUnit + " 的单个数字（一个设备只占用一个 U 位，批量录入请使用 Excel 导入）");
        }
        int unit = Integer.parseInt(text);
        if (unit < MIN_UNIT || unit > maxUnit) {
            throw BizException.of(400, "占用位置越界：该机架 U 位范围为 " + MIN_UNIT + "~" + maxUnit);
        }
        return Collections.singletonList(unit);
    }
}
