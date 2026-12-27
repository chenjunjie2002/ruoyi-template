/** Redis 当前库的键数量及实例运行信息。 */
export interface CacheInfo {
    /** 当前数据库中的键总数 */
    dbSize: number
    /** 按 Redis 命令统计的调用次数 */
    commandStats: {
        /** Redis 命令名 */
        name: string,
        /** 调用次数，以字符串返回 */
        value: string
    }[]
    /** Redis 实例信息 */
    info: {
        /** Redis 版本号 */
        redis_version: string
        /**
         * 实例运行模式
         *
         * @see [RedisMode.value](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RedisMode.java)
         */
        redis_mode: string
        /** 监听端口 */
        tcp_port: string
        /** 当前客户端连接数 */
        connected_clients: string
        /** 实例已运行天数 */
        uptime_in_days: string
        /** 已用内存的可读文本 */
        used_memory_human: string
        /** 子进程累计用户态 CPU 时间，单位为秒 */
        used_cpu_user_children: string
        /** 实例内存上限的可读文本 */
        maxmemory_human: string
        /**
         * 是否启用 AOF 持久化，1 启用，0 关闭
         *
         * @see [BinaryFlag.value](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/BinaryFlag.java)
         */
        aof_enabled: string
        /**
         * 最近一次后台保存 RDB 的状态
         *
         * @see [RedisSaveStatus.value](../../../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/RedisSaveStatus.java)
         */
        rdb_last_bgsave_status: string
        /** 当前入站流量速率，单位为 KB/s */
        instantaneous_input_kbps: string
        /** 当前出站流量速率，单位为 KB/s */
        instantaneous_output_kbps: string
    }
}

/** 缓存分组、键名或键值的展示数据。 */
export interface SysCache {
    /** 缓存分组，查询键列表时传入带前缀分隔符的原值 */
    cacheName?: string;
    /** 缓存值详情中的展示键名已去除分组前缀，删除时须使用完整键名 */
    cacheKey?: string;
    /** 缓存内容 */
    cacheValue?: string;
    /** 备注 */
    remark?: string;
}
