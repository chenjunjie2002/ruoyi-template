package com.ruoyi.common.core.domain.vo;

import com.ruoyi.common.utils.Arith;
import com.ruoyi.common.utils.DateUtils;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.lang.management.ManagementFactory;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class ServerInfoVo {
    private Cpu cpu;
    private Mem mem;
    private Jvm jvm;
    private Sys sys;
    private List<SysFile> sysFiles;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Cpu {
        private int cpuNum;
        private double total;
        private double sys;
        private double used;
        private double wait;
        private double free;

        public double getTotal() {
            return Arith.round(Arith.mul(total, 100), 2);
        }

        public double getSys() {
            return Arith.round(Arith.mul(sys / total, 100), 2);
        }

        public double getUsed() {
            return Arith.round(Arith.mul(used / total, 100), 2);
        }

        public double getWait() {
            return Arith.round(Arith.mul(wait / total, 100), 2);
        }

        public double getFree() {
            return Arith.round(Arith.mul(free / total, 100), 2);
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Mem {
        private double total;
        private double used;
        private double free;

        public double getTotal() {
            return Arith.div(total, (1024 * 1024 * 1024), 2);
        }

        public double getUsed() {
            return Arith.div(used, (1024 * 1024 * 1024), 2);
        }

        public double getFree() {
            return Arith.div(free, (1024 * 1024 * 1024), 2);
        }

        public double getUsage() {
            return Arith.mul(Arith.div(used, total, 4), 100);
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Jvm {
        private double total;
        private double max;
        private double free;
        private String version;
        private String home;

        public double getTotal() {
            return Arith.div(total, (1024 * 1024), 2);
        }

        public double getMax() {
            return Arith.div(max, (1024 * 1024), 2);
        }

        public double getFree() {
            return Arith.div(free, (1024 * 1024), 2);
        }

        public double getUsed() {
            return Arith.div(total - free, (1024 * 1024), 2);
        }

        public double getUsage() {
            return Arith.mul(Arith.div(total - free, total, 4), 100);
        }

        public String getName() {
            return ManagementFactory.getRuntimeMXBean().getVmName();
        }

        public String getStartTime() {
            return DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, DateUtils.getServerStartDate());
        }

        public String getRunTime() {
            return DateUtils.timeDistance(DateUtils.getNowDate(), DateUtils.getServerStartDate());
        }

        public String getInputArgs() {
            return ManagementFactory.getRuntimeMXBean().getInputArguments().toString();
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Sys {
        private String computerName;
        private String computerIp;
        private String userDir;
        private String osName;
        private String osArch;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class SysFile {
        private String dirName;
        private String sysTypeName;
        private String typeName;
        private String total;
        private String free;
        private String used;
        private double usage;
    }
}
