import request from '@/utils/request'
import type {R, GenPreviewFile, GenQueryParams, GenTable, GenTableInfoResult, TableDataInfo} from '@/types'

// 查询生成表数据
export function listTable(query: GenQueryParams): Promise<TableDataInfo<GenTable>> {
    return request({
        url: '/tool/gen/list',
        method: 'get',
        params: query
    })
}

// 查询db数据库列表
export function listDbTable(query: GenQueryParams): Promise<TableDataInfo<GenTable>> {
    return request({
        url: '/tool/gen/db/list',
        method: 'get',
        params: query
    })
}

// 查询表详细信息
export function getGenTable(tableId: number): Promise<R<GenTableInfoResult>> {
    return request({
        url: '/tool/gen/' + tableId,
        method: 'get'
    })
}

// 修改代码生成信息
export function updateGenTable(data: GenTable): Promise<R> {
    const {
        tableId, tableName, tableComment, subTableName, subTableFkName, className, tplCategory, tplWebType,
        packageName, moduleName, businessName, functionName, functionAuthor, formColNum, genType, genPath,
        remark, treeCode, treeParentCode, treeName, parentMenuId, view, columns
    } = data
    return request({
        url: '/tool/gen',
        method: 'put',
        data: {
            tableId, tableName, tableComment, subTableName, subTableFkName, className, tplCategory, tplWebType,
            packageName, moduleName, businessName, functionName, functionAuthor, formColNum, genType, genPath,
            remark, treeCode, treeParentCode, treeName, parentMenuId, genView: view ? '1' : '0', columns
        }
    })
}

// 导入表
export function importTable(data: {tables: string, tplWebType: string}): Promise<R> {
    return request({
        url: '/tool/gen/importTable',
        method: 'post',
        params: data
    })
}

// 创建表
export function createTable(data: unknown): Promise<R> {
    return request({
        url: '/tool/gen/createTable',
        method: 'post',
        params: data
    })
}

// 预览生成代码
export function previewTable(tableId: number): Promise<R<GenPreviewFile[]>> {
    return request({
        url: '/tool/gen/preview/' + tableId,
        method: 'get'
    })
}

// 删除表数据
export function delTable(tableId: number | number[]): Promise<R> {
    return request({
        url: '/tool/gen/' + tableId,
        method: 'delete'
    })
}

// 生成代码（自定义路径）
export function genCode(tableName: string): Promise<R> {
    return request({
        url: '/tool/gen/genCode/' + tableName,
        method: 'get'
    })
}

// 同步数据库
export function synchDb(tableName: string): Promise<R> {
    return request({
        url: '/tool/gen/synchDb/' + tableName,
        method: 'get'
    })
}

