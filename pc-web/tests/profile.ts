/** 运行方式和环境变量见 system/support.ts。只使用本次创建的临时账号修改资料和密码。 */
import type {Cookie, Page, Locator, Route, Response, APIResponse} from 'playwright-core'
import type {FileResource, FileReference} from '../src/types/api/common.ts'
import type {JsonRow, JsonResult, TestUser} from './system/support.ts'
import assert from 'node:assert/strict'
import {generatedPassword, testEmail, testPhone} from '../../shared/tests/fixtures.ts'
import {assertBusinessCode} from '../../shared/tests/assertions.ts'
import {accept, action, api, confirmBox, findRow, hasRoute, input, login, modal, run, tag} from './system/support.ts'

await run(async (page: Page): Promise<void> => {
  const origin: string = new URL(page.url()).origin
  const token: string | undefined = (await page.context().cookies(origin)).find((c: Cookie): boolean => c.name === 'Admin-Token')?.value
  assert.ok(token)
  const apiRoot: string | undefined = await page.evaluate((): string | undefined => performance.getEntriesByType('resource')
    .map((e: PerformanceEntry): string => e.name).find((s: string): boolean => s.endsWith('/getInfo'))?.replace(/\/getInfo$/, ''))
  assert.ok(apiRoot)
  async function admin<T = void>(path: string, data: object): Promise<T> {
    const response: APIResponse<JsonResult<T>> = await page.request.post(apiRoot + path, {data, headers: {Authorization: 'Bearer ' + token}})
    const result: JsonResult<T> = await response.json()
    assertBusinessCode(path, result.code)
    return result.data
  }
  const initial: string = generatedPassword()
  const next: string = initial + 'A'
  await admin('/system/user/add', {userName: tag, nickName: tag, password: initial, status: '0',
    deptId: '105', roleIds: ['2'], postIds: ['1']})
  const [testUser]: TestUser[] = await admin<TestUser[]>('/system/user/list', {userName: tag})
  assert.equal(testUser.userName, tag)
  const header: Locator = page.locator('.avatar-wrapper')
  const tab: (name: string) => Locator = (name: string): Locator => page.getByRole('tab', {name, exact: true})
  const panel: Locator = page.locator('.profile-tabs [role=tabpanel]:visible')
  const save: Locator = action(panel, 'save')
  try {
    if (hasRoute('/system/post')) {
      await page.evaluate((): void => localStorage.setItem('layout-setting',JSON.stringify({tagsViewPersist:true})))
      await api(page,'/system/post/list',(): Promise<Response | null>=>page.goto(origin + '/system/post'))
      await page.locator('.tags-view-item[data-path="/system/post"]').waitFor()
    }
    await page.context().clearCookies()
    await login(page, tag, initial)
    await page.getByRole('dialog', {name:'安全提示'}).getByText('取消').click()
    assert.equal(await page.locator('.tags-view-item[data-path="/system/post"]').count(),0,'其他账号不能继承管理员页签')
    await header.click()
    const profile: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(page, '/system/user/profile/detail', (): Promise<void> =>
      page.locator('.el-dropdown-menu:visible').getByText('个人中心').click())
    assert.equal(profile.data.user.userName, tag)
    await input(panel, '用户昵称').fill('')
    await save.click()
    await panel.locator('.el-form-item__error').first().waitFor()
    const nick: string = '昵称' + tag
    const mail: string = testEmail(tag)
    await input(panel, '用户昵称').fill(nick)
    await input(panel, '手机号码').fill(testPhone())
    await input(panel, '邮箱').fill(mail)
    await panel.getByText('女', {exact: true}).click()
    await api(page, '/system/user/profile/edit', (): Promise<void> => save.click())
    await tab('个人信息').click()
    assert((await panel.innerText()).includes(mail))
    assert.equal((await header.innerText()).trim(), nick, '导航栏昵称应立即更新')
    const loaded: JsonResult<{user: TestUser}> = await api<{user: TestUser}>(page, '/system/user/profile/detail', (): Promise<Response | null> => page.reload())
    await page.getByRole('dialog', {name:'安全提示'}).getByText('取消').click()
    assert.equal(loaded.data.user.email, mail)
    assert.equal(loaded.data.user.sex, '1')
    console.log('个人资料校验、保存、重新载入通过')

    await tab('基本资料').click()
    const draft: string = '草稿' + tag
    await input(panel, '用户昵称').fill(draft)
    await tab('个人信息').click()
    await page.getByAltText('点击上传头像').click()
    const dialog: Locator = modal(page)
    const png: string = await page.evaluate((): string => {
      const canvas: HTMLCanvasElement = document.createElement('canvas')
      canvas.width = canvas.height = 192
      const draw: CanvasRenderingContext2D = canvas.getContext('2d')!
      draw.fillStyle = '#42669c'
      draw.fillRect(0, 0, 192, 192)
      draw.fillStyle = '#fff'
      draw.fillRect(24, 24, 80, 40)
      return canvas.toDataURL().split(',')[1]
    })
    const picker: Locator = dialog.locator('input[type=file]')
    const image: { name: string; mimeType: string; buffer: Buffer<ArrayBuffer> } = {name: 'profile.png', mimeType: 'image/png', buffer: Buffer.from(png, 'base64')}
    const confirm: Locator = action(dialog, 'confirm')
    await picker.setInputFiles({name: 'note.txt', mimeType: 'text/plain', buffer: Buffer.from('text')})
    await page.getByText(/文件格式错误，请上传图片类型/).waitFor()
    await picker.setInputFiles({name: 'wrong.png', mimeType: 'image/png', buffer: Buffer.from('broken')})
    await page.getByText('图片无法读取，请重新选择', {exact: true}).waitFor({timeout: 5000})
    assert(await confirm.isDisabled(), '坏图不能提交上一次的裁剪内容')
    await dialog.locator('.el-dialog__headerbtn').click()
    await confirmBox(page).getByText('继续编辑', {exact: true}).click()
    assert(await confirm.isDisabled())
    await picker.setInputFiles(image)
    await dialog.getByLabel('放大', {exact: true}).click()
    await page.keyboard.press('Escape')
    await confirmBox(page).getByText('放弃修改', {exact: true}).click()
    await dialog.waitFor({state: 'hidden'})
    await page.getByAltText('点击上传头像').press('Enter')
    await dialog.getByLabel('放大', {exact: true}).waitFor()
    // 先后选择尺寸相同但颜色不同的图片。重复选择同一文件也要恢复提交。
    const red: string = await page.evaluate((): string => {
      const canvas: HTMLCanvasElement = document.createElement('canvas')
      canvas.width = canvas.height = 192
      const ctx: CanvasRenderingContext2D = canvas.getContext('2d')!
      ctx.fillStyle = '#e22d2d'
      ctx.fillRect(0, 0, 192, 192)
      return canvas.toDataURL().split(',')[1]
    })
    await picker.setInputFiles({name: 'red.png', mimeType: image.mimeType, buffer: Buffer.from(red, 'base64')})
    await picker.setInputFiles(image)
    await picker.setInputFiles(image)
    await dialog.getByLabel('放大', {exact:true}).click()
    await dialog.getByLabel('缩小', {exact:true}).click()
    await dialog.getByLabel('向左旋转', {exact:true}).click()
    await dialog.getByLabel('向右旋转', {exact:true}).click()
    // 模拟一次签名失败，裁剪内容必须保留，重试走真实存储和绑定接口。
    const previous: string | null = await header.locator('img').getAttribute('src')
    await page.route('**/common/uploadToken', (route: Route): Promise<void> => route.fulfill({json: {code: 500, msg: '测试签名失败'}}), {times: 1})
    await api(page, '/common/uploadToken', (): Promise<void> => confirm.click(), {fail: true})
    assert(await dialog.isVisible())
    assert.equal(await header.locator('img').getAttribute('src'), previous)
    const [synced, uploaded]: [JsonResult<{user: TestUser}>, JsonResult<{url: string}>] = await Promise.all([
      api<{user: TestUser}>(page, '/system/user/profile/detail', (): Promise<void> => Promise.resolve()),
      api<{url: string}>(page, '/system/user/profile/avatar', (): Promise<void> => confirm.click())
    ])
    assert.equal(synced.data.user.version, loaded.data.user.version + 1)
    assert.ok(uploaded.data.url)
    await dialog.waitFor({state:'hidden'})
    const img: Locator = header.locator('img')
    await page.waitForFunction((url: string): boolean => {
      const el: HTMLImageElement | null = document.querySelector<HTMLImageElement>('.user-avatar')
      return !!el && el.src === url && el.naturalWidth > 0
    }, uploaded.data.url)
    assert.equal(await img.getAttribute('src'), uploaded.data.url)
    const actual: APIResponse<unknown> = await page.request.get(uploaded.data.url)
    assert(actual.ok())
    const pixel: number[] = await page.evaluate(async (bytes: string): Promise<number[]> => {
      const canvas: HTMLCanvasElement = document.createElement('canvas')
      const ctx: CanvasRenderingContext2D = canvas.getContext('2d')!
      const el: HTMLImageElement = new Image()
      el.src = 'data:image/png;base64,' + bytes
      await el.decode()
      ctx.drawImage(el, 0, 0, 64, 64)
      return Array.from(ctx.getImageData(32, 32, 1, 1).data)
    }, (await actual.body()).toString('base64'))
    assert(pixel[2] > pixel[0], '头像须使用最后选择的蓝色图片')
    console.log('头像格式和坏图、继续编辑与放弃、连续重选、缩放旋转、失败重试和回显通过')

    if (hasRoute('/tool/files')) {
      const inspector: Page = await page.context().browser()!.newPage({locale:'zh-CN'})
      try {
        await inspector.context().addCookies([{name:'Admin-Token', value:token, url:origin}])
        await api(inspector, '/system/file/sync', (): Promise<Response | null> => inspector.goto(origin + '/tool/files'))
        const main: Locator = inspector.locator('main.app-main')
        const files: JsonResult<FileResource[]> = await api<FileResource[]>(inspector,'/system/file/list',(): Promise<void>=>main.getByRole('button',{name:'业务引用',exact:true}).click())
        const avatar: FileResource | undefined = files.data.find((f: {sourceKey:string,ownerId:string}): boolean => f.sourceKey==='avatar' && f.ownerId===testUser.userId)
        assert(avatar)
        assert.equal(avatar.referenceCount,1)
        const links: JsonResult<FileReference[]> = await api<FileReference[]>(inspector,'/system/file/reference/detail',(): Promise<void> =>
          findRow(main, avatar.fileName).getByText('1 处',{exact:true}).click())
        assert.equal(links.data[0].businessId,testUser.userId)
        await api(inspector,'/system/user/detail',(): Promise<void>=>modal(inspector).locator('.reference-list button').click())
        await inspector.locator('.user-detail-dialog [role=tabpanel]:visible').getByText(tag,{exact:true}).waitFor()
        console.log('头像业务引用及关联用户详情通过')
      } finally {
        await inspector.close()
      }
    }

    await tab('基本资料').click()
    assert.equal(await input(panel, '用户昵称').inputValue(), draft)
    await api(page, '/system/user/profile/edit', (): Promise<void> => save.click(), {
      inspect: (body: JsonRow): void => assert.equal(body.version, synced.data.user.version)
    })
    assert.equal((await header.innerText()).trim(), draft)
    console.log('先写草稿再改头像，草稿保留并使用最新版本保存通过')

    await tab('修改密码').click()
    async function fill(old: string, replacement: string, confirmation: string = replacement): Promise<void> {
      await page.getByPlaceholder('请输入旧密码').fill(old)
      await page.getByPlaceholder('请输入新密码').fill(replacement)
      await page.getByPlaceholder('请确认新密码').fill(confirmation)
    }
    await fill(initial, next, initial)
    await save.click()
    await panel.locator('.el-form-item__error').first().waitFor()
    await fill('wrong-test-123', next)
    await api(page, '/system/user/profile/updatePwd', (): Promise<void> => save.click(), {fail:true})
    await fill(initial, next)
    await api(page, '/system/user/profile/updatePwd', (): Promise<void> => save.click())
    await header.click()
    await page.locator('.el-dropdown-menu:visible').getByText('退出登录').click()
    await confirmBox(page).waitFor()
    await Promise.all([page.waitForURL('**/login'), accept(page)])
    await login(page, tag, next)
    assert.equal(await img.getAttribute('src'), uploaded.data.url)
    await api(page, '/system/user/profile/detail', (): Promise<Response | null> => page.goto(origin + '/user/profile/resetPwd'))
    await fill(next, initial)
    await api(page, '/system/user/profile/updatePwd', (): Promise<void> => save.click())
    console.log('密码确认、原密码校验、修改、新密码登录与恢复通过')
  } finally {
    await admin('/system/user/remove',{userIds:[testUser.userId]})
    await admin('/logout',{})
  }
})
