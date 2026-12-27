import type {BaseEntity, BasePageDto} from '../common'

/** 参数配置分页查询参数 */
export interface ConfigQueryParams extends BasePageDto {
    /** 参数名称 */
    configName?: string
    /** 参数键名 */
    configKey?: string
    /**
     * 是否为系统内置参数，Y 是，N 否
     *
     * @see [yesNo](../../ui-fields.ts)
     * @see [YesNo.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/YesNo.java)
     */
    configType?: string
    /** 创建时间 */
    beginTime?: string
    /** 创建时间上限 */
    endTime?: string
    /** 精确匹配参数编号 */
    filterConfigId?: string
    /** 参数值关键字 */
    filterConfigValue?: string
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

/** 参数配置信息 */
export type SysConfig = BaseEntity & {
    /** 参数编号 */
    configId?: string
    /** 参数名称 */
    configName?: string
    /** 参数键名 */
    configKey?: string
    /** 参数键值 */
    configValue?: string
    /**
     * 是否为系统内置参数，Y 是，N 否
     *
     * @see [yesNo](../../ui-fields.ts)
     * @see [YesNo.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/YesNo.java)
     */
    configType?: 'Y' | 'N'
}
