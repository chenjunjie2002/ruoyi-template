package com.ruoyi.common.enums;

import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ErrorCodeEnums implements IEnums<String, Integer> {
    SUCCESS("操作成功", HttpStatus.SUCCESS),
    FAIL("操作失败", HttpStatus.ERROR);

    private final String label;
    private final Integer value;
}
