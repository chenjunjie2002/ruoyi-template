/** 仅测试隔离环境的本地存储，配置说明见 ../system/support.ts。 */
import {strict as assert} from 'node:assert'
import {readFile} from 'node:fs/promises'
import {createRequire} from 'node:module'
import {accept, action, api, closeModal, field, findRow, hasRoute, modal, Resource, run, tag, xlsx} from '../system/support.ts'

const {unzipSync} = createRequire(import.meta.url)('fflate') as typeof import('fflate')
const endpoint = '/system/file/'
const maxUploadBytes = 10 * 1024 * 1024
await run(async page => {
  if (!hasRoute('/tool/files')) return
  const origin = new URL(page.url()).origin
  const main = page.locator('main.app-main')
  const row = (name: string) => findRow(main, name)
  const button = (name: string) => main.getByRole('button', {name, exact:true})
  const settled = async () => {
    await main.getByText('正在读取文件目录',{exact:true}).waitFor({state:'hidden'})
    await main.locator('.table-filters[aria-busy="false"]').waitFor()
  }
  const category = async (name: string) => {
    await settled()
    const result = await api(page,endpoint+'list',()=>button(name).click())
    await main.locator('nav button[aria-pressed=true]').filter({hasText:name}).waitFor()
    await settled()
    return result
  }
  const book = xlsx.utils.book_new()
  xlsx.utils.book_append_sheet(book, xlsx.utils.aoa_to_sheet([['编号','名称'],['1234567890123456789', tag]]), '测试')
  const sample = [
    {name: tag+'.xlsx', mimeType:'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
      buffer: xlsx.write(book, {type:'buffer', bookType:'xlsx'}) as Buffer},
    {name: tag+'.txt', mimeType:'text/plain', buffer: Buffer.from('本地存储 '+tag)},
    {name: tag+'-min.txt', mimeType:'text/plain', buffer: Buffer.from('x')},
    {name: tag+'-max.txt', mimeType:'text/plain', buffer: Buffer.alloc(maxUploadBytes, 'a')}
  ]
  const sync = await api(page, endpoint+'sync', () => page.goto(origin+'/tool/files'))
  assert.equal(sync.data.configured, true)
  const [picker] = await Promise.all([page.waitForEvent('filechooser'), button('上传文件').click()])
  await picker.setFiles(sample)
  for (const file of sample) await row(file.name).waitFor()
  await row(sample[0].name).locator('.file-identity').click()
  await modal(page).locator('.sheet-sample').getByText(tag,{exact:true}).waitFor()
  const [download] = await Promise.all([page.waitForEvent('download'),action(modal(page),'download').click()])
  assert.equal(download.suggestedFilename(),sample[0].name)
  assert.deepEqual(await readFile(await download.path()), sample[0].buffer)
  await download.delete()
  await closeModal(page)
  for (const file of sample) await row(file.name).locator('.el-checkbox').click()
  const [zip] = await Promise.all([page.waitForEvent('download'),button('打包下载').click()])
  const contents = unzipSync(await readFile(await zip.path()))
  assert.equal(Object.keys(contents).length, sample.length)
  for (const file of sample) assert(Buffer.from(contents[file.name]).equals(file.buffer), file.name + ' 内容不一致')
  await zip.delete()
  console.log('1 字节至 10 MiB 文件上传、工作表预览、下载与打包字节一致')

  const mine = await category('我的文件')
  await main.locator('.library-view [title="缩略图"]').click()
  const gallery = main.locator('.file-gallery')
  const tile = gallery.locator('article').filter({hasText:sample[1].name})
  const menu = page.locator('.row-action-menu:visible')
  await tile.locator('.el-checkbox').click()
  assert(await button('打包下载').isEnabled())
  await action(tile,'more').click()
  await menu.getByText('文件详情',{exact:true}).click()
  await modal(page).getByText(sample[1].name,{exact:true}).waitFor()
  await closeModal(page)
  await tile.click({button:'right'})
  await menu.getByText('重命名',{exact:true}).waitFor()
  await gallery.locator('.el-scrollbar__wrap').dispatchEvent('scroll')
  await menu.waitFor({state:'hidden',timeout:3000})
  await action(gallery,'sort').click()
  await api(page,endpoint+'list',()=>page.locator('.el-dropdown-menu:visible').getByText('大小',{exact:true}).click(),{
    inspect:body=>{ assert.equal(body.sort,'fileSize'); assert.equal(body.scope,'mine') }
  })
  assert(await button('打包下载').isDisabled())
  const fileName = main.getByPlaceholder('请输入文件名称',{exact:true})
  await fileName.fill(tag+'-none')
  const empty = await api(page,endpoint+'list',()=>fileName.press('Enter'))
  assert.equal(empty.total,0)
  await api(page,endpoint+'list',()=>gallery.getByText('重置筛选',{exact:true}).click())
  await tile.waitFor()
  await main.locator('.library-view [title="列表"]').click()
  console.log('我的文件、缩略图选择、详情、右键收起、排序及空结果重置通过')

  if (hasRoute('/tool/uploads')) {
    await page.goto(origin+'/tool/uploads')
    await action(row(sample[0].name),'detail').click()
    await page.waitForURL(url => url.pathname === '/tool/files')
    await row(sample[0].name).locator('button.file-identity').waitFor()
    const original = mine.data.find((file:{fileName:string})=>file.fileName===sample[0].name)
    assert.equal(new URL(page.url()).searchParams.get('fileId'), original.fileId)
    await api(page,endpoint+'list',()=>action(main,'reset').click())
  }
  const renamed = tag+'-新名称.txt'
  await action(row(sample[1].name),'rename').click()
  const input = modal(page).locator('input:visible').first()
  await input.fill(tag+'.jpg')
  await action(modal(page),'confirm').click()
  await page.getByText('请输入文件名称并保留原扩展名',{exact:true}).waitFor()
  await input.fill(renamed)
  await api(page,endpoint+'list',()=>api(page,endpoint+'rename',()=>action(modal(page),'confirm').click(), {
    inspect: body => { assert.equal(typeof body.fileId,'string'); assert(Number.isInteger(body.version)) }
  }))
  await row(renamed).waitFor()
  await action(row(renamed),'detail').click()
  await modal(page).getByText(renamed,{exact:true}).waitFor()
  await closeModal(page)
  const names = sample.map((file, index) => index === 1 ? renamed : file.name)
  if (hasRoute('/system/notice')) {
    const notice = new Resource(page,'notice')
    await notice.open()
    await notice.search('公告标题',tag)
    await notice.add()
    await notice.fill({'公告标题':tag})
    await field(notice.dialog,'公告类型').getByText('公告',{exact:true}).click()
    await notice.dialog.locator('.ql-editor').click()
    await page.keyboard.insertText('引用校验'+tag)
    const image = tag+'.png'
    const source = await page.evaluate(()=>document.createElement('canvas').toDataURL().split(',')[1])
    const [file] = await Promise.all([page.waitForEvent('filechooser'),notice.dialog.locator('button.ql-image').click()])
    await file.setFiles({name:image,mimeType:'image/png',buffer:Buffer.from(source,'base64')})
    await notice.dialog.locator('.ql-editor img').waitFor()
    await notice.submit('add')
    await api(page,endpoint+'sync',()=>page.goto(origin+'/tool/files'))
    await category('业务引用')
    await row(image).locator('.el-checkbox').click()
    assert(await button('移入回收站').first().isDisabled())
    const reference = endpoint+'reference/detail'
    const openReferences = () => row(image).getByText('1 处',{exact:true}).click()
    await page.route('**'+reference,route=>route.fulfill({json:{code:403}}),{times:1})
    await api(page,reference,openReferences,{fail:true})
    await modal(page).getByText('无权限访问',{exact:true}).waitFor({timeout:5000})
    assert.equal(await action(modal(page),'retry').count(),0)
    await modal(page).getByRole('tab',{name:'基本信息'}).click()
    await modal(page).getByText(image,{exact:true}).waitFor()
    await closeModal(page)
    await page.route('**'+reference,route=>route.abort('failed'),{times:1})
    await openReferences()
    await modal(page).getByText('加载失败',{exact:true}).waitFor({timeout:5000})
    const links = await api(page,reference,()=>action(modal(page),'retry').click())
    assert.equal(links.data[0].businessName,tag)
    await api(page,'/system/notice/detail',()=>modal(page).locator('.reference-list button').click())
    const preview = page.locator('.notice-detail-dialog:visible')
    await preview.locator('.notice-title').filter({hasText:tag}).waitFor()
    await preview.locator('.notice-content img').evaluate(el=>(el as HTMLImageElement).decode())
    await action(preview,'close').click()
    await preview.waitFor({state:'hidden'})
    await closeModal(page)
    await notice.open()
    await notice.search('公告标题',tag)
    await notice.remove(tag)
    await api(page,endpoint+'sync',()=>page.goto(origin+'/tool/files'))
    await category('未引用')
    await row(image).waitFor()
    names.push(image)
    console.log('公告插图、引用保护、关联详情与解除引用通过')
  }
  for (const name of names) await row(name).locator('.el-checkbox').click()
  await button('移入回收站').first().click()
  await api(page,endpoint+'list',()=>api(page,endpoint+'trash',()=>accept(page), {
    inspect: body => assert.equal(body.fileIds.length,names.length)
  }))
  for (const name of names) await row(name).waitFor({state:'hidden'})
  const trashed = await category('回收站')
  for (const name of names) assert(trashed.data.some((item:{fileName:string})=>item.fileName===name),name)
  await row(renamed).locator('.el-checkbox').click()
  await api(page,endpoint+'list',()=>api(page,endpoint+'restore',()=>button('恢复').first().click()))
  await category('全部文件')
  await row(renamed).locator('.el-checkbox').click()
  await button('移入回收站').first().click()
  await api(page,endpoint+'list',()=>api(page,endpoint+'trash',()=>accept(page)))
  await category('回收站')
  for (const name of names) {
    await row(name).locator('.el-checkbox').click()
    await button('彻底删除').first().click()
    await api(page,endpoint+'list',()=>api(page,endpoint+'remove',()=>accept(page)))
    await row(name).waitFor({state:'hidden'})
  }
  console.log('任务跳转、重命名、详情、批量回收、恢复和彻底删除通过')
})
