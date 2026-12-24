package com.ruoyi.common.core.domain.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class CacheInfoVo {
    private Long dbSize;
    private Info info;
    private List<CommandStat> commandStats;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Info {
        @JsonProperty("redis_version")
        private String redisVersion;
        @JsonProperty("redis_mode")
        private String redisMode;
        @JsonProperty("tcp_port")
        private String tcpPort;
        @JsonProperty("connected_clients")
        private String connectedClients;
        @JsonProperty("uptime_in_days")
        private String uptimeInDays;
        @JsonProperty("used_memory_human")
        private String usedMemoryHuman;
        @JsonProperty("used_cpu_user_children")
        private String usedCpuUserChildren;
        @JsonProperty("maxmemory_human")
        private String maxmemoryHuman;
        @JsonProperty("aof_enabled")
        private String aofEnabled;
        @JsonProperty("rdb_last_bgsave_status")
        private String rdbLastBgsaveStatus;
        @JsonProperty("instantaneous_input_kbps")
        private String instantaneousInputKbps;
        @JsonProperty("instantaneous_output_kbps")
        private String instantaneousOutputKbps;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class CommandStat {
        private String name;
        private String value;
    }
}
