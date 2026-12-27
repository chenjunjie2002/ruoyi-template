import type {BaseEntity, BasePageDto} from '../common'

/** 字典分页查询参数 */
export interface DictTypeQueryParams extends BasePageDto {
    /** 字典名称 */
    dictName?: string
    /** 字典类型 */
    dictType?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /** 创建时间 */
    beginTime?: string
    /** 创建时间上限 */
    endTime?: string
    /** 精确匹配字典类型编号 */
    filterDictId?: string
    /** 备注关键字 */
    filterRemark?: string
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /** 创建人账号关键字 */
    filterCreateBy?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endUpdateTime?: string
}

/** 字典数据查询参数 */
export interface DictDataQueryParams extends BasePageDto {
    /** 供前端显示的字典名称，服务端按 dictType 识别所属类型 */
    dictName?: string
    /** 字典标签 */
    dictLabel?: string
    /** 字典类型 */
    dictType?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /** 精确匹配字典项编号 */
    filterDictCode?: string
    /** 字典键值关键字 */
    filterDictValue?: string
    /** 字典项显示顺序 */
    filterDictSort?: string
    /** 备注关键字 */
    filterRemark?: string
    /** 创建时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginCreateTime?: string
    /** 创建时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endCreateTime?: string
    /** 自定义样式类名关键字 */
    filterCssClass?: string
    /**
     * 字典标签样式，default 默认，primary 主要，success 成功，info 信息，warning 警告，danger 危险
     *
     * @see [schema.options.listClass](../../table-filters.ts)
     * @see [DictListClass.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
     */
    filterListClass?: string
    /**
     * 是否默认项，Y 是，N 否
     *
     * @see [yesNo](../../ui-fields.ts)
     * @see [YesNo.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/YesNo.java)
     */
    filterIsDefault?: string
    /** 创建人账号关键字 */
    filterCreateBy?: string
    /** 更新人账号关键字 */
    filterUpdateBy?: string
    /** 更新时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginUpdateTime?: string
    /** 更新时间上限，格式为 yyyy-MM-dd HH:mm:ss */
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
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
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
    /**
     * 字典标签样式，default 默认，primary 主要，success 成功，info 信息，warning 警告，danger 危险
     *
     * @see [schema.options.listClass](../../table-filters.ts)
     * @see [DictListClass.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/DictListClass.java)
     */
    listClass?: 'default' | 'primary' | 'success' | 'info' | 'warning' | 'danger'
    /** 字典排序 */
    dictSort?: number
    /**
     * 是否为默认字典项，Y 是，N 否
     *
     * @see [yesNo](../../ui-fields.ts)
     * @see [YesNo.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/YesNo.java)
     */
    isDefault?: 'Y' | 'N'
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: '0' | '1'
}

/** 字典下拉接口的标签和值均为字符串。 */
export type DictItem = SysDictData & Required<Pick<SysDictData, 'dictLabel' | 'dictValue' | 'listClass' | 'cssClass'>>
