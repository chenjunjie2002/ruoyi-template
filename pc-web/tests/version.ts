/** 运行在 PC 生产构建预览上。仅在独立浏览器中模拟版本号变化。 */
import assert from 'node:assert/strict'
import {api, run} from './system/support.ts'

await run(async page => {
    const origin = new URL(page.url()).origin
    const prompt = page.locator('.version-prompt')
    const getToken = async () => (await page.context().cookies(origin)).find(c => c.name === 'Admin-Token')?.value
    const token = await getToken()
    assert.ok(token)
    const profile = origin + '/user/profile?from=verify'
    for (const resource of [true, false]) {
        const version = await api(page, '/system/version', () => page.goto(profile))
        assert.ok(version.data.serverVersion)
        await page.locator('.profile-tabs').waitFor()
        const url = resource ? '**/version.json?*' : '**/system/version'
        const json = resource ? {version: 'test-resource'} : {code: 200, data: {serverVersion: 'test-server'}}
        await page.route(url, route => route.fulfill({json}), {times: 1})
        await page.evaluate(() => document.dispatchEvent(new Event('visibilitychange')))
        await prompt.getByText(resource ? '更新资源' : '强制更新', {exact: true}).waitFor()
        await page.keyboard.press('Escape')
        assert.ok(await prompt.isVisible())
        await api(page, '/getInfo', () => prompt.getByRole('button', {name: '重新加载'}).click())
        await page.locator('.profile-tabs').waitFor()
        const current = new URL(page.url())
        assert.equal(current.pathname, '/user/profile')
        assert.equal(current.searchParams.get('from'), 'verify')
        assert.ok(current.searchParams.has('_reload'))
        assert.ok(await getToken() === token)
        console.log(resource ? '前端更新确认及会话保留通过' : '后端版本更新确认及会话保留通过')
    }
})
