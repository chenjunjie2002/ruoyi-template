/** Node 24 下执行 node --experimental-strip-types tests/shared.ts。只使用内存数据。 */
import assert from 'node:assert/strict'
import type {ApiResponse, HttpClient} from '../../shared/api/client.ts'
import {createUserApi, type UserApi} from '../../shared/api/system/user.ts'
import {asTextOption, createDictStore, labelOption, textOption, type DictStore} from '../../shared/stores/dict.ts'
import {createUserActions, createUserState, type UserActions, type UserState} from '../../shared/stores/user.ts'
import type {DictItem, LoginInfoResult, R, UserInfoResult} from '../../shared/types/index.ts'
import {isNotified, networkErrorMessage} from '../../shared/error-code.ts'
import {isMenuQuery, maxSortOrder, sortOrderConstraint, validSortOrder} from '../../shared/ui-fields.ts'
import {
    emailRule, fieldError, mobileRule, passwordPolicy, profileRules, registerAccountRules,
    registerPasswordRules, samePassword
} from '../../shared/utils/form.ts'
import {generatedPassword, invalidMenuQueries, overflowOrders, testEmail, testId, testPhone} from '../../shared/tests/fixtures.ts'
import {assertBusinessCode, assertJsonRequest, assertLoginLocked, assertPagination, type JsonResult, type JsonRow} from '../../shared/tests/assertions.ts'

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

/**
 * 检查共享规则对注册、资料编辑和管理端可选字段的不同约束。
 *
 * @throws 长度边界、空值、格式、密码策略或错误提示与业务约定不符时抛出断言错误
 */
function checkForms(): void {
    const id: string = testId()
    const password: string = generatedPassword()
    assert.equal(fieldError('', registerAccountRules), '请输入您的账号')
    assert.equal(fieldError('a', registerAccountRules), '用户账号长度必须介于 2 和 20 之间')
    const accounts: string[] = ['ab', id, 'a'.repeat(20)]
    for (const account of accounts) assert.equal(fieldError(account, registerAccountRules), '')
    assert(fieldError('a'.repeat(21), registerAccountRules))
    assert.equal(fieldError('', registerPasswordRules), '请输入您的密码')
    const passwords: string[] = ['1'.repeat(6), password, 'a'.repeat(20)]
    for (const value of passwords) assert.equal(fieldError(value, registerPasswordRules), '')
    assert.equal(fieldError('12345', registerPasswordRules), '用户密码长度必须介于 6 和 20 之间')
    assert(fieldError('a'.repeat(21), registerPasswordRules))
    assert.match(fieldError('proper<', registerPasswordRules), /非法字符/)
    assert(samePassword(password, password))
    assert(!samePassword(password, password + ' '))
    const policies: [string, string, string][] = [
        ['0', password, 'hello>'], ['1', '123456', 'ABC123'], ['2', 'abcdef', '123abc'],
        ['3', 'Abc123', 'abcdef'], ['4', password, 'ABC123'], ['unknown', password, 'hello>']
    ]
    for (const [code, accepted, rejected] of policies) {
        assert(passwordPolicy(code).pattern.test(accepted))
        assert(!passwordPolicy(code).pattern.test(rejected))
    }
    assert.equal(fieldError('   ', profileRules.nickName), '用户昵称不能为空')
    assert.equal(fieldError('', profileRules.phonenumber), '手机号码不能为空')
    assert.equal(fieldError('', profileRules.email), '邮箱地址不能为空')
    assert.equal(fieldError('', [mobileRule]), '')
    assert.equal(fieldError('', [emailRule]), '')
    assert.equal(fieldError('123', [mobileRule]), '请输入正确的手机号码')
    assert.equal(fieldError('a@b..com', [emailRule]), '请输入正确的邮箱地址')
    assert.equal(fieldError(testPhone(), profileRules.phonenumber), '')
    assert.equal(fieldError(testEmail(id), profileRules.email), '')
    assert.equal(maxSortOrder, 2147483647)
    assert.equal(sortOrderConstraint('排序').message, '排序必须为 0 到 2147483647 的整数')
    const orders: (number | string)[] = [0, '0', '0003', maxSortOrder, String(maxSortOrder)]
    for (const value of orders) assert(validSortOrder(value))
    const invalid: (number | string | undefined)[] = [undefined, '', ' ', '1.5', '1e2', '+1', -1, 1.5, NaN, Infinity, ...overflowOrders]
    for (const value of invalid) assert(!validSortOrder(value))
    for (const value of invalidMenuQueries) assert(!isMenuQuery(value))
    assert(isMenuQuery('{"tab":"1"}'))
    assert(isMenuQuery(''))
    assert.equal(networkErrorMessage('Network Error', 'other'), '后端接口连接异常')
    assert.equal(networkErrorMessage('request:fail timeout'), '系统接口请求超时')
    assert.equal(networkErrorMessage('request:fail'), '后端接口连接异常')
    assert.equal(networkErrorMessage('other', '原错误'), '原错误')
    assert(isNotified(Object.assign(new Error(), {notified: true})))
    assert(!isNotified({notified: false}))
    assert(!isNotified(null))
}

/**
 * 校验字典编码、空标签样式以及两端展示字段互不泄漏。
 *
 * @throws 转换丢失字段、改写输入或出现多余展示字段时抛出断言错误
 */
function checkOptions(): void {
    assert.deepEqual(asTextOption({label: '默认', value: 'default'}), {text: '默认', value: 'default'})
    const values: string[] = ['0', '', '001', '9007199254740993123']
    for (const value of values) {
        const item: DictItem = Object.freeze({dictLabel: '启用', dictValue: value, listClass: 'success', cssClass: 'custom'})
        assert.deepEqual(labelOption(item), {label: '启用', value, elTagType: 'success', elTagClass: 'custom'})
        assert.deepEqual(textOption(item), {text: '启用', value, elTagType: 'success', elTagClass: 'custom'})
    }
    assert.deepEqual(textOption({dictLabel: '', dictValue: '1', listClass: 'default', cssClass: ''}),
        {text: '', value: '1', elTagType: 'default', elTagClass: ''})
}

/**
 * 以独立样本验证两个浏览器套件使用的断言，覆盖应拒绝的错误协议。
 *
 * @throws 合法请求被拒绝或非法请求被放行时抛出断言错误
 */
function checkContracts(): void {
    const path: string = '/test/page'
    const body: JsonRow = {pageNum: 1, pageSize: 2}
    const empty: JsonResult = {code: 200, message: '', pageNum: 1, pageSize: 2, pages: 0, total: 0, data: []}
    assertJsonRequest(path, 'POST', 'application/json; charset=UTF-8', body)
    assert.throws((): void => assertJsonRequest(path, 'GET', 'application/json', body))
    assert.throws((): void => assertJsonRequest(path, 'POST', 'text/plain', body))
    const invalidBodies: unknown[] = [null, [], 'abc', {params: {}}]
    for (const value of invalidBodies) assert.throws((): void => assertJsonRequest(path, 'POST', 'application/json', value))
    assertBusinessCode(path, 200)
    assertBusinessCode(path, 403, false)
    assert.throws((): void => assertBusinessCode(path, 200, false))
    assert.throws((): void => assertBusinessCode(path, '200'))
    assert.throws((): void => assertBusinessCode(path, undefined, false))
    assertLoginLocked(true)
    assert.throws((): void => assertLoginLocked(false))
    assertPagination(path, body, empty)
    assertPagination(path, body, {...empty, data: [1, 2], total: 3, pages: 2})
    const invalid: JsonResult[] = [
        {...empty, pageNum: 2}, {...empty, pageSize: 3}, {...empty, message: undefined},
        {...empty, pages: 1}, {...empty, total: -1}, {...empty, data: [1]},
        {...empty, data: [1, 2, 3], pages: 2, total: 3}, Object.assign({rows: []}, empty)
    ]
    for (const result of invalid) assert.throws((): void => assertPagination(path, body, result))
}

checkForms()
checkOptions()
checkContracts()
await checkPayloads()
await checkDictionary()
await checkSession()
console.log('共享表单、错误提示、字典转换与并发、请求和分页断言、接口字段、会话切换通过')
