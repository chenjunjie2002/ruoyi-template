import autoImport from 'unplugin-auto-import/vite'

export default function createAutoImport(): ReturnType<typeof autoImport> {
    return autoImport({
        imports: [
            'vue',
            'vue-router',
            'pinia',
            {
                '@/utils/dict': ['useDict'],
                '@/utils/ruoyi': ['selectDictLabel']
            }
        ],
        dts: true
    })
}

