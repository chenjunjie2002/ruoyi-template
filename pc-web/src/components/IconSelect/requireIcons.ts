const icons: string[] = []
const modules: Record<string, () => Promise<{default: string}>> = import.meta.glob<{default: string}>('./../../assets/icons/svg/*.svg')
for (const path in modules) {
    const p: string = path.split('assets/icons/svg/')[1].split('.svg')[0]
    icons.push(p)
}

export default icons
