import request from '@/utils/request'
import type {R} from '@/types'

interface MemoryInfo {
    total: number
    used: number
    free: number
    usage: number
}

export interface ServerInfo {
    cpu: {cpuNum: number, used: number, sys: number, free: number}
    mem: MemoryInfo
    jvm: MemoryInfo & {
        name: string
        version: string
        startTime: string
        runTime: string
        home: string
        inputArgs: string
    }
    sys: {computerName: string, osName: string, computerIp: string, osArch: string, userDir: string}
    sysFiles: {
        dirName: string
        sysTypeName: string
        typeName: string
        total: string
        free: string
        used: string
        usage: number
    }[]
}

// 获取服务信息
export function getServer(): Promise<R<ServerInfo>> {
    return request({
        url: '/monitor/server',
        method: 'get'
    })
}
