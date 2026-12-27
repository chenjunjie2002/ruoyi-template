/** 会话级与站点级浏览器存储共用的缓存操作。 */
interface CacheInterface {
    /**
     * 将字符串写入对应的浏览器存储区域。
     *
     * @param key - 缓存键
     * @param value - 待保存文本
     */
    set(key: string, value: string): void

    /**
     * 读取原始缓存文本。
     *
     * @param key - 缓存键
     * @returns 已保存的字符串，缺失时为 null
     */
    get(key: string): string | null

    /**
     * 将非空值序列化为 JSON 并写入缓存。
     *
     * @param key - 缓存键
     * @param jsonValue - 可序列化的值
     */
    setJSON(key: string, jsonValue: unknown): void

    /**
     * 读取并解析 JSON 缓存。
     *
     * @param key - 缓存键
     * @returns 解析后的数据，未命中时为 null
     */
    getJSON<T = unknown>(key: string): T | null

    /**
     * 删除对应存储区域的一项缓存。
     *
     * @param key - 需要移除的缓存键
     */
    remove(key: string): void
}

/** 当前浏览器标签页的 sessionStorage 读写入口。 */
const sessionCache: CacheInterface = {
    /** {@inheritDoc CacheInterface.set} */
    set(key: string, value: string): void {
        if (!sessionStorage) {
            return
        }
        if (key != null && value != null) {
            sessionStorage.setItem(key, value)
        }
    },
    /** {@inheritDoc CacheInterface.get} */
    get(key: string): string | null {
        if (!sessionStorage) {
            return null
        }
        if (key == null) {
            return null
        }
        return sessionStorage.getItem(key)
    },
    /** {@inheritDoc CacheInterface.setJSON} */
    setJSON(key: string, jsonValue: unknown): void {
        if (jsonValue != null) {
            this.set(key, JSON.stringify(jsonValue))
        }
    },
    /** {@inheritDoc CacheInterface.getJSON} */
    getJSON<T = unknown>(key: string): T | null {
        const value: string | null = this.get(key)
        if (value != null) {
            return JSON.parse(value)
        }
        return null
    },
    /** {@inheritDoc CacheInterface.remove} */
    remove(key: string): void {
        sessionStorage.removeItem(key)
    }
}

/** 当前站点的 localStorage 读写入口。 */
const localCache: CacheInterface = {
    /** {@inheritDoc CacheInterface.set} */
    set(key: string, value: string): void {
        if (!localStorage) {
            return
        }
        if (key != null && value != null) {
            localStorage.setItem(key, value)
        }
    },
    /** {@inheritDoc CacheInterface.get} */
    get(key: string): string | null {
        if (!localStorage) {
            return null
        }
        if (key == null) {
            return null
        }
        return localStorage.getItem(key)
    },
    /** {@inheritDoc CacheInterface.setJSON} */
    setJSON(key: string, jsonValue: unknown): void {
        if (jsonValue != null) {
            this.set(key, JSON.stringify(jsonValue))
        }
    },
    /** {@inheritDoc CacheInterface.getJSON} */
    getJSON<T = unknown>(key: string): T | null {
        const value: string | null = this.get(key)
        if (value != null) {
            return JSON.parse(value)
        }
        return null
    },
    /** {@inheritDoc CacheInterface.remove} */
    remove(key: string): void {
        localStorage.removeItem(key)
    }
}

export default {
    /**
     * 会话级缓存
     */
    session: sessionCache,
    /**
     * 本地缓存
     */
    local: localCache
}
