/** 移动端应用信息及请求基础地址。 */
export interface AppConfig {
    /** 当前环境的应用接口地址 */
    baseUrl: string
    /** 关于页面使用的应用信息 */
    appInfo: {
        /** 应用名称 */
        name: string
        /** 应用展示版本号 */
        version: string
        /** 应用图标路径 */
        logo: string
        /** 官方网站地址 */
        site_url: string
        /** 可查看的协议列表 */
        agreements: {
            /** 协议名称 */
            title: string;
            /** 协议访问地址 */
            url: string
        }[]
    }
}

/** 移动端的应用名称、版本号、接口地址和协议等基础配置。 */
const config: AppConfig = {
    baseUrl: import.meta.env.VITE_APP_BASE_API,
    // 应用信息
    appInfo: {
        // 应用名称
        name: import.meta.env.VITE_APP_TITLE || '若依移动端',
        // 应用版本
        version: "1.2.0",
        // 应用logo
        logo: "/static/logo.png",
        // 官方网站
        site_url: import.meta.env.VITE_SITE_URL || 'http://ruoyi.vip',
        // 政策协议
        agreements: [{
            title: "隐私政策",
            url: import.meta.env.VITE_PRIVACY_URL || 'https://ruoyi.vip/protocol.html'
        },
            {
                title: "用户服务协议",
                url: import.meta.env.VITE_AGREEMENT_URL || 'https://ruoyi.vip/protocol.html'
            }
        ]
    }
}

export default config
