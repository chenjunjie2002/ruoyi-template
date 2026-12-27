import type {BaseEntity, BasePageDto} from '../common'

/** 岗位分页查询参数 */
export interface PostQueryParams extends BasePageDto {
    /** 岗位编码 */
    postCode?: string
    /** 岗位名称 */
    postName?: string
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: string
    /** 精确匹配岗位编号 */
    filterPostId?: string
    /** 岗位显示顺序 */
    filterPostSort?: string | number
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
    /** 备注关键字 */
    filterRemark?: string
}

/** 岗位信息 */
export type SysPost = BaseEntity & {
    /** 岗位编号 */
    postId?: string
    /** 岗位编码 */
    postCode?: string
    /** 岗位名称 */
    postName?: string
    /** 岗位排序 */
    postSort?: number
    /**
     * 启停状态，0 正常，1 停用
     *
     * @see [normalStatus](../../ui-fields.ts)
     * @see [EnableStatus.value](../../../server/ruoyi-common/src/main/java/com/ruoyi/common/enums/EnableStatus.java)
     */
    status?: '0' | '1'
}
