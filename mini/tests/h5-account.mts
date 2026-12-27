import {strict as assert} from 'node:assert'
import {generatedPassword, testEmail, testPhone} from '../../shared/tests/fixtures.ts'
import type {Page, Route, Locator, FileChooser, Response} from 'playwright-core'
import {VERSION_CONFLICT_CODE} from '../../shared/error-code.ts'
import {controls, whileSaving, type Controls} from './h5-browser.mts'

export async function verifyPublic(page: Page): Promise<void> {
    const {click, text, checkWidth, show, back, fill, field}: Controls = controls(page)
    console.log('登录校验、协议、主题')
    await click('.login-btn')
    await text('请输入账号').waitFor()
    await fill('username', 'qa')
    await field('password').press('Enter')
    await text('请输入密码').waitFor()
    await fill('username', '')
    await checkWidth()
    await click('.appearance-button')
    await show('.platinum-dark').waitFor()
    await click('.appearance-button')
    const agreements: string[] = ['《用户协议》', '《隐私协议》']
    for (const label of agreements) {
        await text(label).click()
        await show('.browser-content iframe').waitFor()
        const url: string | null = await show('.browser-content iframe').getAttribute('src')
        assert(url?.startsWith('https://'))
        if (label === '《隐私协议》') {
            await page.evaluate((): void => history.back())
            await field('username').waitFor()
            await page.evaluate((): void => history.forward())
            await show('.browser-content iframe').waitFor()
            await page.reload()
            await show('.browser-content iframe').waitFor()
            assert.equal(await show('.mobile-title').innerText(), '隐私政策')
        }
        await back()
    }
}

/**
 * 用隔离临时账号检查个人资料、联系方式、头像及密码修改。
 *
 * @param page - 临时用户页面
 * @param id - 隔离账号标识
 * @param password - 临时账号的初始密码
 * @param open - 按视口尺寸创建第二个浏览器会话
 * @returns 个人中心场景及临时密码恢复任务
 * @throws 页面回显或提交结果与预期不符时拒绝
 */
export async function verifyAccount(page: Page, id: string, password: string, open: (width: number, height: number) => Promise<Page>): Promise<void> {
    const {login, logout, show, click, text, checkWidth, field, fill, tab, response, back, confirm, chooseImage}: Controls = controls(page)
    const updated: string = generatedPassword()

    function saveWithDelay(path: string, keys: string[]): Promise<Response> {
        return whileSaving(page, path, (): Promise<Response> => response(path, (): Promise<void> => click('.mobile-panel .primary')), async (): Promise<void> => {
            for (const key of keys) assert(!await field(key).isEditable(), key + ' 保存期间不能编辑')
            assert(await show('.mobile-panel').evaluate((el: HTMLElement | SVGElement): boolean => el.hasAttribute('inert')))
        })
    }

    console.log('岗位授权与未授权页面拦截')
    await login(id, password)
    await tab('工作台')
    await show('.work-entry:has-text("岗位管理")').waitFor()
    assert.equal(await page.locator('.work-entry:visible').count(), 1)
    await click('.work-entry')
    await show('.summary').waitFor()
    await back()
    await show('.work-entry').waitFor()
    const routes: [string, string][] = [['list', '.work-list'], ['edit', '.edit-page']]
    for (const [route, container] of routes) {
        const hash: string = '#/pages/work/' + route + '?type=user'
        await page.goto(new URL('/' + hash, page.url()).href)
        await show(container + ' .page-state:has-text("当前操作没有权限")').waitFor()
        assert.equal(new URL(page.url()).hash, hash)
        assert(!await show('.actions .primary').isVisible())
        await back()
        await show('.work-entry').waitFor()
    }
    await tab('我的')

    console.log('资料校验、未保存提醒、保存与回显')
    // 登录本身可能更新用户的最后登录信息，两个会话均登录后再读取同一版资料。
    const other: Page = await open(320, 640)
    const stale: Controls = controls(other)
    await stale.login(id, password)
    await page.route('**/qa-api/system/user/profile/detail', (route: Route): Promise<void> => route.fulfill({
        json: {code: 500, msg: '测试读取资料失败'}
    }), {times: 1})
    await response('/system/user/profile/detail', (): Promise<void> => text('编辑资料').click(), false)
    await show('.page-retry').waitFor()
    const primaryProfile: Response = await response('/system/user/profile/detail', (): Promise<void> => click('.page-retry'))
    const phone: string = testPhone()
    const nickname: string = '移动用户' + id
    const finalNickname: string = nickname + '新'
    await fill('nickName', nickname)
    await fill('phonenumber', '123')
    await fill('email', testEmail(id))
    await click('.mobile-panel .primary')
    await text('请输入正确的手机号码').waitFor()
    await fill('phonenumber', phone)
    await fill('email', 'incorrect')
    await click('.mobile-panel .primary')
    await text('请输入正确的邮箱地址').waitFor()
    await fill('email', testEmail(id))
    await page.locator('#field-sex .checklist-box:visible').first().click()
    await show('.edit-indicator').waitFor()
    await page.evaluate((): void => history.back())
    await click('.confirm-cancel')
    await page.route('**/qa-api/system/user/profile/edit', (route: Route): Promise<void> => route.fulfill({
        json: {code: 500, msg: '测试保存资料失败'}
    }), {times: 1})
    await response('/system/user/profile/edit', (): Promise<void> => click('.mobile-panel .primary'), false)
    assert.equal(await field('nickName').inputValue(), nickname)
    assert.equal(await field('phonenumber').inputValue(), phone)
    await show('.edit-indicator').waitFor()
    console.log('个人资料双窗口修改冲突、保留草稿与重新加载')
    try {
        const detail: string = '/system/user/profile/detail'
        const edit: string = '/system/user/profile/edit'
        await stale.tab('我的')
        await stale.text('编辑资料').click()
        await stale.field('nickName').waitFor()
        const initial: Response = await stale.response(detail, (): Promise<Response | null> => other.reload())
        const version: number = (await initial.json()).data.user.version
        assert(Number.isInteger(version))
        assert.equal((await primaryProfile.json()).data.user.version, version)
        const draft: string = '草稿' + id
        await stale.fill('nickName', draft)
        await stale.fill('phonenumber', phone)
        await stale.fill('email', testEmail(id))
        const saved: Response = await saveWithDelay(edit, ['nickName', 'phonenumber', 'email'])
        assert.equal(saved.request().postDataJSON().version, version)
        const firstSession: string = saved.request().headers().authorization
        assert(firstSession && firstSession !== initial.request().headers().authorization)
        const conflict: () => Promise<void> = async (): Promise<void> => {
            const result: Response = await stale.response(edit, (): Promise<void> => stale.click('.mobile-panel .primary'), false)
            assert.equal(result.request().postDataJSON().version, version)
            assert.equal((await result.json()).code, VERSION_CONFLICT_CODE)
            await stale.show('.confirm-buttons .primary:has-text("重新加载")').waitFor()
        }
        await conflict()
        await stale.click('.confirm-cancel:has-text("继续编辑")')
        assert.equal(await stale.field('nickName').inputValue(), draft)
        await conflict()
        await other.route('**/qa-api' + detail, (route: Route): Promise<void> => route.fulfill({
            json: {code: 500, msg: '测试重读失败'}
        }), {times: 1})
        await stale.response(detail, stale.confirm, false)
        assert.equal(await stale.field('nickName').inputValue(), draft)
        await stale.show('.edit-indicator').waitFor()
        await conflict()
        const latest: Response = await stale.response(detail, stale.confirm)
        assert.equal((await latest.json()).data.user.version, version + 1)
        await stale.show('.edit-indicator').waitFor({state: 'hidden'})
        assert.equal(await stale.field('nickName').inputValue(), nickname)
        await stale.checkWidth()
        await stale.fill('nickName', finalNickname)
        const fresh: Response = await stale.response(edit, (): Promise<void> => stale.click('.mobile-panel .primary'))
        assert.equal(fresh.request().postDataJSON().version, version + 1)
        await stale.show('.mine-container').waitFor()
        await stale.logout()
    } finally {
        await other.context().close()
    }
    assert.equal(await show('.profile-info .user-name').innerText(), id)
    await click('.profile-info')
    await text(finalNickname).waitFor()
    await checkWidth()
    await back()

    console.log('选择头像、旋转、缩放裁剪与存储上传')
    await text('修改头像').click()
    await show('.crop-box').waitFor()
    await page.reload()
    await show('.crop-box').waitFor()
    const pickAvatar: string = '.crop-actions .mobile-action:has-text("选择头像")'
    const [picker]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'), click(pickAvatar)])
    await picker.setFiles({name: 'bad.png', mimeType: 'image/png', buffer: Buffer.from('invalid image')})
    await page.getByText('图片无法读取，请重新选择', {exact: true}).first().waitFor({timeout: 5000})
    assert.equal(await page.locator('.crop-image:visible').count(), 0)
    assert(await show('.crop-actions .primary').evaluate((el: HTMLElement | SVGElement): boolean => el.hasAttribute('disabled')), '坏图不能提交旧头像')
    await chooseImage(pickAvatar)
    await show('.crop-image img[src^="blob:"]').waitFor()
    await click('[aria-label="向左旋转"]')
    await click('[aria-label="向右旋转"]')
    const corner: { x: number; y: number; width: number; height: number } | null = await show('.crop-box .corner').boundingBox()
    assert(corner)
    const size: { x: number; y: number; width: number; height: number } | null = await show('.crop-box').boundingBox()
    await page.mouse.move(corner.x + 5, corner.y + 5)
    await page.mouse.down()
    await page.mouse.move(corner.x - 35, corner.y - 35, {steps: 4})
    await page.mouse.up()
    const cropped: { x: number; y: number; width: number; height: number } | null = await show('.crop-box').boundingBox()
    assert(cropped && size && cropped.width < size.width)
    await page.route('**/qa-api/common/uploadToken', (route: Route): Promise<void> => route.fulfill({
        json: {code: 500, msg: '测试申请上传凭证失败'}
    }), {times: 1})
    await response('/common/uploadToken', (): Promise<void> => click('.crop-actions .primary'), false)
    await show('.edit-indicator').waitFor()
    assert.equal((await show('.crop-box').boundingBox())?.width, cropped.width)
    await response('/system/user/profile/avatar', (): Promise<void> => click('.crop-actions .primary'))
    await show('.profile-avatar').waitFor()

    console.log('帮助、文本页、关于、主题与缓存')
    await text('常见问题').click()
    const categories: string[] = ['若依问题', '其他问题']
    for (const category of categories) {
        await text(category).click()
        const questions: Locator = page.locator('.question:visible')
        const labels: string[] = await questions.allInnerTexts()
        assert(labels.length)
        for (const question of labels) {
            await text(question.trim()).click()
            await show('.view-content').waitFor()
            assert.equal(await show('.mobile-title').innerText(), question.trim())
            assert((await show('.view-content').innerText()).trim())
            await back()
        }
    }
    await back()
    await text('关于我们').click()
    await show('.about-container .logo').waitFor()
    await text('版本信息').waitFor()
    await back()
    await text('应用设置').click()
    const appearances: string[] = ['深色', '浅色', '跟随系统']
    for (const label of appearances) {
        await click('.appearance-choice uni-label:has-text("' + label + '")')
        await show('.appearance-choice .chosen:has-text("' + label + '")').waitFor()
        assert.equal(await page.evaluate((): boolean => document.body.classList.contains('platinum-dark')), label === '深色')
    }
    await page.emulateMedia({colorScheme: 'dark'})
    await page.waitForFunction((): boolean => document.body.classList.contains('platinum-dark'))
    await page.emulateMedia({colorScheme: 'light'})
    await page.waitForFunction((): boolean => !document.body.classList.contains('platinum-dark'))
    await text('清理缓存').click()
    await text('清理成功').waitFor()
    await click('.logout')
    await click('.confirm-cancel')

    console.log('临时用户密码校验、修改、重登和恢复')
    async function change(old: string, next: string, reload: boolean = false): Promise<void> {
        await text('修改密码').click()
        await field('oldPassword').waitFor()
        if (reload) await page.reload()
        await fill('oldPassword', old)
        await fill('newPassword', next)
        await fill('confirmPassword', old)
        await click('.mobile-panel .primary')
        await text('两次输入的密码不一致').waitFor()
        await fill('confirmPassword', next)
        await saveWithDelay('/system/user/profile/updatePwd', ['oldPassword', 'newPassword', 'confirmPassword'])
        await show(reload ? '.mine-container' : '.logout').waitFor()
        await logout()
        await login(id, next)
        await tab('我的')
        await text('应用设置').click()
    }
    await change(password, updated)
    await change(updated, password, true)
    await click('.logout')
    await confirm()
    await field('username').waitFor()
}
