import type {FormConfig, FormField} from './config'

const styles: Record<string, string> = {
    'el-rate': '.el-rate{display: inline-block; vertical-align: text-top;}',
    'el-upload': '.el-upload__tip{line-height: 1.2;}'
}

function addCss(cssList: string[], el: FormField): void {
    const css: string | undefined = el.tag ? styles[el.tag] : undefined
    css && cssList.indexOf(css) === -1 && cssList.push(css)
    if (el.children) {
        el.children.forEach((el2: FormField): void => addCss(cssList, el2))
    }
}

export function makeUpCss(conf: FormConfig): string {
    const cssList: string[] = []
    conf.fields.forEach((el: FormField): void => addCss(cssList, el))
    return cssList.join('\n')
}
