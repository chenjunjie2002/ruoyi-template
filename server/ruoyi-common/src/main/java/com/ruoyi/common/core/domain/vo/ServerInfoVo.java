package com.ruoyi.common.core.domain.vo;

import com.ruoyi.common.utils.Arith;
import com.ruoyi.common.utils.DateUtils;
import java.lang.management.ManagementFactory;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

import java.util.List;

/** 服务器主机、内存、虚拟机和文件系统的运行快照。 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class ServerInfoVo {
    /**
     * 处理器采样指标
     *
     * @required
     * @NotNull
     */
    private Cpu cpu;
    /**
     * 物理内存用量
     *
     * @required
     * @NotNull
     */
    private Mem mem;
    /**
     * 当前 Java 虚拟机运行指标
     *
     * @required
     * @NotNull
     */
    private Jvm jvm;
    /**
     * 服务器主机信息
     *
     * @required
     * @NotNull
     */
    private Sys sys;
    /**
     * 已挂载的文件系统及空间用量
     *
     * @required
     * @NotNull
     */
    private List<SysFile> sysFiles;

    /** 处理器采样数据。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Cpu {
        /**
         * 逻辑处理器数量
         *
         * @required
         * @NotNull
         */
        private int cpuNum;
        /**
         * 采样区间内 CPU 总时钟增量的 100 倍
         *
         * @required
         * @NotNull
         */
        private double total;
        /**
         * 系统态 CPU 使用率（%）
         *
         * @required
         * @NotNull
         */
        private double sys;
        /**
         * 用户态 CPU 使用率（%）
         *
         * @required
         * @NotNull
         */
        private double used;
        /**
         * CPU 等待 I/O 的时间占比（%）
         *
         * @required
         * @NotNull
         */
        private double wait;
        /**
         * CPU 空闲时间占比（%）
         *
         * @required
         * @NotNull
         */
        private double free;

        /**
         * 计算采样区间内 CPU 总时钟增量的 100 倍。
         *
         * @return 采样区间内 CPU 总时钟增量的 100 倍
         */
        public double getTotal() {
            return Arith.round(Arith.mul(total, 100), 2);
        }

        /**
         * 计算系统态 CPU 使用率。
         *
         * @return 系统态 CPU 使用率（%）
         */
        public double getSys() {
            return total <= 0 ? 0 : Arith.round(Arith.mul(sys / total, 100), 2);
        }

        /**
         * 计算用户态 CPU 使用率。
         *
         * @return 用户态 CPU 使用率（%）
         */
        public double getUsed() {
            return total <= 0 ? 0 : Arith.round(Arith.mul(used / total, 100), 2);
        }

        /**
         * 计算CPU 等待 I/O 的时间占比。
         *
         * @return CPU 等待 I/O 的时间占比（%）
         */
        public double getWait() {
            return total <= 0 ? 0 : Arith.round(Arith.mul(wait / total, 100), 2);
        }

        /**
         * 计算CPU 空闲时间占比。
         *
         * @return CPU 空闲时间占比（%）
         */
        public double getFree() {
            return total <= 0 ? 0 : Arith.round(Arith.mul(free / total, 100), 2);
        }
    }

    /** 物理内存采样数据。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Mem {
        /**
         * 物理内存总量（GiB）
         *
         * @required
         * @NotNull
         */
        private double total;
        /**
         * 已用物理内存（GiB）
         *
         * @required
         * @NotNull
         */
        private double used;
        /**
         * 可用物理内存（GiB）
         *
         * @required
         * @NotNull
         */
        private double free;

        /**
         * 计算物理内存总量。
         *
         * @return 物理内存总量（GiB）
         */
        public double getTotal() {
            return Arith.div(total, (1024 * 1024 * 1024), 2);
        }

        /**
         * 计算已用物理内存。
         *
         * @return 已用物理内存（GiB）
         */
        public double getUsed() {
            return Arith.div(used, (1024 * 1024 * 1024), 2);
        }

        /**
         * 计算可用物理内存。
         *
         * @return 可用物理内存（GiB）
         */
        public double getFree() {
            return Arith.div(free, (1024 * 1024 * 1024), 2);
        }

        /**
         * 计算物理内存使用率。
         *
         * @required
         * @NotNull
         * @return 物理内存使用率（%）
         */
        public double getUsage() {
            return total <= 0 ? 0 : Arith.mul(Arith.div(used, total, 4), 100);
        }
    }

    /** Java 虚拟机运行信息。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Jvm {
        /**
         * JVM 已分配内存（MiB）
         *
         * @required
         * @NotNull
         */
        private double total;
        /**
         * JVM 最大可用内存（MiB）
         *
         * @required
         * @NotNull
         */
        private double max;
        /**
         * JVM 已分配内存中的空闲量（MiB）
         *
         * @required
         * @NotNull
         */
        private double free;
        /**
         * Java 运行时版本
         *
         * @required
         * @NotNull
         */
        private String version;
        /**
         * Java 安装目录
         *
         * @required
         * @NotNull
         */
        private String home;

        /**
         * 计算JVM 已分配内存。
         *
         * @return JVM 已分配内存（MiB）
         */
        public double getTotal() {
            return Arith.div(total, (1024 * 1024), 2);
        }

        /**
         * 获取JVM 可用的最大内存。
         *
         * @return JVM 可用的最大内存（MiB）
         */
        public double getMax() {
            return Arith.div(max, (1024 * 1024), 2);
        }

        /**
         * 计算JVM 已分配内存中的空闲量。
         *
         * @return JVM 已分配内存中的空闲量（MiB）
         */
        public double getFree() {
            return Arith.div(free, (1024 * 1024), 2);
        }

        /**
         * 计算JVM 已用内存。
         *
         * @required
         * @NotNull
         * @return JVM 已用内存（MiB）
         */
        public double getUsed() {
            return Arith.div(total - free, (1024 * 1024), 2);
        }

        /**
         * 计算JVM 已分配内存的使用率。
         *
         * @required
         * @NotNull
         * @return JVM 已分配内存的使用率（%）
         */
        public double getUsage() {
            return total <= 0 ? 0 : Arith.mul(Arith.div(total - free, total, 4), 100);
        }

        /**
         * 获取Java 虚拟机名称。
         *
         * @required
         * @NotNull
         * @return Java 虚拟机名称
         */
        public String getName() {
            return ManagementFactory.getRuntimeMXBean().getVmName();
        }

        /**
         * 获取JVM 启动时间。
         *
         * @required
         * @NotNull
         * @return JVM 启动时间（yyyy-MM-dd HH:mm:ss）
         */
        public String getStartTime() {
            return DateUtils.parseDateToStr(DateUtils.YYYY_MM_DD_HH_MM_SS, DateUtils.getServerStartDate());
        }

        /**
         * 计算JVM 从启动至今的运行时长。
         *
         * @required
         * @NotNull
         * @return JVM 从启动至今的运行时长
         */
        public String getRunTime() {
            return DateUtils.timeDistance(DateUtils.getNowDate(), DateUtils.getServerStartDate());
        }

        /**
         * 获取JVM 启动参数的文本表示。
         *
         * @required
         * @NotNull
         * @return JVM 启动参数的文本表示
         */
        public String getInputArgs() {
            return ManagementFactory.getRuntimeMXBean().getInputArguments().toString();
        }
    }

    /** 服务器主机与操作系统信息。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class Sys {
        /**
         * 服务器主机名
         *
         * @required
         * @NotNull
         */
        private String computerName;
        /**
         * 服务器 IP 地址
         *
         * @required
         * @NotNull
         */
        private String computerIp;
        /**
         * 应用工作目录
         *
         * @required
         * @NotNull
         */
        private String userDir;
        /**
         * 操作系统名称
         *
         * @required
         * @NotNull
         */
        private String osName;
        /**
         * 操作系统架构
         *
         * @required
         * @NotNull
         */
        private String osArch;
    }

    /** 单个文件系统的容量与使用情况。 */
    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    @Accessors(chain = true)
    @FieldNameConstants
    public static class SysFile {
        /**
         * 文件系统挂载目录
         *
         * @required
         * @NotNull
         */
        private String dirName;
        /**
         * 文件系统格式
         *
         * @required
         * @NotNull
         */
        private String sysTypeName;
        /**
         * 文件系统描述
         *
         * @required
         * @NotNull
         */
        private String typeName;
        /**
         * 文件系统总容量，含单位
         *
         * @required
         * @NotNull
         */
        private String total;
        /**
         * 可用空间，含单位
         *
         * @required
         * @NotNull
         */
        private String free;
        /**
         * 已用空间，含单位
         *
         * @required
         * @NotNull
         */
        private String used;
        /**
         * 已用空间百分比
         *
         * @required
         * @NotNull
         */
        private double usage;
    }
}
