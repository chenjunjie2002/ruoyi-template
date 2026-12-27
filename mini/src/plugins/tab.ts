export default {
    // 关闭所有页面，打开到应用内的某个页面
    reLaunch(url: string): Promise<unknown> {
        return uni.reLaunch({
            url: url
        })
    },
    // 跳转到tabBar页面，并关闭其他所有非tabBar页面
    switchTab(url: string): Promise<unknown> {
        return uni.switchTab({
            url: url
        })
    },
    // 关闭当前页面，跳转到应用内的某个页面
    redirectTo(url: string): Promise<unknown> {
        return uni.redirectTo({
            url: url
        })
    },
    // 保留当前页面，跳转到应用内的某个页面
    navigateTo(url: string): Promise<UniApp.NavigateToSuccessOptions> {
        return uni.navigateTo({
            url: url
        })
    },
    // H5 刷新或直接打开编辑链接后，页面栈里没有可返回的上一页。
    navigateBack(fallbackTab?: string): Promise<unknown> {
        if (fallbackTab && getCurrentPages().length <= 1) return uni.switchTab({url: fallbackTab})
        return uni.navigateBack()
    }
}
