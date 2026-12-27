package com.ruoyi.common.core.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.io.Serial;
import java.util.ArrayList;
import java.util.List;

/**
 * 通用树形记录的父子关系与显示顺序。
 *
 * @author ruoyi
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Accessors(chain = true)
@FieldNameConstants
@AllArgsConstructor
@NoArgsConstructor
public class TreeEntity extends BaseEntity {
    /** Java 序列化版本标识 */
    @Serial
    private static final long serialVersionUID = 1L;

    /** 父节点名称 */
    private String parentName;

    /** 父节点编号 */
    private String parentId;

    /**
     * 显示顺序
     */
    private Integer orderNum;

    /** 从根到父节点的祖级路径 */
    private String ancestors;

    /** 当前节点的直接子节点 */
    private List<?> children = new ArrayList<Object>();
}
