// 应用全局配置
export interface AppConfig {
    baseUrl: string
    appInfo: {
        name: string
        version: string
        logo: string
        site_url: string
        agreements: {title: string; url: string}[]
    }
}

const config: AppConfig = {
    baseUrl: import.meta.env.VITE_APP_BASE_API,
    // 应用信息
    appInfo: {
        // 应用名称
        name: "ruoyi-app",
        // 应用版本
        version: "1.2.0",
        // 应用logo
        logo: "/static/logo.png",
        // 官方网站
        site_url: "http://ruoyi.vip",
        // 政策协议
        agreements: [{
            title: "隐私政策",
            url: "https://ruoyi.vip/protocol.html"
        },
            {
                title: "用户服务协议",
                url: "https://ruoyi.vip/protocol.html"
            }
        ]
    }
}

export default config
