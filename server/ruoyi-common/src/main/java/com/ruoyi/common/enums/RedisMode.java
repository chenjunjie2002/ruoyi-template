package com.ruoyi.common.enums;

import com.ruoyi.common.interf.IEnums;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** 缓存服务报告的 Redis 运行模式。 */
@Getter
@AllArgsConstructor
public enum RedisMode implements IEnums<String, String> {
    /** 单机（standalone） */
    STANDALONE("单机", "standalone"),
    /** 集群（cluster） */
    CLUSTER("集群", "cluster"),
    /** 哨兵（sentinel） */
    SENTINEL("哨兵", "sentinel");

    /** 枚举项的中文显示名称 */
    private final String label;
    /** 用于传输或持久化的业务代码 */
    private final String value;
}
