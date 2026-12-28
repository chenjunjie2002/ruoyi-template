import * as XLSX from '@e965/xlsx'
import {unzipSync, type UnzipFileInfo} from 'fflate'

// 只读首张工作表的文本，不执行公式、宏，也不向外部服务发送工作簿。
/** Excel 预览读取首个工作表的最大行数。 */
const maxRows: number = 50
/** Excel 预览展示的最大列数。 */
const maxCols: number = 20
/** 预览 XLSX 前允许的解压总字节数上限。 */
const maxArchiveBytes: number = 32 * 1024 * 1024
/** 预览 XLSX 前允许的压缩包条目数上限。 */
const maxEntries: number = 1024
self.onmessage = (event: MessageEvent<ArrayBuffer>): void => {
    try {
        const buffer: Uint8Array = new Uint8Array(event.data)
        // XLSX 为 ZIP 格式，解析前只读目录。避免高压缩比文档耗尽预览线程的内存。
        if (buffer[0] === 0x50 && buffer[1] === 0x4b) {
            let total: number = 0
            let entries: number = 0
            unzipSync(buffer, {filter(entry: UnzipFileInfo): boolean {
                total += entry.originalSize
                if (++entries > maxEntries || total > maxArchiveBytes) throw new Error()
                return false
            }})
        }
        const workbook: XLSX.WorkBook = XLSX.read(event.data, {
            type: 'array', sheets: 0, sheetRows: maxRows, cellHTML: false, cellFormula: false, bookVBA: false
        })
        const sheet: XLSX.WorkSheet = workbook.Sheets[workbook.SheetNames[0]]
        if (!sheet?.['!ref']) throw new Error()
        const range: XLSX.Range = XLSX.utils.decode_range(sheet['!ref'])
        range.e.c = Math.min(range.e.c, range.s.c + maxCols - 1)
        range.e.r = Math.min(range.e.r, range.s.r + maxRows - 1)
        const values: string[][] = XLSX.utils.sheet_to_json<string[]>(sheet, {header: 1, raw: false, range, defval: ''})
        self.postMessage({values, sheet: workbook.SheetNames[0]})
    } catch {
        self.postMessage(null)
    }
}
