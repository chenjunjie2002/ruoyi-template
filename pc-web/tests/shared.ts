/** Node 24 下执行 node --experimental-strip-types tests/shared.ts。只使用内存数据。 */
import assert from 'node:assert/strict'
import type {ApiResponse, HttpClient} from '../../shared/api/client.ts'
import {createUserApi, type UserApi} from '../../shared/api/system/user.ts'
import {createDictStore, type DictStore} from '../../shared/stores/dict.ts'
import {createUserActions, createUserState, type UserActions, type UserState} from '../../shared/stores/user.ts'
import type {DictItem, LoginInfoResult, R, UserInfoResult} from '../../shared/types/index.ts'

function success<T>(data: T): R<T> {
    return {code: 200, msg: '', data}
}

// 在网络边界记录序列化后的字段，无需构造业务响应。
async function checkPayloads(): Promise<void> {
    const captured: Error = new Error('已记录请求')
    const calls: {url: string, body: object}[] = []
    const http: HttpClient = {
        async query<T extends ApiResponse>(): Promise<T> {
            throw new Error('写操作不应走查询')
        },
        async post<T extends ApiResponse>(url: string, data: object = {}): Promise<T> {
            const body: object = JSON.parse(JSON.stringify(data))
            calls.push({url, body})
            throw captured
        }
    }
    const user: UserApi = createUserApi(http)
    const userId: string = '9007199254740993123'
    await assert.rejects(user.updateUser({userId, version: 0, password: 'excluded', admin: true, roleIds: []}), captured)
    await assert.rejects(user.delUser(userId), captured)
    assert.deepEqual(calls, [
        {url: '/system/user/edit', body: {userId, version: 0, roleIds: []}},
        {url: '/system/user/remove', body: {userIds: [userId]}}
    ])
}

async function checkDictionary(): Promise<void> {
    const first: PromiseWithResolvers<R<DictItem[]>> = Promise.withResolvers<R<DictItem[]>>()
    const next: PromiseWithResolvers<R<DictItem[]>> = Promise.withResolvers<R<DictItem[]>>()
    let calls: number = 0
    const store: DictStore<string> = createDictStore<string>(
        new Map<string, string[]>(),
        (): Promise<R<DictItem[]>> => (++calls === 1 ? first : next).promise,
        (item: DictItem): string => item.dictLabel,
        {throwOnError: true}
    )
    const item: DictItem = {dictLabel: '新值', dictValue: '0', listClass: 'default', cssClass: ''}
    const pending: Promise<void> = store.load('status')
    assert.equal(store.load('status'), pending)
    const refresh: Promise<void> = store.load('status', true)
    next.resolve(success<DictItem[]>([item]))
    await refresh
    first.resolve(success<DictItem[]>([{...item, dictLabel: '旧值'}]))
    await pending
    assert.deepEqual(store.getDict('status'), ['新值'])
    assert.equal(calls, 2)

    const stale: Promise<void> = store.load('status', true)
    store.cleanDict()
    await stale
    assert.equal(store.getDict('status'), undefined)
}

async function checkSession(): Promise<void> {
    let stored: string = 'first'
    const state: UserState<string> = createUserState<string>(stored)
    const info: PromiseWithResolvers<R<UserInfoResult>> = Promise.withResolvers<R<UserInfoResult>>()
    const logout: PromiseWithResolvers<void> = Promise.withResolvers<void>()
    const actions: UserActions = createUserActions(state, {
        getToken: (): string => stored,
        setToken: (token: string): void => { stored = token },
        removeToken: (): void => { stored = '' },
        login: async (): Promise<R<LoginInfoResult>> => success<LoginInfoResult>({token: 'second'}),
        getInfo: (): Promise<R<UserInfoResult>> => info.promise,
        logout: (): Promise<void> => logout.promise,
        defaultAvatar: '', loadInfoOnLogin: false,
        clearCache(): void {},
        onInfo(): void { assert.fail('过期的个人资料不应写回') }
    })
    const stale: Promise<UserInfoResult> = actions.getInfo()
    await actions.login({username: 'second', password: '', uuid: '', code: ''})
    info.resolve(success<UserInfoResult>({
        user: {userId: '1', userName: 'first'}, roles: [], permissions: ['old'], pwdChrtype: '0'
    }))
    await assert.rejects(stale, /登录状态已改变/)
    assert.deepEqual(state.permissions, [])

    const leaving: Promise<void> = actions.logOut()
    stored = 'third'
    logout.resolve()
    await leaving
    assert.equal(stored, 'third')
    assert.equal(state.token, '')
}

await checkPayloads()
await checkDictionary()
await checkSession()
console.log('共享接口字段、字典并发刷新、会话切换通过')
