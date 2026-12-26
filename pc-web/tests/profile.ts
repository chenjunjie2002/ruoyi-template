/** 运行方式和环境变量见 system/support.ts。只使用本次创建的临时账号修改资料和密码。 */
import assert from 'node:assert/strict'
import {randomBytes} from 'node:crypto'
import {accept, action, api, confirmBox, findRow, hasRoute, input, login, modal, run, tag} from './system/support.ts'

await run(async page => {
    const origin = new URL(page.url()).origin
    const token = (await page.context().cookies(origin)).find(c => c.name === 'Admin-Token')?.value
    assert.ok(token)
    const apiRoot = await page.evaluate(() => performance.getEntriesByType('resource')
        .map(e => e.name).find(s => s.endsWith('/getInfo'))?.replace(/\/getInfo$/, ''))
    assert.ok(apiRoot)

    async function admin(path: string, data: object) {
        const response = await page.request.post(apiRoot + path, {data, headers: {Authorization: 'Bearer ' + token}})
        const result = await response.json()
        assert.equal(result.code, 200, path + ' ' + result.msg)
        return result.data
    }

    const initial = 'Test' + randomBytes(5).toString('hex') + '2'
    const next = initial + 'A'
    await admin('/system/user/add', {
        userName: tag, nickName: tag, password: initial, status: '0',
        deptId: '105', roleIds: ['2'], postIds: ['1']
    })
    const [testUser] = await admin('/system/user/list', {userName: tag})
    assert.equal(testUser.userName, tag)
    const header = page.locator('.avatar-wrapper')
    const tab = (name: string) => page.getByRole('tab', {name, exact: true})
    const panel = page.locator('.profile-tabs [role=tabpanel]:visible')
    const save = action(panel, 'save')
    try {
        if (hasRoute('/system/post')) {
            await page.evaluate(() => localStorage.setItem('layout-setting', JSON.stringify({tagsViewPersist: true})))
            await api(page, '/system/post/list', () => page.goto(origin + '/system/post'))
            await page.locator('.tags-view-item[data-path="/system/post"]').waitFor()
        }
        await page.context().clearCookies()
        await login(page, tag, initial)
        await page.getByRole('dialog', {name: '安全提示'}).getByText('取消').click()
        assert.equal(await page.locator('.tags-view-item[data-path="/system/post"]').count(), 0, '其他账号不能继承管理员页签')
        await header.click()
        const profile = await api(page, '/system/user/profile/detail', () =>
            page.locator('.el-dropdown-menu:visible').getByText('个人中心').click())
        assert.equal(profile.data.user.userName, tag)
        await input(panel, '用户昵称').fill('')
        await save.click()
        await panel.locator('.el-form-item__error').first().waitFor()
        const nick = '昵称' + tag
        const mail = tag + '@example.test'
        await input(panel, '用户昵称').fill(nick)
        await input(panel, '手机号码').fill('139' + Date.now().toString().slice(-8))
        await input(panel, '邮箱').fill(mail)
        await panel.getByText('女', {exact: true}).click()
        await api(page, '/system/user/profile/edit', () => save.click())
        await tab('个人信息').click()
        assert((await panel.innerText()).includes(mail))
        assert.equal((await header.innerText()).trim(), nick, '导航栏昵称应立即更新')
        const loaded = await api(page, '/system/user/profile/detail', () => page.reload())
        await page.getByRole('dialog', {name: '安全提示'}).getByText('取消').click()
        assert.equal(loaded.data.user.email, mail)
        assert.equal(loaded.data.user.sex, '1')
        console.log('个人资料校验、保存、重新载入通过')

        await tab('个人信息').click()
        await page.getByAltText('点击上传头像').click()
        const dialog = modal(page)
        const png = await page.evaluate(() => {
            const canvas = document.createElement('canvas')
            canvas.width = canvas.height = 192
            const draw = canvas.getContext('2d')!
            draw.fillStyle = '#42669c'
            draw.fillRect(0, 0, 192, 192)
            draw.fillStyle = '#fff'
            draw.fillRect(24, 24, 80, 40)
            return canvas.toDataURL().split(',')[1]
        })
        await dialog.locator('input[type=file]').setInputFiles({
            name: 'profile.png',
            mimeType: 'image/png',
            buffer: Buffer.from(png, 'base64')
        })
        await dialog.getByLabel('放大', {exact: true}).click()
        await dialog.getByLabel('缩小', {exact: true}).click()
        await dialog.getByLabel('向左旋转', {exact: true}).click()
        await dialog.getByLabel('向右旋转', {exact: true}).click()
        const uploaded = await api(page, '/system/user/profile/avatar', () => action(dialog, 'confirm').click())
        assert.ok(uploaded.data.url)
        await dialog.waitFor({state: 'hidden'})
        const img = header.locator('img')
        await page.waitForFunction(url => {
            const el = document.querySelector<HTMLImageElement>('.user-avatar')
            return !!el && el.src === url && el.naturalWidth > 0
        }, uploaded.data.url)
        assert.equal(await img.getAttribute('src'), uploaded.data.url)
        console.log('头像裁剪、缩放旋转、保存和回显通过')

        if (hasRoute('/tool/files')) {
            const inspector = await page.context().browser()!.newPage({locale: 'zh-CN'})
            try {
                await inspector.context().addCookies([{name: 'Admin-Token', value: token, url: origin}])
                await api(inspector, '/system/file/sync', () => inspector.goto(origin + '/tool/files'))
                const main = inspector.locator('main.app-main')
                const files = await api(inspector, '/system/file/list', () => main.getByRole('button', {
                    name: '业务引用',
                    exact: true
                }).click())
                const avatar = files.data.find((f: {
                    sourceKey: string,
                    ownerId: string
                }) => f.sourceKey === 'avatar' && f.ownerId === testUser.userId)
                assert.equal(avatar.referenceCount, 1)
                const links = await api(inspector, '/system/file/reference/detail', () =>
                    findRow(main, avatar.fileName).getByText('1 处', {exact: true}).click())
                assert.equal(links.data[0].businessId, testUser.userId)
                await api(inspector, '/system/user/detail', () => modal(inspector).locator('.reference-list button').click())
                await inspector.locator('.user-detail-dialog [role=tabpanel]:visible').getByText(tag, {exact: true}).waitFor()
                console.log('头像业务引用及关联用户详情通过')
            } finally {
                await inspector.close()
            }
        }

        await tab('修改密码').click()

        async function fill(old: string, replacement: string, confirmation = replacement) {
            await page.getByPlaceholder('请输入旧密码').fill(old)
            await page.getByPlaceholder('请输入新密码').fill(replacement)
            await page.getByPlaceholder('请确认新密码').fill(confirmation)
        }

        await fill(initial, next, initial)
        await save.click()
        await panel.locator('.el-form-item__error').first().waitFor()
        await fill('wrong-test-123', next)
        await api(page, '/system/user/profile/updatePwd', () => save.click(), {fail: true})
        await fill(initial, next)
        await api(page, '/system/user/profile/updatePwd', () => save.click())
        await header.click()
        await page.locator('.el-dropdown-menu:visible').getByText('退出登录').click()
        await confirmBox(page).waitFor()
        await Promise.all([page.waitForURL('**/login'), accept(page)])
        await login(page, tag, next)
        assert.equal(await img.getAttribute('src'), uploaded.data.url)
        await api(page, '/system/user/profile/detail', () => page.goto(origin + '/user/profile/resetPwd'))
        await fill(next, initial)
        await api(page, '/system/user/profile/updatePwd', () => save.click())
        console.log('密码确认、原密码校验、修改、新密码登录与恢复通过')
    } finally {
        await admin('/system/user/remove', {userIds: [testUser.userId]})
        await admin('/logout', {})
    }
})
