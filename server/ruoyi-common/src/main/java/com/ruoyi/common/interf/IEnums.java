package com.ruoyi.common.interf;

import com.fasterxml.jackson.annotation.JsonValue;

import java.io.Serializable;

public interface IEnums<J, E extends Serializable> extends com.baomidou.mybatisplus.annotation.IEnum<E> {

    @JsonValue
    J getLabel();

    E getValue();


}
