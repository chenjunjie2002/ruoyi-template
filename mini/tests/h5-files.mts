/**
 * 仅在隔离服务及本地文件存储执行，独立于 Jenkins 和 test:unit。
 * 新建唯一命名的测试工作簿，下载校对后从回收站彻底删除本次测试创建的对象。
 */
import assert from 'node:assert/strict'
import {readFile} from 'node:fs/promises'
import * as XLSX from '@e965/xlsx'
import {unzipSync} from 'fflate'
import type {APIResponse, Download, FileChooser, Locator, Page, Response, Route} from 'playwright-core'
import {testId} from '../../shared/tests/fixtures.ts'
import {launch, controls, required, type BrowserSession, type Controls} from './h5-browser.mts'

const app: BrowserSession = await launch()
const code: string = testId()
const name: string = 'H5-' + code + '.xlsx'
const renamed: string = '重命名-' + code + '.xlsx'
const workbook: XLSX.WorkBook = XLSX.utils.book_new()
XLSX.utils.book_append_sheet(workbook, XLSX.utils.aoa_to_sheet([['测试记录'], [code]]), '本地工作表')
const source: Buffer = XLSX.write(workbook, {bookType: 'xlsx', type: 'buffer'})

/**
 * 校对下载文件字节以及打包后的文件名。
 *
 * @param page - 当前隔离页面
 * @param press - 当前下载按钮的点击操作
 * @param zip - 是否下载压缩包
 * @returns 校对完成
 */
async function verifyDownload(page: Page, press: () => Promise<void>, zip: boolean): Promise<void> {
    const [download]: [Download, void] = await Promise.all([page.waitForEvent('download'), press()])
    const bytes: Buffer = await readFile(await download.path())
    if (zip) {
        assert.match(download.suggestedFilename(), /\.zip$/)
        const entries: Record<string, Uint8Array> = unzipSync(bytes)
        assert.deepEqual(Object.keys(entries), [name])
        assert.deepEqual(Buffer.from(entries[name]), source)
    } else {
        assert.equal(download.suggestedFilename(), name)
        assert.deepEqual(bytes, source)
    }
    await download.delete()
}

/**
 * 覆盖上传、筛选、显隐列、预览、重命名、下载、任务定位、恢复和删除。
 *
 * @returns 本次会话的验证结果
 */
async function verify(): Promise<void> {
    const page: Page = await app.open(390, 844)
    const {login, logout, show, text, click, fill, tab, response, back, confirm, checkWidth}: Controls = controls(page)
    const card = (file: string): Locator => page.locator('.work-card:visible').filter({
        has: page.locator('.name').filter({hasText: file})
    }).last()
    const press = (label: string): Promise<void> => click('.mobile-action:has-text("' + label + '")')
    const action = (file: string, label: string): Promise<void> => card(file)
        .locator('.mobile-action:not([disabled])').filter({hasText: label}).click()
    const scope = async (label: string): Promise<void> => {
        await page.locator('.selector:visible .uni-select__input-box').first().click()
        await response('/system/file/list', (): Promise<void> => click('.uni-select__selector-item:has-text("' + label + '")'))
    }
    const trash = async (): Promise<void> => {
        await action(renamed, '移入回收站')
        await response('/system/file/trash', confirm)
        await card(renamed).waitFor({state: 'hidden'})
        await scope('回收站')
        await card(renamed).waitFor()
    }
    await login(required('H5_TEST_USER'), required('H5_TEST_PASSWORD'))
    delete process.env.H5_TEST_PASSWORD
    await tab('工作台')
    await show('.work-entry').waitFor()
    await click('.work-entry:has-text("文件资源中心")')
    await show('.selector').waitFor()
    await checkWidth()
    const [chooser]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'), press('上传文件')])
    // 模拟文件已写入、客户端尚未收到确认时取消。重试必须探测原对象，不得上传第二次。
    const interrupt: boolean = process.argv.includes('--cancel-after-write')
    const storage: string = new URL('/common/storage/', required('H5_TEST_API')).href
    let writes: number = 0
    if (interrupt) await page.route(storage + 'upload', async (route: Route): Promise<void> => {
        if (route.request().method() !== 'POST') return route.continue()
        writes++
        const result: APIResponse = await route.fetch({maxRedirects: 0})
        if (!result.ok()) return route.fulfill({response: result})
        // 等待通过任务页取消此请求，模拟网络确认滞后。
        await text('上传中 1').waitFor()
        await page.locator('.work-card:visible').filter({hasText: name}).locator('.mobile-action:has-text("取消")').click()
        await route.abort().catch((): void => {})
    })
    await response('/common/uploadToken', (): Promise<void> =>
        chooser.setFiles({name, mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', buffer: source}))
    if (interrupt) {
        await press('上传任务')
        await card(name).locator('.cancelled').waitFor()
        const [probe]: [Response, void] = await Promise.all([
            page.waitForResponse((res: Response): boolean => res.url() === storage + 'probe' && res.request().method() === 'POST'),
            action(name, '重试')
        ])
        assert.equal(probe.status(), 200)
        await card(name).locator('.done').waitFor()
        assert.equal(writes, 1)
        await back()
        console.log('H5 写入后取消、探测原对象、免重复上传重试通过')
    }
    await card(name).waitFor()
    console.log('H5 上传工作簿、同步资源列表通过')
    // 从上传任务返回时，列表会先读缓存再按目录同步结果刷新。只检查由搜索条件发起的请求。
    await show('.work-panel .mobile-action:has-text("刷新"):not([disabled])').waitFor()
    await fill('fileName', code)
    const [result]: [Response, void] = await Promise.all([
        page.waitForResponse((res: Response): boolean => res.url().endsWith('/system/file/list') &&
            res.request().postDataJSON().fileName === code),
        press('搜索')
    ])
    assert.equal((await result.json()).total, 1)
    await text('共 1 个').waitFor()
    await press('更多筛选')
    await show('#field-fileId input').waitFor()
    await press('收起')
    await press('显隐列')
    await click('.column:has-text("文件格式")')
    await card(name).locator('.metadata').getByText('xlsx').waitFor({state: 'hidden'})
    await press('恢复默认')
    await card(name).locator('.metadata').getByText('xlsx').waitFor()
    await press('显隐列')
    await press('缩略图')
    await card(name).locator('.format').waitFor()
    await page.setViewportSize({width: 320, height: 720})
    await checkWidth()
    await page.setViewportSize({width: 390, height: 844})
    await press('列表')
    await action(name, '详情')
    await card(name).locator('.details').waitFor()
    await action(name, '收起')
    await action(name, '预览')
    await show('.preview .sheet-row').getByText(code).waitFor()
    await press('关闭')
    await verifyDownload(page, (): Promise<void> => action(name, '下载'), false)
    await card(name).locator('.check').click()
    await verifyDownload(page, (): Promise<void> => press('打包下载'), true)
    console.log('H5 筛选、显隐列、缩略图、详情、工作簿预览、原件和 ZIP 字节校对通过')
    await press('上传任务')
    await card(name).locator('.done').waitFor()
    await checkWidth()
    await fill('name', 'wrong-' + code)
    await press('搜索')
    await text('没有符合条件的记录').waitFor()
    await press('重置筛选')
    await action(name, '查看')
    await page.waitForURL(/pages\/work\/files\?fileId=\d+/)
    await card(name).waitFor()
    await action(name, '重命名')
    await card(name).locator('.details input').fill('wrong.pdf')
    await action(name, '确定')
    await card(name).locator('.details .error').waitFor()
    const filename: Locator = card(name).locator('.details input')
    await filename.fill(renamed.slice(0, -1))
    await page.keyboard.insertText(renamed.slice(-1))
    const renamedResult: Response = await response('/system/file/rename', (): Promise<void> => action(name, '确定'))
    assert.equal(renamedResult.request().postDataJSON().fileName, renamed)
    await card(renamed).waitFor()
    console.log('H5 上传任务过滤、查看、定位文件和重命名校验通过')
    await trash()
    await response('/system/file/restore', (): Promise<void> => action(renamed, '恢复'))
    await card(renamed).waitFor({state: 'hidden'})
    await scope('我的文件')
    await card(renamed).waitFor()
    await trash()
    await action(renamed, '彻底删除')
    await response('/system/file/remove', confirm)
    await card(renamed).waitFor({state: 'hidden'})
    await back()
    await press('清空已完成')
    await confirm()
    await text('暂无上传记录').waitFor()
    await back()
    await show('.selector').waitFor()
    await back()
    await show('.work-entry').waitFor()
    await logout()
    assert.deepEqual(app.errors, [])
    console.log('H5 回收、恢复、删除、任务清理及退出通过，接口数', app.paths.size)
}

try {
    await verify()
} catch (error: unknown) {
    if (app.errors.length) console.error(app.errors)
    throw error
} finally {
    await app.close()
}
