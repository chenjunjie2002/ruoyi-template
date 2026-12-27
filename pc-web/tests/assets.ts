/** 完成三端生产构建后，在 pc-web 下执行 node --experimental-strip-types tests/assets.ts。 */
import assert from 'node:assert/strict'
import {existsSync, readFileSync, readdirSync, statSync} from 'node:fs'
import {basename, join} from 'node:path'
import {fileURLToPath} from 'node:url'
import {RESOURCE_VERSION_FILE} from '../../shared/constants/version.ts'

/** 三端共用的静态源文件目录。 */
const assets: string = fileURLToPath(new URL('../../shared/assets/', import.meta.url))

/**
 * 按文件内容查找资源，既能识别不同的构建文件名，也能发现 static 自动复制的副本。
 *
 * @param files - 产物中的文件绝对路径
 * @param source - 原始资源内容
 * @returns 与源文件逐字节相同的所有文件
 */
function copies(files: string[], source: Buffer): string[] {
    return files.filter((file: string): boolean =>
        statSync(file).size === source.length && readFileSync(file).equals(source))
}

/**
 * 检查实际打包和引用的头像、登录静帧、字体、授权文件及浏览器版本。
 *
 * @param target - PC、H5 或微信的生产构建目标
 */
function checkAssets(target: 'pc' | 'h5' | 'mp-weixin'): void {
    const output: string = target === 'pc' ? '../dist/' : '../../mini/dist/build/prod/' + target + '/'
    const root: string = fileURLToPath(new URL(output, import.meta.url))
    const files: string[] = readdirSync(root, {recursive: true, encoding: 'utf8'})
        .map((file: string): string => join(root, file))
        .filter((file: string): boolean => statSync(file).isFile())
    const content: string = files.filter((file: string): boolean => /\.(js|css|wxss|wxml)$/.test(file))
        .map((file: string): string => readFileSync(file, 'utf8')).join('\n')
    const weixin: boolean = target === 'mp-weixin'
    for (const name of ['images/profile.jpg', 'images/platinum-orb.webp', 'fonts/JetBrainsMono.woff2']) {
        const source: Buffer = readFileSync(join(assets, name))
        const matches: string[] = copies(files, source)
        const inline: boolean = weixin && name.endsWith('.woff2')
        const unused: boolean = weixin && name.endsWith('.webp')
        assert.equal(matches.length, inline || unused ? 0 : 1, target + ' ' + name + ' 产物数量异常')
        if (matches.length) assert.ok(content.includes(basename(matches[0])), target + ' 未引用 ' + name)
        if (inline) {
            const wxss: string = readFileSync(join(root, 'app.wxss'), 'utf8')
            assert.equal(wxss.split('data:font/woff2;base64,' + source.toString('base64')).length - 1, 1)
        }
    }
    for (const name of readdirSync(join(assets, 'licenses'))) {
        const directory: string = target === 'pc' ? '' : name.endsWith('-OFL.txt') ? 'static/font' : 'static'
        const license: Buffer = readFileSync(join(assets, 'licenses', name))
        assert.deepEqual(copies(files, license), [join(root, directory, name)])
    }
    const manifest: string = join(root, RESOURCE_VERSION_FILE)
    assert.equal(existsSync(manifest), !weixin)
    if (!weixin) {
        const {version}: {version: string} = JSON.parse(readFileSync(manifest, 'utf8'))
        assert.ok(version && content.includes(version), target + ' 版本清单和脚本版本不一致')
    }
    console.log(target, '共享资源及版本清单检查通过')
}

checkAssets('pc')
checkAssets('h5')
checkAssets('mp-weixin')
