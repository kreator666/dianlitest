# -*- coding: utf-8 -*-
"""生成设备导入测试数据（占用位置为单个数字，一行一台设备，类型/品牌/型号为真实配套组合）"""
import os
from openpyxl import Workbook

OUT = r"D:\agent\dianlitest\device-manager\test-data"
os.makedirs(OUT, exist_ok=True)

HEADERS = ["所属机房名称", "所属区域", "机架名称", "资源申请单", "上架单号", "部门",
           "占用位置", "设备类型", "设备名称", "设备品牌", "设备型号"]

DEPTS = ["运维部", "信息部", "网络部", "系统部"]
TYPES = ["服务器", "交换机", "防火墙", "存储", "负载均衡"]

# 类型 -> 该类型下真实的 品牌/型号 组合
META_POOL = {
    "服务器": [("华为", "2288H V5"), ("Dell", "R750"), ("浪潮", "NF5280M6"), ("联想", "SR650")],
    "交换机": [("华为", "S5735"), ("Cisco", "C9300"), ("H3C", "S6520X")],
    "防火墙": [("华为", "USG6000E"), ("H3C", "F1000-AK"), ("深信服", "AF-2000")],
    "存储": [("华为", "OceanStor 5300"), ("Dell", "PowerVault ME5")],
    "负载均衡": [("F5", "BIG-IP VE"), ("深信服", "AD-1000")],
}


def make_rows(prefix, room, region, rack, positions, start=0):
    rows = []
    for i, pos in enumerate(positions, 1):
        n = start + i
        dtype = TYPES[(n - 1) % len(TYPES)]
        pairs = META_POOL[dtype]
        brand, model = pairs[((n - 1) // len(TYPES)) % len(pairs)]
        rows.append([room, region, rack,
                     f"APPLY-{prefix}-{i:03d}", f"SHELF-{prefix}-{i:03d}",
                     DEPTS[(n - 1) % len(DEPTS)], str(pos), dtype,
                     f"测试设备-{prefix}-{i:03d}", brand, model])
    return rows


def write_xlsx(name, rows):
    wb = Workbook()
    ws = wb.active
    ws.title = "设备导入"
    ws.append(HEADERS)
    for r in rows:
        ws.append(r)
    wb.save(os.path.join(OUT, name))
    print(f"OK {name} ({len(rows)} rows)")


# 文件1：全部合法 —— 机房01/A区/R01机柜 15 台 + 机房02/B区/A01机柜 8 台
rows1 = make_rows("T01", "机房01", "A区", "R01机柜", range(1, 16))
rows1 += make_rows("T02", "机房02", "B区", "A01机柜", range(1, 9), start=15)
write_xlsx("01_正常导入_23台设备.xlsx", rows1)

# 文件2：合法 + 各种错误行混合（错误行应被逐行拦截并返回原因）
rows2 = make_rows("T03", "机房01", "A区", "R01机柜", [20, 21], start=23)      # 合法
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-001", "SHELF-X-001",
              "运维部", "1-3", "服务器", "格式错误-区间", "华为", "2288H V5"])   # 错误：占用位置不是单个数字
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-002", "SHELF-X-002",
              "运维部", "48", "服务器", "越界48U", "华为", "2288H V5"])          # 错误：47U机架占48位
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-003", "SHELF-X-003",
              "运维部", "5", "服务器", "与库中设备冲突", "华为", "2288H V5"])    # 错误：与文件1已导入的5号位冲突
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-004", "SHELF-DUP-001",
              "运维部", "30", "服务器", "重复单号甲", "华为", "2288H V5"])       # 与下一行文件内重复上架单号
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-005", "SHELF-DUP-001",
              "运维部", "31", "服务器", "重复单号乙", "华为", "2288H V5"])       # 错误：文件内重复上架单号
rows2.append(["机房01", "A区", "R01机柜", "APPLY-X-006", "SHELF-X-006",
              "运维部", "32", "服务器", "", "华为", "2288H V5"])                 # 错误：缺设备名称
rows2.append(["机房01", "A区", "", "APPLY-X-007", "SHELF-X-007",
              "运维部", "33", "服务器", "缺机架名称", "华为", "2288H V5"])       # 错误：缺机架名称
rows2.append(["机房02", "B区", "A01机柜", "APPLY-X-008", "SHELF-X-008",
              "运维部", "22", "服务器", "文件内机位冲突甲", "华为", "2288H V5"]) # 与下一行同机柜同位置
rows2.append(["机房02", "B区", "A01机柜", "APPLY-X-009", "SHELF-X-009",
              "运维部", "22", "服务器", "文件内机位冲突乙", "华为", "2288H V5"]) # 错误：文件内机位冲突
write_xlsx("02_含错误行_校验测试.xlsx", rows2)
