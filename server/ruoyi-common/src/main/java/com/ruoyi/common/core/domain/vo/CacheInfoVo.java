package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** Redis 运行概况、键数和命令统计。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CacheInfoVo {
    /** 当前 Redis 数据库的键总数 */
    private Long dbSize;
    /** Redis 实例的基本信息和运行指标 */
    private Info info;
    /** Redis 命令调用统计 */
    private List<CommandStat> commandStats;

    /** Redis 实例的运行指标。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Info {
        /** Redis 版本号 */
        @JsonProperty("redis_version")
        private String redisVersion;
        /**
         * Redis 运行模式
         *
         * @see com.ruoyi.common.enums.RedisMode
         */
        @JsonProperty("redis_mode")
        private String redisMode;
        /** Redis 监听的 TCP 端口 */
        @JsonProperty("tcp_port")
        private String tcpPort;
        /** 已连接的客户端数量 */
        @JsonProperty("connected_clients")
        private String connectedClients;
        /** 实例连续运行天数 */
        @JsonProperty("uptime_in_days")
        private String uptimeInDays;
        /** Redis 已使用内存，含单位 */
        @JsonProperty("used_memory_human")
        private String usedMemoryHuman;
        /** 后台子进程累计消耗的用户态 CPU 时间（秒） */
        @JsonProperty("used_cpu_user_children")
        private String usedCpuUserChildren;
        /** 配置的内存上限，含单位 */
        @JsonProperty("maxmemory_human")
        private String maxmemoryHuman;
        /**
         * Redis 是否开启 AOF 持久化
         *
         * @see com.ruoyi.common.enums.BinaryFlag
         */
        @JsonProperty("aof_enabled")
        private String aofEnabled;
        /**
         * 最近一次在后台保存 Redis 快照的结果
         *
         * @see com.ruoyi.common.enums.RedisSaveStatus
         */
        @JsonProperty("rdb_last_bgsave_status")
        private String rdbLastBgsaveStatus;
        /** 即时网络接收速率（KB/s） */
        @JsonProperty("instantaneous_input_kbps")
        private String instantaneousInputKbps;
        /** 即时网络发送速率（KB/s） */
        @JsonProperty("instantaneous_output_kbps")
        private String instantaneousOutputKbps;
    }

    /** 单条 Redis 命令的累计调用统计。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class CommandStat {
        /** Redis 命令名称 */
        private String name;
        /** 该命令的累计调用次数，以字符串返回 */
        private String value;
    }
}
