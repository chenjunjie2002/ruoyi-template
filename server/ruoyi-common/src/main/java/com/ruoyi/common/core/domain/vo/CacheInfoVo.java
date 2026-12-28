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
    /**
     * 当前 Redis 数据库的键总数
     *
     * @required
     * @NotNull
     */
    private Long dbSize;
    /**
     * Redis 实例的基本信息和运行指标
     *
     * @required
     * @NotNull
     */
    private Info info;
    /**
     * Redis 命令调用统计
     *
     * @required
     * @NotNull
     */
    private List<CommandStat> commandStats;

    /** Redis 实例的运行指标。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Info {
        /**
         * Redis 版本号
         *
         * @required
         * @Nullable
         */
        @JsonProperty("redis_version")
        private String redisVersion;
        /**
         * Redis 运行模式
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.RedisMode
         */
        @JsonProperty("redis_mode")
        private String redisMode;
        /**
         * Redis 监听的 TCP 端口
         *
         * @required
         * @Nullable
         */
        @JsonProperty("tcp_port")
        private String tcpPort;
        /**
         * 已连接的客户端数量
         *
         * @required
         * @Nullable
         */
        @JsonProperty("connected_clients")
        private String connectedClients;
        /**
         * 实例连续运行天数
         *
         * @required
         * @Nullable
         */
        @JsonProperty("uptime_in_days")
        private String uptimeInDays;
        /**
         * Redis 已使用内存，含单位
         *
         * @required
         * @Nullable
         */
        @JsonProperty("used_memory_human")
        private String usedMemoryHuman;
        /**
         * 后台子进程累计消耗的用户态 CPU 时间（秒）
         *
         * @required
         * @Nullable
         */
        @JsonProperty("used_cpu_user_children")
        private String usedCpuUserChildren;
        /**
         * 配置的内存上限，含单位
         *
         * @required
         * @Nullable
         */
        @JsonProperty("maxmemory_human")
        private String maxmemoryHuman;
        /**
         * Redis 是否开启 AOF 持久化
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.BinaryFlag
         */
        @JsonProperty("aof_enabled")
        private String aofEnabled;
        /**
         * 最近一次在后台保存 Redis 快照的结果
         *
         * @required
         * @Nullable
         * @see com.ruoyi.common.enums.RedisSaveStatus
         */
        @JsonProperty("rdb_last_bgsave_status")
        private String rdbLastBgsaveStatus;
        /**
         * 即时网络接收速率（KB/s）
         *
         * @required
         * @Nullable
         */
        @JsonProperty("instantaneous_input_kbps")
        private String instantaneousInputKbps;
        /**
         * 即时网络发送速率（KB/s）
         *
         * @required
         * @Nullable
         */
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
        /**
         * Redis 命令名称
         *
         * @required
         * @NotNull
         */
        private String name;
        /**
         * 该命令的累计调用次数，以字符串返回
         *
         * @required
         * @Nullable
         */
        private String value;
    }
}
