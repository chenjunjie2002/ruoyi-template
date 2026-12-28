import {invalidMenuQueries, overflowOrders} from '../../shared/tests/fixtures.ts'
import {strict as assert} from 'node:assert'
import type {EditablePage as Key} from '../src/utils/constant.ts'
import type {WorkForm, WorkRow, Menu} from '../src/api/system/work.ts'
import type {Page, Response, Route, Locator, Request} from 'playwright-core'
import {VERSION_CONFLICT_CODE} from '../../shared/error-code.ts'
import {maxSortOrder, menuType, rootId} from '../../shared/ui-fields.ts'
import {controls, whileSaving, type Controls} from './h5-browser.mts'

interface Resource {
    module: string
    title: string
    field: string
    values: Record<string, string>
}

interface DetailRow extends WorkRow {
    version: number
    postId?: string
    query?: string
}

type DetailData = DetailRow | {user: DetailRow}

export interface Detail {
    row: DetailRow
    data: DetailData
}

export interface Workspace {
    exercise(key: Key): Promise<void>
    cleanup(key: 'user' | 'role'): Promise<void>
    verifyLastPage(): Promise<void>
    open(key: Key): Promise<Response>
    search(key: Key, value?: string): Promise<void>
    action(label: string): Promise<void>
    detail(key: Key): Promise<Detail>
    submit(key: Key, method: 'add' | 'edit'): Promise<WorkForm>
    remove(key: Key): Promise<void>
    add(key: Key): Promise<void>
}

/**
 * 为移动端工作台建立使用独立数据标识的表单和列表测试。
 *
 * @param page - 隔离浏览器页面
 * @param id - 本组测试记录标识
 * @param password - 创建临时用户的初始密码
 * @returns 工作台各功能的操作及验证方法
 */
export function workspace(page: Page, id: string, password: string): Workspace {
    const {show, click, text, field, fill, back, confirm, loaded, checkWidth, response, chooseImage}: Controls = controls(page)
    const resources: Record<Key, Resource> = {
        role: {module: 'role', title: '角色管理', field: 'roleName', values: {roleName: id, roleKey: id}},
        user: {module: 'user', title: '用户管理', field: 'userName', values: {userName: id, nickName: id, password}},
        dept: {module: 'dept', title: '部门管理', field: 'deptName', values: {deptName: id}},
        menu: {module: 'menu', title: '菜单管理', field: 'menuName', values: {menuName: id, path: id}},
        post: {module: 'post', title: '岗位管理', field: 'postCode', values: {postName: id, postCode: id}},
        dict: {module: 'dict/type', title: '字典管理', field: 'dictName', values: {dictName: id, dictType: id}},
        data: {module: 'dict/data', title: '字典数据', field: 'dictLabel', values: {dictLabel: id, dictValue: id}},
        config: {module: 'config', title: '参数设置', field: 'configName', values: {configName: id, configKey: id, configValue: id}},
        notice: {module: 'notice', title: '通知公告', field: 'noticeTitle', values: {noticeTitle: id}}
    }
    const path: (key: Key, action: string) => string = (key: Key, action: string): string => '/system/' + resources[key].module + '/' + action
    const record: () => Locator = (): Locator => show('.record:has(.record-title:has-text("' + id + '"))')
    const query: () => Locator = (): Locator => page.locator('.query-field input:visible:enabled').first()

    async function open(key: Key): Promise<Response> {
        const {title}: Resource = resources[key]
        console.log('打开', title)
        const list: Response = await response(path(key, 'list'), (): Promise<void> => key === 'data' ? action(title) : click('.work-entry:has-text("' + title + '")'))
        await loaded()
        await checkWidth()
        return list
    }

    async function search(key: Key, value: string = id): Promise<void> {
        await query().fill(value)
        const result: Response = await response(path(key, 'list'), (): Promise<void> => click('.action-search'))
        assert.equal(result.request().postDataJSON()[resources[key].field], value)
        await loaded()
    }

    async function reset(key: Key): Promise<void> {
        const empty: Locator = show('.work-list .list-status:has-text("没有符合条件的记录")')
        await empty.waitFor()
        const result: Response = await response(path(key, 'list'), (): Promise<void> => empty.locator('uni-button:has-text("重置筛选")').click())
        assert(!result.request().postDataJSON()[resources[key].field])
        if (key === 'data') assert.equal(result.request().postDataJSON().dictType, id)
        await loaded()
        await page.waitForFunction((input: HTMLElement | SVGElement): boolean => input instanceof HTMLInputElement && input.value === '', await query().elementHandle(), {timeout: 1500})
    }

    async function action(label: string): Promise<void> {
        await record().waitFor()
        const direct: Locator = record().locator('[aria-label="' + label + '"]')
        if (await direct.count()) return direct.click()
        await record().locator('[aria-label="更多"]').click()
        await record().locator('.record-menu uni-button').filter({hasText: label}).click()
    }

    async function detail(key: Key): Promise<{ row: DetailRow; data: DetailData }> {
        const result: Response = await response(path(key, 'detail'), (): Promise<void> => action('详情'))
        await record().locator('.detail-row').first().waitFor()
        const data: DetailData = (await result.json()).data
        assert.equal('version' in data, key !== 'user')
        const row: DetailRow = 'version' in data ? data : data.user
        assert(Number.isInteger(row.version))
        assert.equal(row[resources[key].field], id)
        await checkWidth()
        return {row, data}
    }

    async function submit(key: Key, method: 'add' | 'edit'): Promise<WorkForm> {
        const [result]: [Response, Response] = await Promise.all([
            response(path(key, method), (): Promise<void> => click('.actions .primary')),
            page.waitForResponse((r: Response): boolean => r.url().endsWith(path(key, 'list')))
        ])
        const payload: WorkForm = result.request().postDataJSON()
        if (method === 'edit') assert(Number.isInteger(payload.version))
        else assert(!('version' in payload))
        if (key === 'role') assert(Array.isArray(payload.menuIds) && payload.menuIds.length > 0)
        if (key === 'user') assert.equal(payload.roleIds?.length, 1)
        await loaded()
        return payload
    }

    async function submitWithDelay(key: 'post' | 'role'): Promise<void> {
        await whileSaving(page, path(key, 'edit'), (): Promise<WorkForm> => submit(key, 'edit'), async (): Promise<void> => {
            assert(await show('.edit-page').evaluate((el: HTMLElement | SVGElement): boolean => el.hasAttribute('inert')))
            assert(!await field(key === 'post' ? 'postName' : 'roleName').isEditable())
            if (key === 'role') {
                const tab: Locator = text('菜单权限')
                await tab.scrollIntoViewIfNeeded()
                assert(await tab.evaluate((element: HTMLElement | SVGElement): boolean => {
                    const box: DOMRect = element.getBoundingClientRect()
                    return !element.contains(document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2))
                }))
            }
        })
    }

    async function add(key: Key): Promise<void> {
        const {values, title}: Resource = resources[key]
        console.log('新增', title)
        await click('.action-add')
        await field(Object.keys(values)[0]).waitFor()
        await click('.actions .primary')
        await show('.edit-page .uni-forms-item__error:has-text("不能为空")').waitFor()
        await field(Object.keys(values)[0]).and(page.locator(':focus')).waitFor()
        for (const [key, value] of Object.entries(values)) await fill(key, value)
        if (key === 'role') {
            await text('菜单权限').click()
            const selections: string[] = ['全选', '反选', '清空']
            for (const label of selections) await click('.permissions uni-button:has-text("' + label + '")')
            const filter: Locator = show('.permission-search input')
            await filter.fill(id)
            await text('没有找到相关权限').waitFor()
            await filter.fill('岗位管理')
            await show('.permissions .permission.is-disabled').waitFor()
            assert(!await show('.permissions .selection-actions').isVisible())
            await click('.permission:has-text("岗位管理")')
            const checked: Locator = show('.permission:has-text("岗位管理") .choice-check.is-checked')
            await checked.waitFor()
            await checked.click()
            await checked.waitFor({state: 'hidden'})
            await click('.permission:has-text("岗位管理") .choice-check')
            await checked.waitFor()
            await filter.fill('')
            await show('.permissions .selection-actions').waitFor()
            await text('基本信息').click()
        } else if (key === 'post') {
            for (const value of overflowOrders) {
                await fill('postSort', value)
                await click('.actions .primary')
                assert.equal(await field('postSort').inputValue(), value)
                await show('#field-postSort .uni-forms-item__error:has-text("' + maxSortOrder + '")').waitFor()
                assert.equal(await field('postName').inputValue(), id)
            }
            await fill('postSort', '0')
        } else if (key === 'menu') {
            // 临时切换到菜单再切回目录，隐藏的权限和路由草稿不能拦截保存或写入目录。
            await click('#field-menuType .checklist-box:has-text("菜单")')
            for (const query of invalidMenuQueries) {
                await fill('query', query)
                await click('.actions .primary')
                await show('#field-query .uni-forms-item__error:has-text("JSON 对象")').waitFor()
                assert.equal(await field('query').inputValue(), query)
            }
            await fill('perms', '不能提交的权限.')
            await fill('component', 'draft/component')
            await fill('routeName', 'DraftRoute')
            await click('#field-menuType .checklist-box:has-text("目录")')
            await field('perms').waitFor({state: 'hidden'})
        } else if (key === 'user') {
            const field: Locator = show('#field-roleIds')
            const choice: Locator = field.locator('.checklist-box').filter({hasText: id})
            if (await choice.count()) {
                await choice.click()
                const tick: Locator = choice.locator('.checkbox__inner')
                assert(await tick.evaluate((el: HTMLElement | SVGElement): boolean => {
                    const style: CSSStyleDeclaration = getComputedStyle(el)
                    return style.backgroundImage.includes('gradient(') && style.backgroundColor.startsWith('rgba(')
                }), '角色多选保留透明底与勾选高光')
            } else await field.locator('.assignment').filter({hasText: id}).locator('.checklist-box').first().click()
        } else if (key === 'dept') {
            await click('#field-parentId .uni-select__input-box')
            await page.locator('#field-parentId .uni-select__selector-item:visible').first().click()
        } else if (key === 'notice') {
            await page.locator('#field-noticeType .checklist-box:visible').first().click()
            await show('#noticeEditor .ql-editor').fill('公告正文 ' + id)
            const strong: Locator = show('#field-noticeContent .ql-toolbar .ql-bold')
            assert(await strong.evaluate((button: Element): boolean => button.clientHeight >= 44 &&
                (button.querySelector('svg')?.getBoundingClientRect().width ?? 0) > 0))
            await show('#noticeEditor .ql-editor').press('Control+a')
            await strong.click()
            await show('#noticeEditor strong').filter({hasText: id}).waitFor()
            await chooseImage('.image-button')
            await show('#noticeEditor .ql-editor img').waitFor()
        }
        await checkWidth()
        const payload: WorkForm = await submit(key, 'add')
        if (key === 'menu') assert(!('perms' in payload || 'component' in payload || 'routeName' in payload || 'query' in payload))
        if (key === 'post') assert.equal(payload.postSort, 0)
        await search(key)
        await record().waitFor()
    }

    async function edit(key: Key): Promise<void> {
        console.log('详情与修改', resources[key].title)
        const {row}: { row: DetailRow; data: DetailData } = await detail(key)
        if (key === 'post') {
            console.log('长编号、整数筛选边界与移除条件保留草稿')
            assert(typeof row.postId === 'string')
            assert.match(row.postId, /^\d+$/)
            await click('.query-actions uni-button:has-text("更多筛选")')
            await fill('postId', row.postId)
            await fill('postSort', '1'.repeat(21))
            await click('.action-search')
            await show('#field-postSort .query-error').waitFor()
            await fill('postSort', '0')
            const list: string = path('post', 'list')
            const query: Response = await response(list, (): Promise<void> => field('postSort').press('Enter'))
            assert.equal(query.request().postDataJSON().filterPostId, row.postId)
            assert.equal(query.request().postDataJSON().filterPostSort, '0')
            await loaded()
            const order: Locator = show('[aria-label="移除显示顺序并搜索"]')
            const position: () => Promise<number[]> = (): Promise<number[]> => order.evaluate(
                (el: HTMLElement | SVGElement): number[] => [(el as HTMLElement).offsetLeft, (el as HTMLElement).offsetTop])
            const initial: number[] = await position()
            await fill('postCode', id + 'draft')
            await show('[aria-label="移除岗位编码并搜索"]').waitFor()
            assert.deepEqual(await position(), initial)
            const removed: Response = await response(list, (): Promise<void> => click('[aria-label="移除岗位编号并搜索"]'))
            const body: Record<string, string> = removed.request().postDataJSON()
            assert(!('filterPostId' in body))
            assert.equal(body.postCode, id)
            assert.equal(body.filterPostSort, '0')
            await loaded()
            assert.equal(await field('postCode').inputValue(), id + 'draft')
            await fill('postCode', id + 'again')
            await fill('postCode', id)
            await response(list, (): Promise<void> => click('[aria-label="移除显示顺序并搜索"]'))
            await loaded()
        }
        const edited: string = id + 'x'
        const update: string = key === 'user' ? 'nickName' : key === 'dept' ? 'leader' : key === 'menu' ? 'path' :
            key === 'notice' ? 'noticeTitle' : key === 'post' ? 'postName' : key === 'data' ? 'dictValue' :
            key === 'config' ? 'configValue' : 'remark'
        await response(path(key, 'detail'), (): Promise<void> => action('修改'))
        await show('.actions .primary').waitFor()
        if (update === 'remark') await show('#field-remark textarea').fill(edited)
        else await fill(update, edited)
        await click('.actions uni-button:has-text("取消")')
        await click('.confirm-cancel')
        if (key === 'post') {
            console.log('双窗口修改冲突')
            const other: Page = await page.context().newPage()
            try {
                const stale: Controls = controls(other)
                await other.goto(page.url())
                await stale.fill('postName', id + 'y')
                await fill('postSort', String(maxSortOrder))
                await page.route('**/qa-api' + path(key, 'edit'), (route: Route): Promise<void> => route.fulfill({
                    json: {code: 500, msg: '测试暂时无法保存'}
                }), {times: 1})
                await response(path(key, 'edit'), (): Promise<void> => click('.actions .primary'), false)
                await show('.edit-page:not([inert])').waitFor()
                assert.equal(await field('postName').inputValue(), edited)
                assert(await field('postName').isEditable())
                await submitWithDelay(key)
                await stale.response(path(key, 'edit'), (): Promise<void> => stale.click('.actions .primary'), false)
                await stale.show('.feedback-toast.error').waitFor()
                assert.equal(await stale.field('postName').inputValue(), id + 'y')
                await stale.click('.actions uni-button:has-text("取消")')
                await stale.confirm()
            } finally {
                await other.close()
            }
        } else if (key === 'role') await submitWithDelay(key)
        else await submit(key, 'edit')
        const current: Response = (await response(path(key, 'detail'), (): Promise<void> => action('详情')))
        const data: DetailData = (await current.json()).data
        assert.equal('version' in data, key !== 'user')
        const saved: DetailRow = 'version' in data ? data : data.user
        assert.equal(saved.version, row.version + 1)
        assert.equal(saved[update], edited)
        if (key === 'post') assert.equal(saved.postSort, maxSortOrder)
        if (key === 'user') assert(saved.deptId == null, '未选部门应保持为空')
        if (key === 'notice') assert(saved.noticeContent?.includes('<img') && saved.noticeContent.includes(id))
        await record().locator('.detail-row').first().waitFor()
        await action('详情')
        if (key === 'post') {
            console.log('单条变更历史')
            await response('/monitor/operlog/changes', (): Promise<void> => action('变更历史'))
            await show('.change-context').waitFor()
            await show('.summary').click()
            await show('.audit-detail').waitFor()
            await back()
            await record().waitFor()
        }
    }

    async function verifyMenuParents(menus: Menu[]): Promise<void> {
        console.log('菜单上级与子项联动')
        const parent: Menu | undefined = menus.find((row: Menu): boolean => row.menuType === menuType.directory && row.parentId === rootId &&
            menus.some((child: Menu): boolean => child.parentId === row.menuId && child.menuType === menuType.page))
        assert(parent)
        const child: Menu | undefined = menus.find((row: Menu): boolean => row.parentId === parent.menuId && row.menuType === menuType.page)
        assert(child)
        const directory: Locator = page.locator('.record:visible').filter({has: page.locator('.record-title').filter({hasText: parent.menuName})}).first()
        await directory.locator('[aria-label="修改"]').click()
        const disabled: Locator = page.locator('#field-menuType .checklist-box.is-disable:visible')
        await disabled.nth(1).waitFor()
        assert.equal(await disabled.count(), 2)
        await back()
        await loaded()
        console.log('直接打开同一路径下不同菜单的修改链接')
        await back()
        await show('.work-entry').waitFor()
        const address: (id: string) => string = (id: string): string => new URL('/#/pages/work/edit?type=menu&id=' + id, page.url()).href
        const linkedMenus: Menu[] = [parent, child]
        for (const {menuId, menuName} of linkedMenus) {
            const detail: Response = await response(path('menu', 'detail'), (): Promise<Response | null> => page.goto(address(menuId)))
            assert.equal(detail.request().postDataJSON().menuId, menuId)
            assert.equal(await field('menuName').inputValue(), menuName)
            if (menuId === parent.menuId) {
                await fill('menuName', id)
                const targets: string[] = [address(child.menuId), '/#/pages/mine/index', '/#/pages/mine/help/index']
                for (const target of targets) {
                    await page.goto(new URL(target, page.url()).href)
                    await click('.confirm-cancel')
                    assert.equal(page.url(), address(parent.menuId))
                    assert.equal(await field('menuName').inputValue(), id)
                }
                await page.goto(new URL('/#/pages/work/index', page.url()).href)
                await confirm()
            } else await back()
            await show('.work-entry').waitFor()
        }
        await open('menu')
        await click('.action-add')
        const select: () => Promise<void> = (): Promise<void> => click('#field-parentId .uni-select__input-box')
        const choices: Locator = page.locator('#field-parentId .uni-select__selector-item:visible')
        const parentPage: Locator = choices.filter({hasText: child.menuName}).first()
        await select()
        await parentPage.locator('.uni-select__selector__disabled').waitFor()
        assert(await parentPage.evaluate((el: HTMLElement | SVGElement): boolean => el.classList.contains('is-disabled') && getComputedStyle(el).backgroundImage === 'none'))
        assert.equal(await parentPage.getAttribute('aria-disabled'), 'true')
        assert(await show('#field-parentId .uni-select.is-focused').isVisible())
        await choices.first().click()
        await click('#field-menuType .checklist-box:has-text("按钮")')
        await select()
        await parentPage.click()
        await disabled.nth(1).waitFor()
        await select()
        assert(await parentPage.evaluate((el: HTMLElement | SVGElement): boolean => el.classList.contains('is-selected') && getComputedStyle(el).backgroundImage.includes('gradient(')))
        await choices.first().click()
        await disabled.first().waitFor({state: 'hidden'})
        await click('#field-menuType .checklist-box:has-text("目录")')
        await show('.edit-indicator').waitFor({state: 'hidden'})
        await back()
        await loaded()
    }

    async function switchMenuTypes(): Promise<void> {
        console.log('目录、按钮和菜单互转，切换类型不提交隐藏草稿')
        const menuTypes: string[] = ['按钮', '菜单', '目录']
        for (const label of menuTypes) {
            await response(path('menu', 'detail'), (): Promise<void> => action('修改'))
            if (label === '按钮') await click('#field-isFrame .checklist-box:has-text("是")')
            await click('#field-menuType .checklist-box:has-text("' + label + '")')
            if (label === '按钮') await fill('perms', id + ':list')
            else await fill('path', id + 'route')
            if (label === '菜单') {
                await fill('component', 'qa/' + id)
                await fill('routeName', id + 'name')
                await fill('query', '{"qa":true}')
            }
            const body: WorkForm = await submit('menu', 'edit')
            if (label === '按钮') assert(!('path' in body || 'isFrame' in body || 'visible' in body || 'icon' in body))
            if (label === '目录') assert(!('component' in body || 'perms' in body))
            const {row}: { row: DetailRow; data: DetailData } = await detail('menu')
            assert.equal(row.menuType, body.menuType)
            if (label === '按钮') {
                assert.equal(row.perms, id + ':list')
                assert(!row.path)
            }
            if (label === '菜单') {
                assert.equal(row.component, 'qa/' + id)
                assert(typeof row.query === 'string')
                assert.deepEqual(JSON.parse(row.query), {qa: true})
            }
            if (label === '目录') assert(!row.perms && !row.component && !row.query && !row.routeName)
            await action('详情')
        }
    }

    async function remove(key: Key): Promise<void> {
        console.log('删除', resources[key].title)
        await action('删除')
        await click('.confirm-cancel')
        await action('删除')
        await response(path(key, 'remove'), confirm)
        await reset(key)
        await back()
        if (key !== 'data') await show('.work-entry').waitFor()
        else await loaded()
    }

    async function verifyDeletion(key: Key): Promise<void> {
        console.log('另一窗口删除后查看旧行并返回刷新', resources[key].title)
        const other: Page = await page.context().newPage()
        try {
            const stale: Workspace = workspace(other, id, password)
            const {show, loaded, response, back}: Controls = controls(other)
            const unexpected: string[] = []
            other.on('pageerror', (error: Error): number => unexpected.push(error.name))
            other.on('request', (request: Request): void => {
                const endpoint: string = new URL(request.url()).pathname
                if (endpoint.endsWith(path(key, 'add')) || endpoint.endsWith(path(key, 'edit'))) unexpected.push(endpoint)
            })
            await other.goto(page.url())
            await loaded()
            await stale.search(key)
            await remove(key)
            const expected: 500 | 100002 = key === 'user' ? 500 : VERSION_CONFLICT_CODE
            const check: (action: () => Promise<unknown>) => Promise<void> = async (action: () => Promise<unknown>): Promise<void> => {
                const result: Response = await response(path(key, 'detail'), action, false)
                assert.equal((await result.json()).code, expected)
            }
            await check((): Promise<void> => stale.action('详情'))
            await show('.detail .page-retry').waitFor()
            assert(!await show('.detail-row').isVisible())
            await check((): Promise<void> => stale.action('修改'))
            await show('.edit-page .page-retry').waitFor()
            assert(!await show('.edit-page .actions').isVisible())
            assert(!await show('.edit-page input').isVisible())
            await check((): Promise<void> => show('.edit-page .page-retry').click())
            await response(path(key, 'list'), back)
            await show('.work-list .list-status:has-text("没有符合条件的记录")').waitFor()
            assert.deepEqual(unexpected, [])
        } finally {
            await other.close()
        }
    }

    async function exercise(key: Key): Promise<void> {
        const list: Response = await open(key)
        if (key === 'menu' || key === 'dept') {
            await click('.list-toolbar uni-button:has-text("全部折叠")')
            await show('.branch-toggle[aria-expanded="false"]').waitFor()
            await click('.list-toolbar uni-button:has-text("全部展开")')
            await show('.branch-toggle[aria-expanded="true"]').waitFor()
            await checkWidth()
        }
        if (key === 'menu') await verifyMenuParents((await list.json()).data)
        await search(key, id + 'none')
        await reset(key)
        await add(key)
        if (key === 'menu' || key === 'dept') {
            await click('.list-toolbar uni-button:has-text("排序")')
            const order: Locator = record().locator('.work-tools-row input:visible')
            const value: string = await order.inputValue() === '1' ? '2' : '1'
            await order.fill(value)
            await click('.list-toolbar uni-button:has-text("保存排序")')
            const [updated]: [Response, Response] = await Promise.all([
                response(path(key, 'updateSort'), confirm),
                page.waitForResponse((r: Response): boolean => r.url().endsWith(path(key, 'list')))
            ])
            assert.deepEqual(updated.request().postDataJSON().orderNums, [value])
            await loaded()
        }
        await edit(key)
        if (key === 'menu') await switchMenuTypes()
        if (key === 'dict') await exercise('data')
        if (key === 'notice') {
            await back()
            await click('.mobile-tab:has-text("首页")')
            const item: Locator = show('.notice:has-text("' + id + '")')
            await item.locator('.unread').waitFor()
            await page.route('**/qa-api/system/notice/markRead', (route: Route): Promise<void> => route.fulfill({
                json: {code: 500, msg: '测试标记失败'}
            }), {times: 1})
            await response('/system/notice/markRead', (): Promise<void> => item.locator('.notice-row').click(), false)
            await item.locator('.notice-body').waitFor({state: 'hidden'})
            await item.locator('.unread').waitFor()
            await response('/system/notice/markRead', (): Promise<void> => item.locator('.notice-row').click())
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
        } else await verifyDeletion(key)
    }

    async function verifyLastPage(): Promise<void> {
        console.log('岗位第二页唯一一条记录移出筛选范围后返回第一页')
        await open('post')
        const prefix: string = id + 'page'
        await search('post', prefix)
        for (let i: number = 0; i < 11; i++) {
            await click('.action-add')
            await fill('postName', prefix + i)
            await fill('postCode', prefix + i)
            await submit('post', 'add')
        }
        const second: Response = await response(path('post', 'list'), (): Promise<void> => click('.uni-pagination__btn'))
        assert.equal(second.request().postDataJSON().pageNum, 2)
        assert.equal((await second.json()).total, 11)
        await loaded()
        assert.equal(await page.locator('.record:visible').count(), 1)
        await response(path('post', 'detail'), (): Promise<void> => action('修改'))
        await fill('postCode', id + 'moved')
        await submit('post', 'edit')
        assert.equal(await query().inputValue(), prefix)
        assert.equal(await page.locator('.record:visible').count(), 10)
        assert.equal(await show('.uni-pagination').isVisible(), false)
        await search('post')
        for (let i: number = 0; i < 11; i++) {
            await action('删除')
            await Promise.all([
                response(path('post', 'remove'), confirm),
                page.waitForResponse((r: Response): boolean => r.url().endsWith(path('post', 'list')))
            ])
            await loaded()
        }
        await show('.work-list .list-status:has-text("没有符合条件的记录")').waitFor()
        await back()
        await show('.work-entry').waitFor()
    }

    async function cleanup(key: 'user' | 'role'): Promise<void> {
        await open(key)
        await search(key)
        await verifyDeletion(key)
    }

    return {exercise, cleanup, verifyLastPage, open, search, action, detail, submit, remove, add}
}
