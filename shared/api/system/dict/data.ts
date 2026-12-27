import type {HttpClient} from '../../client'
import type {R, PageRes, DictDataQueryParams, SysDictData, DictItem} from '../../../types'

/** 字典数据的跨端调用接口。 */
export interface DictDataApi {
    /**
     * 分页查询字典数据。 `POST /system/dict/data/list`
     * 按所属类型、标签、状态等筛选字典项。
     *
     * @param filters - 字典数据筛选条件和分页参数
     * @returns 字典数据列表及分页信息
     */
    listData(filters: DictDataQueryParams): Promise<PageRes<SysDictData>>
    /**
     * 获取字典数据详情。 `POST /system/dict/data/detail`
     * 使用字典项编号查询单条记录。
     *
     * @param dictCode - 字典项编号
     * @returns 字典项配置及版本号
     */
    getData(dictCode: string): Promise<R<SysDictData>>
    /**
     * 按类型获取字典选项。 `POST /system/dict/data/type`
     * 按类型标识读取正常状态的字典项，供表单选择和列表显示。
     *
     * @param dictType - 字典类型标识
     * @returns 字典选项列表，无可用项时为空列表
     */
    getDicts(dictType: string): Promise<R<DictItem[]>>
    /**
     * 新增字典数据。 `POST /system/dict/data/add`
     * 在指定类型下添加字典项并更新相应缓存。
     *
     * @param data - 所属类型、标签、键值、排序和样式配置
     * @returns 字典项创建结果，data 为空
     */
    addData(data: SysDictData): Promise<R<void>>
    /**
     * 修改字典数据。 `POST /system/dict/data/edit`
     * 按版本更新字典项，变更所属类型时同步更新相关缓存。
     *
     * @param data - 字典项编号、版本号及字典项配置
     * @returns 字典项修改结果，data 为空
     */
    updateData(data: SysDictData): Promise<R<void>>
    /**
     * 删除字典数据。 `POST /system/dict/data/remove`
     * 按编号移除选中的字典项并刷新相关缓存。
     *
     * @param dictCode - 单个字典项编号或编号列表
     * @returns 字典项删除结果，data 为空
     */
    delData(dictCode: string | string[]): Promise<R<void>>
}

/**
 * 将字典数据接口绑定到当前端的请求层。
 *
 * @param http - 负责认证、版本检测和错误处理的客户端
 * @returns 使用该客户端的字典数据接口
 */
export function createDictDataApi(http: HttpClient): DictDataApi {
    return {
        // 查询字典数据列表
        listData(filters: DictDataQueryParams): Promise<PageRes<SysDictData>> {
            return http.query<PageRes<SysDictData>>('/system/dict/data/list', filters)
        },

        // 查询字典数据详细
        getData(dictCode: string): Promise<R<SysDictData>> {
            return http.query<R<SysDictData>>('/system/dict/data/detail', {dictCode})
        },

        // 根据字典类型查询字典数据信息
        getDicts(dictType: string): Promise<R<DictItem[]>> {
            return http.query<R<DictItem[]>>('/system/dict/data/type', {dictType})
        },

        // 新增字典数据
        addData(data: SysDictData): Promise<R<void>> {
            const {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark}: typeof data = data
            return http.post<R<void>>('/system/dict/data/add', {dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status, remark})
        },

        // 修改字典数据
        updateData(data: SysDictData): Promise<R<void>> {
            const {
                version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault, status,
                remark
            }: typeof data = data
            return http.post<R<void>>('/system/dict/data/edit', {
                version, dictCode, dictSort, dictLabel, dictValue, dictType, cssClass, listClass, isDefault,
                status, remark
            })
        },

        // 删除字典数据
        delData(dictCode: string | string[]): Promise<R<void>> {
            return http.post<R<void>>('/system/dict/data/remove', {dictCodes: Array.isArray(dictCode) ? dictCode : [dictCode]})
        }
    }
}
