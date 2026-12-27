package com.ruoyi.common.enums;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 统一响应使用的业务状态码和默认提示。六位业务码由三位模块号和三位顺序号组成。 */
@Getter
@AllArgsConstructor
public enum ErrorCodeEnums implements IEnums<String, Integer> {
    /** 操作成功（200） */
    SUCCESS("操作成功", HttpStatus.SUCCESS),
    /** 操作失败（500） */
    FAIL("操作失败", HttpStatus.ERROR),

    // 六位业务码由三位模块号和三位顺序号组成。已发布的值不得改号、复用。
    /** 请求参数不正确（100001） */
    INVALID_ARGUMENT("请求参数不正确", 100001),
    /** 记录不存在或已被修改，请刷新后重试（100002） */
    VERSION_CONFLICT("记录不存在或已被修改，请刷新后重试", 100002),

    // 地区管理
    /** 地区不存在（120001） */
    REGION_NOT_FOUND("地区不存在", 120001),
    /** 行政区划代码应为六位数字（120002） */
    REGION_CODE_INVALID("行政区划代码应为六位数字", 120002),
    /** 行政区划代码已存在（120003） */
    REGION_CODE_EXISTS("行政区划代码已存在", 120003),
    /** 行政区划代码不可修改（120004） */
    REGION_CODE_IMMUTABLE("行政区划代码不可修改", 120004),
    /** 省级地区不能设置上级地区（120005） */
    REGION_PROVINCE_HAS_PARENT("省级地区不能设置上级地区", 120005),
    /** 请选择有效的上级地区（120006） */
    REGION_PARENT_NOT_FOUND("请选择有效的上级地区", 120006),
    /** 上级地区的行政级别无效（120007） */
    REGION_PARENT_LEVEL_INVALID("上级地区的行政级别无效", 120007),
    /** 请先调整下级地区的行政级别（120008） */
    REGION_CHILD_LEVEL_CONFLICT("请先调整下级地区的行政级别", 120008),
    /** 地区不存在或已被修改，请刷新后重试（120009） */
    REGION_VERSION_CONFLICT("地区不存在或已被修改，请刷新后重试", 120009),
    /** 新增地区失败（120010） */
    REGION_CREATE_FAILED("新增地区失败", 120010),

    // 节假日日历
    /** 年份超出节假日数据范围（121001） */
    HOLIDAY_YEAR_INVALID("年份超出节假日数据范围", 121001),
    /** 该年度节假日安排尚未发布（121002） */
    HOLIDAY_UNPUBLISHED("该年度节假日安排尚未发布", 121002),
    /** 节假日数据暂不可用，请稍后重试（121003） */
    HOLIDAY_UNAVAILABLE("节假日数据暂不可用，请稍后重试", 121003),
    /** 节假日数据校验失败，已保留原有记录（121004） */
    HOLIDAY_INVALID("节假日数据校验失败，已保留原有记录", 121004),
    /** 该年度暂无节假日数据，请先同步（121005） */
    HOLIDAY_NOT_SYNCED("该年度暂无节假日数据，请先同步", 121005),
    /** 年度节假日安排已变更，请重新同步（121006） */
    HOLIDAY_SYNC_CONFLICT("年度节假日安排已变更，请重新同步", 121006);

    /** 返回给调用方的默认提示 */
    private final String label;
    /** 写入统一响应 code 字段的业务状态码 */
    private final Integer value;
}
