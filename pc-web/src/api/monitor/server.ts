import {query} from '@/utils/request'
import type {R} from '@/types'

/** 内存使用情况，物理内存以 GiB 计，JVM 内存以 MiB 计。 */
interface MemoryInfo {
    /** 总容量 */
    total: number
    /** 已用容量 */
    used: number
    /** 空闲容量 */
    free: number
    /** 使用率，单位为百分比 */
    usage: number
}

/** 主机、虚拟机和磁盘的监控快照。 */
export interface ServerInfo {
    /** 处理器核心数和各项占用百分比 */
    cpu: {
        /** 逻辑处理器数量 */
        cpuNum: number,
        /** 用户态 CPU 占比，单位为百分比 */
        used: number,
        /** 系统态 CPU 占比，单位为百分比 */
        sys: number,
        /** 空闲 CPU 占比，单位为百分比 */
        free: number
    }
    /** 主机内存使用情况，容量单位为 GiB */
    mem: MemoryInfo
    /** Java 虚拟机信息，内存容量单位为 MiB */
    jvm: MemoryInfo & {
        /** 虚拟机名称 */
        name: string
        /** Java 版本 */
        version: string
        /** JVM 启动时间 */
        startTime: string
        /** JVM 已运行时长 */
        runTime: string
        /** Java 安装目录 */
        home: string
        /** JVM 启动参数 */
        inputArgs: string
    }
    /** 主机及运行环境 */
    sys: {
        /** 主机名 */
        computerName: string,
        /** 操作系统名称 */
        osName: string,
        /** 主机 IP */
        computerIp: string,
        /** 操作系统架构 */
        osArch: string,
        /** 服务进程工作目录 */
        userDir: string
    }
    /** 已挂载文件系统的容量和使用率 */
    sysFiles: {
        /** 挂载目录 */
        dirName: string
        /** 文件系统类型 */
        sysTypeName: string
        /** 存储设备类型 */
        typeName: string
        /** 总容量 */
        total: string
        /** 空闲容量 */
        free: string
        /** 已用容量 */
        used: string
        /** 使用率，单位为百分比 */
        usage: number
    }[]
}

/**
 * 获取服务器运行状态。 `POST /monitor/server`
 * 采集处理器、物理内存、JVM、主机及文件系统的当前指标。
 *
 * @returns 服务器资源使用快照
 */
export function getServer(): Promise<R<ServerInfo>> {
    return query<R<ServerInfo>>('/monitor/server')
}
