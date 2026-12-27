/** 模块类型声明 */
declare module '*.vue' {
    import type {DefineComponent} from 'vue'
    const component: DefineComponent
    export default component
}

/** Vite 环境变量类型 */
interface ImportMetaEnv {
    readonly VITE_APP_TITLE: string
    readonly VITE_APP_BASE_API: string
    readonly VITE_APP_ENV: string
    readonly VITE_RESOURCE_VERSION: string
}

interface ImportMeta {
    readonly env: ImportMetaEnv
}

// nprogress
declare module 'nprogress' {
    export interface NProgressOptions {
        minimum?: number
        template?: string
        easing?: string
        speed?: number
        trickle?: boolean
        trickleSpeed?: number
        showSpinner?: boolean
        parent?: string
        barSelector?: string
    }

    export interface NProgress {
        start(): NProgress

        set(n: number): NProgress

        inc(amount?: number): NProgress

        done(force?: boolean): NProgress

        remove(): void

        configure(options: NProgressOptions): NProgress

        status: number | null
    }

    const nprogress: NProgress
    export default nprogress
}

// js-cookie
declare module 'js-cookie' {
    const Cookies: {
        get(key: string): string | undefined
        set(key: string, value: string | boolean, options?: {expires?: number}): string | undefined
        remove(key: string): void
    }
    export default Cookies
}

// file-saver
declare module 'file-saver' {
    export function saveAs(data: Blob | string, filename?: string, options?: {autoBom?: boolean}): void
    export function saveAs(data: Blob | string, filename?: string, disableAutoBOM?: boolean): void

    export default saveAs
}

// jsencrypt
declare module 'jsencrypt/bin/jsencrypt.min' {
    import JSEncrypt from 'jsencrypt'
    export default JSEncrypt
}

declare module 'js-beautify' {
    export function html(source: string, options?: Record<string, unknown>): string
}

// sortablejs
declare module 'sortablejs' {
    export interface SortableEvent {
        oldIndex: number;
        newIndex: number;
    }

    export interface SortableOptions {
        ghostClass?: string;
        onMove?: () => boolean;
        onEnd?: (evt: SortableEvent) => void;
    }

    export default class Sortable {
        static create(el: HTMLElement, options: SortableOptions): Sortable;
    }
}

// vuedraggable
declare module 'vuedraggable/dist/vuedraggable.common' {
    import {DefineComponent} from 'vue'
    const draggable: DefineComponent
    export default draggable
}

// vue-cropper
declare module 'vue-cropper' {
    import {DefineComponent} from 'vue'
    const VueCropper: DefineComponent
    export {VueCropper}
}

// splitpanes
declare module 'splitpanes' {
    import {DefineComponent} from 'vue'

    export const Splitpanes: DefineComponent
    export const Pane: DefineComponent
}
