/** 模块类型声明 */
declare module '*.vue' {
    import type {DefineComponent} from 'vue'
    /** 单文件组件默认导出 */
    const component: DefineComponent
    export default component
}

/** Vite 环境变量类型 */
interface ImportMetaEnv {
    /** 应用标题 */
    readonly VITE_APP_TITLE: string
    /** 业务接口基础地址 */
    readonly VITE_APP_BASE_API: string
    /** 当前构建环境的标识 */
    readonly VITE_APP_ENV: string
    /** 客户端资源构建版本，用于检测可用更新 */
    readonly VITE_RESOURCE_VERSION: string
}

/** 本模块可读取的构建信息。 */
interface ImportMeta {
    /** 构建时注入当前模块的环境变量 */
    readonly env: ImportMetaEnv
}

// nprogress
declare module 'nprogress' {
    /** 页面跳转进度条的初始化选项。 */
    export interface NProgressOptions {
        /** 启动时的进度下限 */
        minimum?: number
        /** 渲染进度条使用的 HTML 模板 */
        template?: string
        /** 进度动画的缓动方式 */
        easing?: string
        /** 单次进度动画时长，单位为毫秒 */
        speed?: number
        /** 是否自动递增进度 */
        trickle?: boolean
        /** 自动递增进度的间隔，单位为毫秒 */
        trickleSpeed?: number
        /** 是否显示旋转指示器 */
        showSpinner?: boolean
        /** 挂载进度条的父节点选择器 */
        parent?: string
        /** 模板中进度条节点的选择器 */
        barSelector?: string
    }

    /** 控制页面导航时显示的加载进度。 */
    export interface NProgress {
        /**
         * 启动页面加载进度条。
         *
         * @returns 当前进度控制器
         */
        start(): NProgress

        /**
         * 按比例设置页面加载进度。
         *
         * @param n - 0 至 1 的目标进度
         * @returns 当前进度控制器
         */
        set(n: number): NProgress

        /**
         * 在现有进度上递增。
         *
         * @param amount - 增量，省略时由进度条自动选取
         * @returns 当前进度控制器
         */
        inc(amount?: number): NProgress

        /**
         * 将加载进度设为完成并收起进度条。
         *
         * @param force - 未启动时是否仍显示完成动画
         * @returns 当前进度控制器
         */
        done(force?: boolean): NProgress

        /** 移除进度条的 DOM 节点。 */
        remove(): void

        /**
         * 更新页面加载动画的参数。
         *
         * @param options - 进度条展示及动画选项
         * @returns 当前进度控制器
         */
        configure(options: NProgressOptions): NProgress

        /** 当前进度，未启动或已结束时为 null */
        status: number | null
    }

    /** 页面导航共用的进度条实例 */
    const nprogress: NProgress
    export default nprogress
}

// js-cookie
declare module 'js-cookie' {
    /** 按键读写当前站点 Cookie 的方法集合 */
    const Cookies: {
        /**
         * 读取指定 Cookie 的文本。
         *
         * @param key - Cookie 名称
         * @returns 已保存的值，未找到时为 undefined
         */
        get(key: string): string | undefined
        /**
         * 保存站点 Cookie。
         *
         * @param key - Cookie 名称
         * @param value - 待保存的值
         * @param options - 过期设置，expires 以天为单位
         * @returns 写入的 Cookie 文本，不可写时为 undefined
         */
        set(key: string, value: string | boolean, options?: {expires?: number}): string | undefined
        /**
         * 删除指定的 Cookie。
         *
         * @param key - Cookie 名称
         */
        remove(key: string): void
    }
    export default Cookies
}

// file-saver
declare module 'file-saver' {
    /**
     * 触发浏览器文件下载。
     *
     * @param data - 文件内容或下载地址
     * @param filename - 建议保存的文件名
     * @param options - 是否为支持的文本附加字节顺序标记
     */
    export function saveAs(data: Blob | string, filename?: string, options?: {autoBom?: boolean}): void
    /**
     * 触发浏览器文件下载。
     *
     * @param data - 文件内容或下载地址
     * @param filename - 建议保存的文件名
     * @param disableAutoBOM - 是否禁用自动添加字节顺序标记
     */
    export function saveAs(data: Blob | string, filename?: string, disableAutoBOM?: boolean): void

    export default saveAs
}

// jsencrypt
declare module 'jsencrypt/bin/jsencrypt.min' {
    import JSEncrypt from 'jsencrypt'
    export default JSEncrypt
}

declare module 'js-beautify' {
    /**
     * 将表单设计器生成的 HTML 格式化为可读的源码。
     *
     * @param source - 待格式化的 HTML
     * @param options - 排版和缩进选项
     * @returns 格式化的 HTML 文本
     */
    export function html(source: string, options?: Record<string, unknown>): string
}

// sortablejs
declare module 'sortablejs' {
    /** 拖拽元素移动前后的列表下标。 */
    export interface SortableEvent {
        /** 拖动前的下标 */
        oldIndex: number;
        /** 放置后的下标 */
        newIndex: number;
    }

    /** 初始化拖拽排序时的样式与事件选项。 */
    export interface SortableOptions {
        /** 拖动时占位元素使用的样式类 */
        ghostClass?: string;
        /** 判断当前移动是否允许，返回 false 时阻止移动 */
        onMove?: () => boolean;
        /** 拖拽结束时接收变更前后的下标 */
        onEnd?: (evt: SortableEvent) => void;
    }

    /** 列表拖拽排序实例。 */
    export default class Sortable {
        /**
         * 在指定容器上初始化拖拽排序。
         *
         * @param el - 包含可排序元素的容器
         * @param options - 排序样式和事件处理函数
         * @returns 拖拽排序实例
         */
        static create(el: HTMLElement, options: SortableOptions): Sortable;
    }
}

// vuedraggable
declare module 'vuedraggable/dist/vuedraggable.common' {
    import {DefineComponent} from 'vue'
    /** 可拖拽排序的列表组件 */
    const draggable: DefineComponent
    export default draggable
}

// vue-cropper
declare module 'vue-cropper' {
    import {DefineComponent} from 'vue'
    /** 图片裁剪组件 */
    const VueCropper: DefineComponent
    export {VueCropper}
}

// splitpanes
declare module 'splitpanes' {
    import {DefineComponent} from 'vue'

    /** 可调整面板大小的分栏容器 */
    export const Splitpanes: DefineComponent
    /** 分栏容器中的单个面板 */
    export const Pane: DefineComponent
}
