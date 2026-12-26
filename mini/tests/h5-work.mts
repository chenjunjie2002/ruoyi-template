import {strict as assert} from 'node:assert'
import type {Page} from 'playwright-core'
import {controls} from './h5-browser.mts'

interface Resource {
    module: string
    title: string
    field: string
    values: Record<string, string>
}

export function workspace(page: Page, id: string, password: string) {
    const {show, click, text, field, fill, back, confirm, loaded, checkWidth, response, chooseImage} = controls(page)
    const resources = {
        role: {module: 'role', title: '角色管理', field: 'roleName', values: {roleName: id, roleKey: id}},
        user: {module: 'user', title: '用户管理', field: 'userName', values: {userName: id, nickName: id, password}},
        dept: {module: 'dept', title: '部门管理', field: 'deptName', values: {deptName: id}},
        menu: {module: 'menu', title: '菜单管理', field: 'menuName', values: {menuName: id, path: id}},
        post: {module: 'post', title: '岗位管理', field: 'postCode', values: {postName: id, postCode: id}},
        dict: {module: 'dict/type', title: '字典管理', field: 'dictName', values: {dictName: id, dictType: id}},
        data: {module: 'dict/data', title: '字典数据', field: 'dictLabel', values: {dictLabel: id, dictValue: id}},
        config: {
            module: 'config',
            title: '参数设置',
            field: 'configName',
            values: {configName: id, configKey: id, configValue: id}
        },
        notice: {module: 'notice', title: '通知公告', field: 'noticeTitle', values: {noticeTitle: id}}
    } satisfies Record<string, Resource>
    type Key = keyof typeof resources
    const path = (key: Key, action: string) => '/system/' + resources[key].module + '/' + action
    const record = () => show('.record:has(.record-title:has-text("' + id + '"))')
    const query = () => page.locator('.query-field input:visible:enabled').first()

    async function open(key: Key) {
        const {title} = resources[key]
        console.log('打开', title)
        await response(path(key, 'list'), () => key === 'data' ? action(title) : click('.work-entry:has-text("' + title + '")'))
        await loaded()
        await checkWidth()
    }

    async function search(key: Key, value = id) {
        await query().fill(value)
        const result = await response(path(key, 'list'), () => click('.action-search'))
        assert.equal(result.request().postDataJSON()[resources[key].field], value)
        await loaded()
    }

    async function reset(key: Key) {
        const result = await response(path(key, 'list'), () => click('.query-actions uni-button:has-text("重置")'))
        assert(!result.request().postDataJSON()[resources[key].field])
        await loaded()
        await page.waitForFunction(input => input instanceof HTMLInputElement && input.value === '', await query().elementHandle(), {timeout: 1500})
    }

    async function action(label: string) {
        await record().waitFor()
        const direct = record().locator('[aria-label="' + label + '"]')
        if (await direct.count()) return direct.click()
        await record().locator('[aria-label="更多"]').click()
        await record().locator('.record-menu uni-button').filter({hasText: label}).click()
    }

    async function detail(key: Key) {
        const result = await response(path(key, 'detail'), () => action('详情'))
        await record().locator('.detail-row').first().waitFor()
        const data = (await result.json()).data
        const row = key === 'user' ? data.user : data
        assert(Number.isInteger(row.version))
        assert.equal(row[resources[key].field], id)
        await checkWidth()
        return {row, data}
    }

    async function submit(key: Key, method: 'add' | 'edit') {
        const [result] = await Promise.all([
            response(path(key, method), () => click('.actions .primary')),
            page.waitForResponse(r => r.url().endsWith(path(key, 'list')))
        ])
        const payload = result.request().postDataJSON()
        if (method === 'edit') assert(Number.isInteger(payload.version))
        else assert(!('version' in payload))
        if (key === 'role') assert(payload.menuIds.length > 0)
        if (key === 'user') assert.equal(payload.roleIds.length, 1)
        await loaded()
    }

    async function add(key: Key) {
        const {values, title} = resources[key]
        console.log('新增', title)
        await click('.action-add')
        await field(Object.keys(values)[0]).waitFor()
        await click('.actions .primary')
        await show('.feedback-toast.warning').waitFor()
        for (const [key, value] of Object.entries(values)) await fill(key, value)
        if (key === 'role') {
            await text('菜单权限').click()
            for (const label of ['全选', '反选', '清空']) await click('.permissions uni-button:has-text("' + label + '")')
            await click('.permission:has-text("岗位管理")')
            await text('基本信息').click()
        } else if (key === 'user') {
            const field = show('#field-roleIds')
            const choice = field.locator('.checklist-box').filter({hasText: id})
            if (await choice.count()) await choice.click()
            else await field.locator('.assignment').filter({hasText: id}).locator('.checklist-box').first().click()
        } else if (key === 'dept') {
            await click('#field-parentId .uni-select__input-box')
            await page.locator('#field-parentId .uni-select__selector-item:visible').first().click()
        } else if (key === 'notice') {
            await page.locator('#field-noticeType .checklist-box:visible').first().click()
            await show('#noticeEditor .ql-editor').fill('公告正文 ' + id)
            await chooseImage('.image-button')
            await show('#noticeEditor .ql-editor img').waitFor()
        }
        await checkWidth()
        await submit(key, 'add')
        await search(key)
        await record().waitFor()
    }

    async function edit(key: Key) {
        console.log('详情与修改', resources[key].title)
        const {row} = await detail(key)
        const edited = id + 'x'
        const update = key === 'user' ? 'nickName' : key === 'dept' ? 'leader' : key === 'menu' ? 'path' :
            key === 'notice' ? 'noticeTitle' : key === 'post' ? 'postName' : key === 'data' ? 'dictValue' :
                key === 'config' ? 'configValue' : 'remark'
        await response(path(key, 'detail'), () => action('修改'))
        await show('.actions .primary').waitFor()
        if (update === 'remark') await show('#field-remark textarea').fill(edited)
        else await fill(update, edited)
        await click('.actions uni-button:has-text("取消")')
        await click('.confirm-cancel')
        if (key === 'post') {
            console.log('双窗口修改冲突')
            const other = await page.context().newPage()
            try {
                const stale = controls(other)
                await other.goto(page.url())
                await stale.fill('postName', id + 'y')
                await submit(key, 'edit')
                await stale.response(path(key, 'edit'), () => stale.click('.actions .primary'), false)
                await stale.show('.feedback-toast.error').waitFor()
                assert.equal(await stale.field('postName').inputValue(), id + 'y')
                await stale.click('.actions uni-button:has-text("取消")')
                await stale.confirm()
            } finally {
                await other.close()
            }
        } else await submit(key, 'edit')
        const current = (await response(path(key, 'detail'), () => action('详情')))
        const data = (await current.json()).data
        const saved = key === 'user' ? data.user : data
        assert.equal(saved.version, row.version + 1)
        assert.equal(saved[update], edited)
        if (key === 'user') assert(saved.deptId == null, '未选部门应保持为空')
        if (key === 'notice') assert(saved.noticeContent.includes('<img') && saved.noticeContent.includes(id))
        await record().locator('.detail-row').first().waitFor()
        await action('详情')
        if (key === 'post') {
            console.log('单条变更历史')
            await response('/monitor/operlog/changes', () => action('变更历史'))
            await show('.change-context').waitFor()
            await show('.summary').click()
            await show('.audit-detail').waitFor()
            await back()
            await record().waitFor()
        }
    }

    async function remove(key: Key) {
        console.log('删除', resources[key].title)
        await action('删除')
        await click('.confirm-cancel')
        await action('删除')
        await response(path(key, 'remove'), confirm)
        await show('.work-list .page-state:has-text("暂无数据")').waitFor()
        await reset(key)
        await back()
        if (key !== 'data') await show('.work-entry').waitFor()
        else await loaded()
    }

    async function exercise(key: Key) {
        await open(key)
        await search(key, id + 'none')
        await show('.work-list .page-state:has-text("暂无数据")').waitFor()
        await reset(key)
        await add(key)
        await edit(key)
        if (key === 'dict') await exercise('data')
        if (key === 'notice') {
            await back()
            await click('.mobile-tab:has-text("首页")')
            const item = show('.notice:has-text("' + id + '")')
            await item.locator('.unread').waitFor()
            await response('/system/notice/markRead', () => item.locator('.notice-row').click())
            await item.locator('.unread').waitFor({state: 'hidden'})
            await item.locator('.notice-body').filter({hasText: id}).waitFor()
            await item.locator('.notice-row').click()
            await click('.mobile-tab:has-text("工作台")')
            await open(key)
            await search(key)
        }
        if (key === 'user' || key === 'role') {
            await back()
            await show('.work-entry').waitFor()
        } else await remove(key)
    }

    async function verifyLastPage() {
        console.log('岗位第二页唯一一条记录移出筛选范围后返回第一页')
        await open('post')
        const prefix = id + 'page'
        await search('post', prefix)
        for (let i = 0; i < 11; i++) {
            await click('.action-add')
            await fill('postName', prefix + i)
            await fill('postCode', prefix + i)
            await submit('post', 'add')
        }
        const second = await response(path('post', 'list'), () => click('.uni-pagination__btn'))
        assert.equal(second.request().postDataJSON().pageNum, 2)
        assert.equal((await second.json()).total, 11)
        await loaded()
        assert.equal(await page.locator('.record:visible').count(), 1)
        await response(path('post', 'detail'), () => action('修改'))
        await fill('postCode', id + 'moved')
        await submit('post', 'edit')
        assert.equal(await query().inputValue(), prefix)
        assert.equal(await page.locator('.record:visible').count(), 10)
        assert.equal(await show('.uni-pagination').isVisible(), false)
        await search('post')
        for (let i = 0; i < 11; i++) {
            await action('删除')
            await Promise.all([
                response(path('post', 'remove'), confirm),
                page.waitForResponse(r => r.url().endsWith(path('post', 'list')))
            ])
            await loaded()
        }
        await show('.work-list .page-state:has-text("暂无数据")').waitFor()
        await back()
        await show('.work-entry').waitFor()
    }

    async function cleanup(key: 'user' | 'role') {
        await open(key)
        await search(key)
        await remove(key)
    }

    return {exercise, cleanup, verifyLastPage}
}
