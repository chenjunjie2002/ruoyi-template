/** 路由信息 */
export interface RouterVo {
    /** 路由名称 */
    name?: string
    /** 路由地址 */
    path: string
    /** 是否隐藏侧栏中的该路由 */
    hidden?: boolean
    /** 重定向地址，noRedirect 表示面包屑中不可点击 */
    redirect?: string
    /** 页面组件或异步加载入口 */
    component?: string
    /** 路由默认参数的 JSON 对象字符串 */
    query?: string
    /** 只有一个子节点时是否仍展示父级菜单 */
    alwaysShow?: boolean
    /** 页面标题、图标与缓存等路由配置 */
    meta?: MetaVo
    /** 子路由 */
    children?: RouterVo[]
}

/** 路由其他元素信息 */
export interface MetaVo {
    /** 侧栏和面包屑中显示的标题 */
    title?: string
    /** 菜单图标标识 */
    icon?: string
    /** 为 true 时不缓存页面实例 */
    noCache?: boolean
    /** 内链地址（http(s)://开头） */
    link?: string
}
