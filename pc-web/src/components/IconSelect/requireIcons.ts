/** PC 端图标选择器可用的本地图标名称。 */
const icons: string[] = []
/** 图标目录中的本地 SVG 资源及对应的动态加载函数。 */
const modules: Record<string, () => Promise<{default: string}>> = import.meta.glob<{default: string}>('./../../assets/icons/svg/*.svg')
for (const path in modules) {
    const p: string = path.split('assets/icons/svg/')[1].split('.svg')[0]
    icons.push(p)
}

export default icons
