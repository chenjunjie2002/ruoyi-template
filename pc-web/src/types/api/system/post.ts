import type {BaseEntity, BasePageDto} from "../common";

/** 岗位分页查询参数 */
export interface PostQueryParams extends BasePageDto {
    /** 岗位编码 */
    postCode?: string;
    /** 岗位名称 */
    postName?: string;
    /** 状态 */
    status?: string;
    filterPostId?: string;
    filterPostSort?: string | number;
    beginCreateTime?: string;
    endCreateTime?: string;
    filterCreateBy?: string;
    filterUpdateBy?: string;
    beginUpdateTime?: string;
    endUpdateTime?: string;
    filterRemark?: string;
}

/** 岗位信息 */
export interface SysPost extends BaseEntity {
    /** 岗位编号 */
    postId?: string;
    /** 岗位编码 */
    postCode?: string;
    /** 岗位名称 */
    postName?: string;
    /** 岗位排序 */
    postSort?: number;
    /** 状态（0正常 1停用） */
    status?: '0' | '1';
}
