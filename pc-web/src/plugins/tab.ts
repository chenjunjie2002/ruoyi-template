import type {NavigationFailure, RouteLocationNormalizedLoadedGeneric} from 'vue-router'
import useTagsViewStore, {type View} from '@/store/modules/tagsView'
import router from '@/router'

export default {
    // 刷新当前tab页签
    /**
     * 清除页面缓存并通过重定向重新加载。
     *
     * @param obj - 需要刷新的标签，默认使用当前路由
     * @returns 刷新流程已发起，重定向页会跳过
     */
    refreshPage(obj?: View): Promise<void> {
        const {path, query, matched}: typeof router.currentRoute.value = router.currentRoute.value
        // 防止在重定向过程中重复刷新
        if (path.startsWith('/redirect/')) {
            return Promise.resolve()
        }
        if (obj === undefined) {
            matched.forEach((m: import('vue-router').RouteRecordNormalized): void => {
                if (m.components && m.components.default && m.components.default.name) {
                    if (!['Layout', 'ParentView'].includes(m.components.default.name)) {
                        obj = {name: m.components.default.name, path, query, meta: {}}
                    }
                }
            })
        }
        const target: View = obj ?? router.currentRoute.value
        return useTagsViewStore().delCachedView(target).then((): void => {
            const {path, query}: typeof target = target
            router.replace({
                path: '/redirect' + path,
                query: query
            })
        })
    },
    // 关闭当前tab页签，打开新页签
    /**
     * 先尝试导航，再移除原页面标签，导航被阻止时保留标签。
     *
     * @param obj - 可选的目标路由
     * @returns 导航与关闭流程处理完成的任务
     */
    async closeOpenPage(obj?: import('vue-router').RouteLocationRaw): Promise<void> {
        const current: RouteLocationNormalizedLoadedGeneric = router.currentRoute.value
        if (obj !== undefined && await router.push(obj)) return
        await useTagsViewStore().delView(current)
    },
    // 等待路由守卫确认离开后再移除页签与缓存，取消离开时保留当前表单。
    /**
     * 关闭指定页面，关闭当前页时先尝试切换到可用页面。
     *
     * @param obj - 待关闭的页面，默认当前页面
     * @returns 处理后的标签和缓存快照
     */
    async closePage(obj?: View): Promise<{visitedViews: View[], cachedViews: string[]}> {
        const store: ReturnType<typeof useTagsViewStore> = useTagsViewStore()
        const current: RouteLocationNormalizedLoadedGeneric = router.currentRoute.value
        if (obj && obj.path !== current.path) return store.delView(obj)
        const latest: View | undefined = store.visitedViews.filter((item: View): boolean => item.path !== current.path).slice(-1)[0]
        if (await router.push(latest?.fullPath || '/')) {
            return {visitedViews: store.visitedViews, cachedViews: store.cachedViews}
        }
        return store.delView(current)
    },
    // 关闭所有tab页签
    /**
     * 关闭可移除的页面标签。
     *
     * @returns 保留的标签和缓存快照
     */
    closeAllPage(): Promise<{visitedViews: View[], cachedViews: string[]}> {
        return useTagsViewStore().delAllViews()
    },
    // 关闭左侧tab页签
    /**
     * 关闭目标标签左侧的可移除页面。
     *
     * @param obj - 作为边界的页面，默认当前页
     * @returns 保留的标签列表
     */
    closeLeftPage(obj?: View): Promise<View[]> {
        return useTagsViewStore().delLeftTags(obj || router.currentRoute.value)
    },
    // 关闭右侧tab页签
    /**
     * 关闭目标标签右侧的可移除页面。
     *
     * @param obj - 作为边界的页面，默认当前页
     * @returns 保留的标签列表
     */
    closeRightPage(obj?: View): Promise<View[]> {
        return useTagsViewStore().delRightTags(obj || router.currentRoute.value)
    },
    // 关闭其他tab页签
    /**
     * 保留指定页面和固定标签，关闭其他页面。
     *
     * @param obj - 需要保留的页面，默认当前页面
     * @returns 保留的标签和缓存快照
     */
    closeOtherPage(obj?: View): Promise<{visitedViews: View[], cachedViews: string[]}> {
        return useTagsViewStore().delOthersViews(obj || router.currentRoute.value)
    },
    // 打开tab页签
    /**
     * 添加标签并导航至指定地址。
     *
     * @param title - 页面标题
     * @param url - 目标路由路径
     * @param params - 可选查询参数
     * @returns 路由跳转结果，导航受阻时可返回失败信息
     */
    openPage(title: string, url: string, params?: import('vue-router').LocationQueryRaw): Promise<void | NavigationFailure | undefined> {
        const obj: View = {path: url, meta: {title}}
        useTagsViewStore().addView(obj)
        return router.push({path: url, query: params})
    },
    // 修改tab页签
    /**
     * 更新标签栏中的页面信息。
     *
     * @param obj - 包含目标路径及新信息的页面
     */
    updatePage(obj: View): void {
        return useTagsViewStore().updateVisitedView(obj)
    }
}
