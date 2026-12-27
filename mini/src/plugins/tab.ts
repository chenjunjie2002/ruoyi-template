export default {
    // 关闭所有页面，打开到应用内的某个页面
    /**
     * 关闭页面栈并从指定页面重新进入。
     *
     * @param url - 目标页面地址
     * @returns 页面重启的导航结果
     */
    reLaunch(url: string): Promise<unknown> {
        return uni.reLaunch({
            url: url
        })
    },
    // 跳转到tabBar页面，并关闭其他所有非tabBar页面
    /**
     * 切换到底部导航栏中的指定页面。
     *
     * @param url - 已注册的 tabBar 页面路径
     * @returns 标签页切换结果
     */
    switchTab(url: string): Promise<unknown> {
        return uni.switchTab({
            url: url
        })
    },
    // 关闭当前页面，跳转到应用内的某个页面
    /**
     * 关闭当前页面并打开目标页面。
     *
     * @param url - 目标页面地址
     * @returns 替换页面的导航结果
     */
    redirectTo(url: string): Promise<unknown> {
        return uni.redirectTo({
            url: url
        })
    },
    // 保留当前页面，跳转到应用内的某个页面
    /**
     * 保留当前页面并在上层打开新页面。
     *
     * @param url - 目标页面地址
     * @returns 页面打开成功后的回执
     */
    navigateTo(url: string): Promise<UniApp.NavigateToSuccessOptions> {
        return uni.navigateTo({
            url: url
        })
    },
    // H5 刷新或直接打开编辑链接后，页面栈里没有可返回的上一页。
    /**
     * 返回上一个页面，页面栈不足时可切换到指定导航页。
     *
     * @param fallbackTab - 没有上一页时备用的 tabBar 路径
     * @returns 返回或切换页面的结果
     */
    navigateBack(fallbackTab?: string): Promise<unknown> {
        if (fallbackTab && getCurrentPages().length <= 1) return uni.switchTab({url: fallbackTab})
        return uni.navigateBack()
    }
}
