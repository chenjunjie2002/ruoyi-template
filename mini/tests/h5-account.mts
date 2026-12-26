import {strict as assert} from 'node:assert'
import {randomBytes} from 'node:crypto'
import type {Page} from 'playwright-core'
import {controls} from './h5-browser.mts'

export async function verifyPublic(page: Page) {
    const {click, text, checkWidth, show, back} = controls(page)
    console.log('登录校验、协议、主题')
    await click('.login-btn')
    await text('请输入账号').waitFor()
    await checkWidth()
    await click('.appearance-button')
    await show('.platinum-dark').waitFor()
    await click('.appearance-button')
    for (const label of ['《用户协议》', '《隐私协议》']) {
        await text(label).click()
        await show('.browser-content iframe').waitFor()
        const url = await show('.browser-content iframe').getAttribute('src')
        assert(url?.startsWith('https://'))
        await back()
    }
}

export async function verifyAccount(page: Page, id: string, password: string) {
    const {
        login,
        logout,
        show,
        click,
        text,
        checkWidth,
        field,
        fill,
        tab,
        response,
        back,
        confirm,
        chooseImage
    } = controls(page)
    const updated = randomBytes(8).toString('hex') + 'Bc2'
    console.log('岗位授权与未授权页面拦截')
    await login(id, password)
    await tab('工作台')
    await show('.work-entry:has-text("岗位管理")').waitFor()
    assert.equal(await page.locator('.work-entry:visible').count(), 1)
    await click('.work-entry')
    await show('.summary').waitFor()
    await back()
    await page.goto(new URL('/#/pages/work/list?type=user', page.url()).href)
    await text('当前操作没有权限').waitFor()
    await back()
    await tab('我的')

    console.log('资料校验、未保存提醒、保存与回显')
    await text('编辑资料').click()
    const phone = '139' + String(randomBytes(4).readUInt32LE() % 100000000).padStart(8, '0')
    const nickname = '移动用户' + id
    await fill('nickName', nickname)
    await fill('phonenumber', '123')
    await fill('email', id + '@example.invalid')
    await click('.mobile-panel .primary')
    await text('请输入正确的手机号码').waitFor()
    await fill('phonenumber', phone)
    await page.locator('#field-sex .checklist-box:visible').first().click()
    await back()
    await click('.confirm-cancel')
    await response('/system/user/profile/edit', () => click('.mobile-panel .primary'))
    await click('.profile-info')
    await text(nickname).waitFor()
    await checkWidth()
    await back()

    console.log('选择头像、旋转、缩放裁剪与存储上传')
    await text('修改头像').click()
    await show('.crop-box').waitFor()
    await chooseImage('.crop-actions .mobile-action:has-text("选择头像")')
    await show('.crop-image img[src^="blob:"]').waitFor()
    await click('[aria-label="向左旋转"]')
    await click('[aria-label="向右旋转"]')
    const corner = await show('.crop-box .corner').boundingBox()
    assert(corner)
    const size = await show('.crop-box').boundingBox()
    await page.mouse.move(corner.x + 5, corner.y + 5)
    await page.mouse.down()
    await page.mouse.move(corner.x - 35, corner.y - 35, {steps: 4})
    await page.mouse.up()
    const cropped = await show('.crop-box').boundingBox()
    assert(cropped && size && cropped.width < size.width)
    await response('/system/user/profile/avatar', () => click('.crop-actions .primary'))
    await show('.profile-avatar').waitFor()

    console.log('帮助、文本页、关于、主题与缓存')
    await text('常见问题').click()
    await click('.question:has-text("若依开源吗")')
    await text('开源').waitFor()
    await back()
    await text('其他问题').click()
    await click('.question:has-text("退出登录")')
    await show('.view-content:has-text("应用设置")').waitFor()
    await back()
    await back()
    await text('关于我们').click()
    await show('.about-container .logo').waitFor()
    await text('版本信息').waitFor()
    await back()
    await text('应用设置').click()
    for (const label of ['深色', '浅色', '跟随系统']) {
        await click('.appearance-choice uni-label:has-text("' + label + '")')
        await show('.appearance-choice .chosen:has-text("' + label + '")').waitFor()
        assert.equal(await page.evaluate(() => document.body.classList.contains('platinum-dark')), label === '深色')
    }
    await text('清理缓存').click()
    await text('清理成功').waitFor()
    await click('.logout')
    await click('.confirm-cancel')

    console.log('临时用户密码校验、修改、重登和恢复')

    async function change(old: string, next: string) {
        await text('修改密码').click()
        await field('oldPassword').waitFor()
        await fill('oldPassword', old)
        await fill('newPassword', next)
        await fill('confirmPassword', old)
        await click('.mobile-panel .primary')
        await text('两次输入的密码不一致').waitFor()
        await fill('confirmPassword', next)
        await response('/system/user/profile/updatePwd', () => click('.mobile-panel .primary'))
        await show('.logout').waitFor()
        await logout()
        await login(id, next)
        await tab('我的')
        await text('应用设置').click()
    }

    await change(password, updated)
    await change(updated, password)
    await click('.logout')
    await confirm()
    await field('username').waitFor()
}
