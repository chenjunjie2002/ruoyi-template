import type {BaseEntity, BasePageDto} from '../common'

/** 字典分页查询参数 */
export interface DictTypeQueryParams extends BasePageDto {
    /** 字典名称 */
    dictName?: string
    /** 字典类型 */
    dictType?: string
    /** 状态 */
    status?: string
    /** 创建时间 */
    beginTime?: string
    endTime?: string
    filterDictId?: string
    filterRemark?: string
    beginCreateTime?: string
    endCreateTime?: string
    filterCreateBy?: string
    filterUpdateBy?: string
    beginUpdateTime?: string
    endUpdateTime?: string
}

/** 字典数据查询参数 */
export interface DictDataQueryParams extends BasePageDto {
    /** 字典名称 */
    dictName?: string
    /** 字典标签 */
    dictLabel?: string
    /** 字典类型 */
    dictType?: string
    /** 状态 */
    status?: string
    filterDictCode?: string
    filterDictValue?: string
    filterDictSort?: string
    filterRemark?: string
    beginCreateTime?: string
    endCreateTime?: string
    filterCssClass?: string
    filterListClass?: string
    filterIsDefault?: string
    filterCreateBy?: string
    filterUpdateBy?: string
    beginUpdateTime?: string
    endUpdateTime?: string
}

/** 字典类型信息 */
export type SysDictType = BaseEntity & {
    /** 字典编号 */
    dictId?: string
    /** 字典名称 */
    dictName?: string
    /** 字典类型 */
    dictType?: string
    /** 状态（0正常 1停用） */
    status?: '0' | '1'
}

/** 字典数据信息 */
export type SysDictData = BaseEntity & {
    /** 字典编码 */
    dictCode?: string
    /** 字典标签 */
    dictLabel?: string
    /** 字典键值 */
    dictValue?: string
    /** 字典类型 */
    dictType?: string
    /** 样式属性 */
    cssClass?: string
    /** 表格字典样式 */
    listClass?: 'default' | 'primary' | 'success' | 'info' | 'warning' | 'danger'
    /** 字典排序 */
    dictSort?: number
    /** 是否默认（Y是 N否） */
    isDefault?: 'Y' | 'N'
    /** 状态（0正常 1停用） */
    status?: '0' | '1'
}

/** 字典下拉接口的标签和值均为字符串。 */
export type DictItem = SysDictData & Required<Pick<SysDictData, 'dictLabel' | 'dictValue' | 'listClass' | 'cssClass'>>
