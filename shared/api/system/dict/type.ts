import type {HttpClient} from '../../client'
import type {R, PageRes, DictTypeQueryParams, SysDictType} from '../../../types'

/** 字典类型和缓存的跨端调用接口。 */
export interface DictTypeApi {
    /**
     * 分页查询字典类型。 `POST /system/dict/type/list`
     * 按字典名称、类型标识、状态和创建时间等条件筛选。
     *
     * @param filters - 字典类型筛选条件和分页参数
     * @returns 字典类型列表及分页信息
     */
    listType(filters: DictTypeQueryParams): Promise<PageRes<SysDictType>>
    /**
     * 获取字典类型详情。 `POST /system/dict/type/detail`
     * 使用类型编号读取字典的名称、标识和状态。
     *
     * @param dictId - 字典类型编号
     * @returns 字典类型配置及版本号
     */
    getType(dictId: string): Promise<R<SysDictType>>
    /**
     * 新增字典类型。 `POST /system/dict/type/add`
     * 类型标识必须唯一，供字典数据和下拉选项查询使用。
     *
     * @param data - 字典名称、类型标识和状态
     * @returns 字典类型创建结果，data 为空
     */
    addType(data: SysDictType): Promise<R<void>>
    /**
     * 修改字典类型。 `POST /system/dict/type/edit`
     * 按版本更新类型配置，更换类型标识后保留原有字典数据关联。
     *
     * @param data - 字典类型编号、版本号及类型配置
     * @returns 字典类型修改结果，data 为空
     */
    updateType(data: SysDictType): Promise<R<void>>
    /**
     * 删除字典类型。 `POST /system/dict/type/remove`
     * 如类型下仍有字典数据，须先移除或迁移这些数据。
     *
     * @param dictId - 单个字典类型编号或编号列表
     * @returns 字典类型删除结果，data 为空
     */
    delType(dictId: string | string[]): Promise<R<void>>
    /**
     * 刷新字典缓存。 `POST /system/dict/type/refreshCache`
     * 清除原有字典缓存，按类型重新加载正常状态的字典数据。
     *
     * @returns 字典缓存刷新结果，data 为空
     */
    refreshCache(): Promise<R<void>>
    /**
     * 获取字典类型选项。 `POST /system/dict/type/optionselect`
     * 按编号顺序返回全部类型，选项中包含状态。
     *
     * @returns 未分页的字典类型选项列表
     */
    optionselect(): Promise<R<SysDictType[]>>
}

/**
 * 将字典类型和缓存接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的字典类型和缓存接口
 */
export function createDictTypeApi(http: HttpClient): DictTypeApi {
    return {
        // 查询字典类型列表
        listType(filters: DictTypeQueryParams): Promise<PageRes<SysDictType>> {
            return http.query<PageRes<SysDictType>>('/system/dict/type/list', filters)
        },

        // 查询字典类型详细
        getType(dictId: string): Promise<R<SysDictType>> {
            return http.query<R<SysDictType>>('/system/dict/type/detail', {dictId})
        },

        // 新增字典类型
        addType(data: SysDictType): Promise<R<void>> {
            const {dictName, dictType, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/type/add', {dictName, dictType, status, remark})
        },

        // 修改字典类型
        updateType(data: SysDictType): Promise<R<void>> {
            const {version, dictId, dictName, dictType, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/type/edit', {version, dictId, dictName, dictType, status, remark})
        },

        // 删除字典类型
        delType(dictId: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/type/remove', {dictIds: Array.isArray(dictId) ? dictId : [dictId]})
        },

        // 刷新字典缓存
        refreshCache(): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/type/refreshCache')
        },

        // 获取字典选择框列表
        optionselect(): Promise<R<SysDictType[]>> {
            return http.query<R<SysDictType[]>>('/system/dict/type/optionselect')
        }
    }
}
