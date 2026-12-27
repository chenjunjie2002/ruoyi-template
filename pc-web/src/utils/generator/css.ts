import type {FormConfig, FormField} from './config'

/** 表单设计器各类控件生成的 CSS 片段。 */
const styles: Record<string, string> = {
    'el-rate': '.el-rate{display: inline-block; vertical-align: text-top;}',
    'el-upload': '.el-upload__tip{line-height: 1.2;}'
}

/**
 * 递归收集字段及子字段所需的样式，避免写入重复片段。
 *
 * @param cssList - 接收样式片段的数组
 * @param el - 当前字段或行容器
 */
function addCss(cssList: string[], el: FormField): void {
    const css: string | undefined = el.tag ? styles[el.tag] : undefined
    css && cssList.indexOf(css) === -1 && cssList.push(css)
    if (el.children) {
        el.children.forEach((el2: FormField): void => addCss(cssList, el2))
    }
}

/**
 * 汇总设计器表单中用到的组件样式。
 *
 * @param conf - 包含完整字段树的表单配置
 * @returns 可写入组件样式块的 CSS 文本
 */
export function makeUpCss(conf: FormConfig): string {
    const cssList: string[] = []
    conf.fields.forEach((el: FormField): void => addCss(cssList, el))
    return cssList.join('\n')
}
