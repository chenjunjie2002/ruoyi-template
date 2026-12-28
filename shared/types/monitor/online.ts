import type {BasePageDto} from '../common'

/** 在线用户分页查询参数 */
export interface OnlineQueryParams extends BasePageDto {
    /** 登录来源 IP 关键字 */
    ipaddr?: string;
    /** 用户名称 */
    userName?: string;
    /** 登录会话编号 */
    tokenId?: string;
    /** 部门名称 */
    deptName?: string;
    /** 登录地点 */
    loginLocation?: string;
    /** 登录设备的操作系统 */
    os?: string;
    /** 登录使用的浏览器 */
    browser?: string;
    /** 登录时间下限，格式为 yyyy-MM-dd HH:mm:ss */
    beginLoginTime?: string;
    /** 登录时间上限，格式为 yyyy-MM-dd HH:mm:ss */
    endLoginTime?: string;
}

/** 在线用户信息 */
export interface SysUserOnline {
    /** 会话编号 */
    tokenId?: string;
    /** 部门名称 */
    deptName?: string;
    /** 用户名称 */
    userName?: string;
    /** 登录IP */
    ipaddr?: string;
    /** 登录地址 */
    loginLocation?: string;
    /** 浏览器类型 */
    browser?: string;
    /** 操作系统 */
    os?: string;
    /** 登录时间，Unix 时间戳，单位为毫秒 */
    loginTime?: number;
}
