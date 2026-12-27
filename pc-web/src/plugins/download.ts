import {saveAs} from 'file-saver'
import {download} from '@/utils/request'

export default {
    /**
     * 下载临时文件。 `POST /common/download`
     *
     * @param fileName - 临时文件名
     * @param isDelete - 下载后是否删除服务端临时文件，默认删除
     * @returns 下载响应处理完成后的任务
     */
    name(fileName: string, isDelete: boolean = true): Promise<void> {
        return download('/common/download', {fileName, delete: isDelete})
    },
    /**
     * 下载本地资源文件。 `POST /common/download/resource`
     *
     * @param resource - 本地资源路径
     * @returns 下载响应处理完成后的任务
     */
    resource(resource: string): Promise<void> {
        return download('/common/download/resource', {resource})
    },
    /**
     * 使用指定的业务接口下载压缩包。
     *
     * @param url - 压缩包接口路径
     * @param name - 保存到客户端的文件名
     * @returns 下载响应处理完成后的任务
     */
    zip(url: string, name: string): Promise<void> {
        return download(url, {}, name)
    },
    saveAs
}
