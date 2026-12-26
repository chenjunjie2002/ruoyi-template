package com.ruoyi.common.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 在写入方法的事务内比较实际记录。默认取首个参数中的主键，批量和关联操作显式指定。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ChangeAudit {
    String source();

    String action();

    String[] relations() default {};

    /**
     * 对象与入口不同时指定，例如角色管理中的用户授权。
     */
    String objectType() default "";

    /**
     * 主键参数下标。默认直接取首个参数，支持主键和主键数组。
     */
    int idArgument() default 0;

    /**
     * 入参为实体时用 Lombok Fields 常量指定主键。
     */
    String idField() default "";

    /**
     * 按行提交时共用同一个操作编号，未指定时自动生成。
     */
    int batchArgument() default -1;

    /**
     * 同一个导入方法既可新增也可修改时，标识新增的布尔参数下标。
     */
    int insertArgument() default -1;

    /**
     * 仅普通资料字段变化时，是否允许提交后独立保存并在失败时告警。
     */
    boolean profile() default false;
}
