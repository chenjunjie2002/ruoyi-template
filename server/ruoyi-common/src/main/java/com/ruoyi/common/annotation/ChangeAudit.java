package com.ruoyi.common.annotation;

import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** 在写入方法的事务内比较实际记录。默认取首个参数中的主键，批量和关联操作显式指定。 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ChangeAudit {
    /**
     * 指定触发本次变更的业务入口。
     *
     * @return 变更来源标识
     * @see com.ruoyi.common.enums.ChangeSource
     */
    ChangeSource source();

    /**
     * 指定本次操作的审计动作。
     *
     * @return 新增、修改或授权等动作标识
     * @see com.ruoyi.common.enums.ChangeAction
     */
    ChangeAction action();

    /**
     * 声明需随主记录一同比较的关联字段。
     *
     * @return 需要采集前后快照的字段名数组
     */
    String[] relations() default {};

    /**
     * 指定实际变更的对象类型，例如角色授权操作变更的是用户。
     *
     * @return 被变更的业务对象类型
     * @see com.ruoyi.common.enums.ChangeObjectType
     */
    ChangeObjectType objectType();

    /**
     * 定位包含主键、主键数组或业务对象的实参。
     *
     * @return 从零开始的参数下标
     */
    int idArgument() default 0;

    /**
     * 入参为实体时，用 Lombok 生成的字段常量指定主键。
     *
     * @return 主键字段名，留空时直接使用参数值
     */
    String idField() default "";

    /**
     * 指定逐行处理时传递共享操作编号的参数。
     *
     * @return 参数下标，负值表示自动生成编号
     */
    int batchArgument() default -1;

    /**
     * 在同一导入方法中按布尔参数区分新增和修改。
     *
     * @return 新增标志的参数下标，负值表示不区分
     */
    int insertArgument() default -1;

    /**
     * 指定普通资料变更是否允许在事务提交后独立写入审计。
     *
     * @return 允许提交后保存并对失败告警时为 true
     */
    boolean profile() default false;
}
