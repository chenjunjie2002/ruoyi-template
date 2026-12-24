import request from '@/utils/request'
import type {R, JobQueryParams, SysJob, TableDataInfo} from '@/types'

// 查询定时任务调度列表
export function listJob(query: JobQueryParams): Promise<TableDataInfo<SysJob>> {
    return request({
        url: '/monitor/job/list',
        method: 'get',
        params: query
    })
}

// 查询定时任务调度详细
export function getJob(jobId: number): Promise<R<SysJob>> {
    return request({
        url: '/monitor/job/' + jobId,
        method: 'get'
    })
}

// 新增定时任务调度
export function addJob(data: SysJob): Promise<R> {
    const {jobName, jobGroup, invokeTarget, cronExpression, misfirePolicy, concurrent, status, remark} = data
    return request({
        url: '/monitor/job',
        method: 'post',
        data: {jobName, jobGroup, invokeTarget, cronExpression, misfirePolicy, concurrent, status, remark}
    })
}

// 修改定时任务调度
export function updateJob(data: SysJob): Promise<R> {
    const {
        jobId, jobName, jobGroup, invokeTarget, cronExpression, misfirePolicy, concurrent, status,
        remark
    } = data
    return request({
        url: '/monitor/job',
        method: 'put',
        data: {
            jobId, jobName, jobGroup, invokeTarget, cronExpression, misfirePolicy, concurrent, status,
            remark
        }
    })
}

// 删除定时任务调度
export function delJob(jobId: number | number[]): Promise<R> {
    return request({
        url: '/monitor/job/' + jobId,
        method: 'delete'
    })
}

// 任务状态修改
export function changeJobStatus(jobId: number, status: string): Promise<R> {
    const data = {
        jobId,
        status
    }
    return request({
        url: '/monitor/job/changeStatus',
        method: 'put',
        data: data
    })
}

// 定时任务立即执行一次
export function runJob(jobId: number, jobGroup: string): Promise<R> {
    const data = {
        jobId,
        jobGroup
    }
    return request({
        url: '/monitor/job/run',
        method: 'put',
        data: data
    })
}
