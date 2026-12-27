/** 仅在独立的本地存储环境执行。登录和写入配置见 ../system/support.ts。 */
import type {Download, FileChooser, Page, Locator, Route, Request, Response, APIResponse} from 'playwright-core'
import type {Unzipped} from 'fflate'
import type {FileResource, FileLink} from '../../src/types/api/common.ts'
import type {JsonRow, JsonResult} from '../system/support.ts'
import {strict as assert} from 'node:assert'
import {readFile} from 'node:fs/promises'
import {createRequire} from 'node:module'
import {accept, action, api, confirmBox, findRow, hasRoute, modal, run, tag} from '../system/support.ts'

const {unzipSync}: typeof import('fflate') = createRequire(import.meta.url)('fflate')
type Sample = {name: string, mimeType: string, buffer: Buffer}
const root: string = '/system/file/'

await run(async (page: Page): Promise<void> => {
  if (!hasRoute('/tool/uploads')) return
  const origin: string = new URL(page.url()).origin
  await api(page,'/system/user/profile/detail',(): Promise<Response | null>=>page.goto(origin+'/user/profile/profile'))
  await page.getByAltText('点击上传头像').click()
  const dialog: Locator = modal(page)
  const png: string = await page.evaluate((): string=>{
    const canvas: HTMLCanvasElement = document.createElement('canvas')
    canvas.width = canvas.height = 192
    canvas.getContext('2d')!.fillRect(30,20,60,80)
    return canvas.toDataURL().split(',')[1]
  })
  const photo: Sample = {name:'原始照片.png',mimeType:'image/png',buffer:Buffer.from(png,'base64')}
  await dialog.locator('input[type=file]').setInputFiles(photo)
  await dialog.getByLabel('放大',{exact:true}).click()
  const writes:string[] = []
  page.on('request',(req: Request): void=>{
    const path: string = new URL(req.url()).pathname
    if (['/system/user/profile/avatar','/common/storage/upload',root+'remove',root+'trash'].some((s: string): boolean=>path.endsWith(s))) writes.push(path)
  })
  const token: string = '/common/uploadToken'
  await page.route('**'+token,(route: Route): Promise<void>=>route.fulfill({json:{code:500,msg:'测试头像签名失败'}}),{times:1})
  await api(page,token,(): Promise<void>=>action(dialog,'confirm').click(),{
    fail:true,inspect:(body: JsonRow): void=>{assert.equal(body.sourceKey,'avatar');assert.equal(body.fileName,'avatar.png')}
  })
  await dialog.locator('.el-dialog__headerbtn').click()
  await confirmBox(page).getByText('放弃修改',{exact:true}).click()
  await dialog.waitFor({state:'hidden'})
  await page.locator('.upload-indicator').click()
  await page.locator('.transfer-popover:visible').getByText('查看全部').click()
  const row: Locator = findRow(page.locator('main.app-main'),'avatar.png')
  await row.getByRole('button',{name:'重试',exact:true}).waitFor()
  await page.reload()
  await row.getByText('上传失败').waitFor()
  const reselect: Locator = row.getByRole('button',{name:'重选文件',exact:true})
  if (await reselect.count()) {
    const [picker]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'),reselect.click()])
    await picker.setFiles(photo)
    await page.getByText('请选择原文件',{exact:true}).waitFor()
    assert.fail('重选原图不能恢复浏览器生成的裁剪头像')
  }
  await row.getByRole('button',{name:'重新裁剪',exact:true}).click()
  await page.waitForURL((url: URL): boolean=>url.pathname==='/user/profile/profile')
  await page.getByAltText('点击上传头像').waitFor()
  await page.goto(origin+'/tool/uploads')
  const remove: Locator = row.getByRole('button',{name:'移除记录',exact:true})
  await remove.click()
  await confirmBox(page).getByText('取消',{exact:true}).click()
  await confirmBox(page).waitFor({state:'hidden'})
  await remove.click()
  await accept(page)
  await row.waitFor({state:'hidden'})
  await page.reload()
  await page.locator('.transfer-counts').waitFor()
  assert.equal(await row.count(),0)
  assert.deepEqual(writes,[])
  console.log('裁剪失败同会话可重试，刷新后可返回个人中心或移除本地记录，取消和确认均不修改头像及文件')
})

await run(async (page: Page): Promise<void> => {
  if (!hasRoute('/tool/files')) return
  const url: string = new URL('/tool/files',page.url()).href
  const main: (p: Page) => Locator = (p:Page): Locator=>p.locator('main.app-main')
  const button: (p: Page, name: string) => Locator = (p:Page,name:string): Locator=>main(p).getByRole('button',{name,exact:true}).first()
  const ready: (p: Page) => Promise<void> = async (p:Page): Promise<void> => {
    await main(p).getByText('正在读取文件目录',{exact:true}).waitFor({state:'hidden'})
    await main(p).locator('.table-filters[aria-busy="false"]').waitFor()
  }
  const visit: (p: Page) => Promise<void> = async (p:Page): Promise<void> => {
    await api(p,root+'sync',(): Promise<Response | null>=>p.goto(url))
    await ready(p)
  }
  const sample: Sample[] = ['保留','失效'].map((kind: string): Sample=>({name:tag+kind+'.txt',mimeType:'text/plain',buffer:Buffer.from(kind+tag)}))
  const [valid,removed]: typeof sample = sample
  await visit(page)
  const [picker]: [FileChooser, void] = await Promise.all([page.waitForEvent('filechooser'),button(page,'上传文件').click()])
  await picker.setFiles(sample)
  const select: (p: Page, name: string) => Promise<void> = (p:Page,name:string): Promise<void>=>findRow(main(p),name).locator('.el-checkbox').click()
  for (const file of sample) await findRow(main(page),file.name).waitFor()
  await ready(page)
  const files: JsonResult<FileResource[]> = await api<FileResource[]>(page,root+'list',(): Promise<void>=>button(page,'我的文件').click())
  const missingId: string | undefined = files.data.find((file:{fileName:string}): boolean=>file.fileName===removed.name)?.fileId
  assert(missingId)
  await ready(page)
  for (const file of sample) await select(page,file.name)
  const other: Page = await page.context().newPage()
  const trash: (name: string) => Promise<void> = async (name:string): Promise<void> => {
    await select(other,name)
    await button(other,'移入回收站').click()
    await api(other,root+'list',(): Promise<JsonResult>=>api(other,root+'trash',(): Promise<void>=>accept(other)))
    await findRow(main(other),name).waitFor({state:'hidden'})
  }
  await visit(other)
  try {
    // 使用实际签发的票据和文件内容，仅在浏览器端丢弃指定文件的读取回执。
    let failAll: boolean = false
    let ticket: string | undefined
    let signing: number = 0
    let reads: number = 0
    const served:string[] = []
    page.on('download',(download: Download): number=>served.push(download.suggestedFilename()))
    await page.route('**'+root+'links',async (route: Route): Promise<void>=>{
      signing++
      const response: APIResponse<JsonResult<FileLink[]>> = await route.fetch()
      const {data}: JsonResult<FileLink[]> = await response.json()
      ticket = data?.find((link:{fileId:string}): boolean=>link.fileId===missingId)?.ticket
      await route.fulfill({response})
    })
    await page.route('**/common/storage/read',async (route: Route): Promise<void>=>{
      reads++
      const response: APIResponse<unknown> = await route.fetch()
      assert.equal(response.status(),200)
      const body: {ticket: string} = route.request().postDataJSON()
      if (failAll || body.ticket === ticket) await route.abort('failed')
      else await route.fulfill({response})
    })
    for (const archive of [true,false]) {
      const [download]: [Download, void] = await Promise.all([
        page.waitForEvent('download',{timeout:12000}),
        button(page,archive?'打包下载':'下载').click()
      ])
      const bytes: NonSharedBuffer = await readFile(await download.path())
      if (archive) {
        const files: Unzipped = unzipSync(bytes)
        assert.deepEqual(Object.keys(files),[valid.name])
        assert.deepEqual(Buffer.from(files[valid.name]),valid.buffer)
      } else {
        assert.equal(download.suggestedFilename(),valid.name)
        assert.deepEqual(bytes,valid.buffer)
      }
      await download.delete()
      await confirmBox(page).getByText(removed.name,{exact:true}).waitFor()
      await accept(page)
      await confirmBox(page).waitFor({state:'hidden'})
    }
    failAll = true
    await button(page,'打包下载').click()
    for (const file of sample) await confirmBox(page).getByText(file.name,{exact:false}).waitFor()
    await accept(page)
    await confirmBox(page).waitFor({state:'hidden'})
    assert.equal(served.length,2)
    assert.equal(reads,6)
    assert.equal(signing,3)
    console.log('已签发的下载中一项读取失败，普通下载、打包保留成功项，全部失败不生成空包')

    await trash(removed.name)
    await api(page,root+'links',(): Promise<void>=>button(page,'打包下载').click(),{fail:true})
    await findRow(main(page),removed.name).waitFor({state:'hidden',timeout:6000})
    await ready(page)
    assert.equal(signing,4,'链接申请应整批拒绝，不可按项重签')
    assert.equal(reads,6)
    assert.equal(served.length,2)
    assert(await findRow(main(page),valid.name).locator('.el-checkbox input').isChecked())
    failAll = false
    const [retry]: [Download, void] = await Promise.all([page.waitForEvent('download'),button(page,'下载').click()])
    assert.deepEqual(await readFile(await retry.path()),valid.buffer)
    await retry.delete()
    console.log('跨页回收一项后整批拒绝，刷新后保留有效选择，可重新发起下载')
  } finally {
    for (const file of sample) if (await findRow(main(other),file.name).count()) await trash(file.name)
    await api(other,root+'list',(): Promise<void>=>button(other,'回收站').click())
    for (const file of sample) {
      await select(other,file.name)
      await button(other,'彻底删除').click()
      await api(other,root+'list',(): Promise<JsonResult>=>api(other,root+'remove',(): Promise<void>=>accept(other)))
      await findRow(main(other),file.name).waitFor({state:'hidden'})
    }
    await other.close()
  }
})
