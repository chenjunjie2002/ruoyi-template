import type {BaseEntity, BasePageDto} from "../common";

/** 参数配置分页查询参数 */
export interface ConfigQueryParams extends BasePageDto {
    /** 参数名称 */
    configName?: string;
    /** 参数键名 */
    configKey?: string;
    /** 系统内置 */
    configType?: string;
    /** 创建时间 */
    beginTime?: string;
    endTime?: string;
    filterConfigId?: string;
    filterConfigValue?: string;
    filterRemark?: string;
    beginCreateTime?: string;
    endCreateTime?: string;
    filterCreateBy?: string;
    filterUpdateBy?: string;
    beginUpdateTime?: string;
    endUpdateTime?: string;
}

/** 参数配置信息 */
export interface SysConfig extends BaseEntity {
    /** 参数编号 */
    configId?: string;
    /** 参数名称 */
    configName?: string;
    /** 参数键名 */
    configKey?: string;
    /** 参数键值 */
    configValue?: string;
    /** 系统内置（Y是 N否） */
    configType?: 'Y' | 'N';
}
