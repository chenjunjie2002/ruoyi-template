package com.ruoyi.common.utils.file;

import com.alibaba.excel.EasyExcel;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.utils.StringUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ArrayUtils;

import java.io.*;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 文件处理工具类
 *
 * @author ruoyi
 */
public class FileUtils {
    /** 检查文件名允许字符的正则表达式。 */
    public static String FILENAME_PATTERN = "[a-zA-Z0-9_\\-\\|\\.\\u4e00-\\u9fa5]+";

    /**
     * 按行类型声明的列将 Excel 写入下载响应，空列表可生成导入模板。
     *
     * @param <T> Excel 数据行的模型类型
     * @param response 接收 XLSX 内容的响应
     * @param title 工作表名称和下载文件名主体
     * @param rowType 声明导出列的类型
     * @param rows 待写入的数据行
     * @throws IOException 写入导出文件或响应输出流失败时
     */
    public static <T> void writeExcel(HttpServletResponse response, String title, Class<T> rowType, List<T> rows)
            throws IOException {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        setAttachmentResponseHeader(response, title + ".xlsx");
        EasyExcel.write(response.getOutputStream(), rowType)
                .autoCloseStream(false).sheet(title).doWrite(rows);
    }

    /**
     * 将本地文件写入输出流，结束时关闭输入和输出流。
     *
     * @param filePath 本地文件路径
     * @param os 接收文件字节的输出流
     * @throws IOException 读取本地文件或写入输出流失败时
     */
    public static void writeBytes(String filePath, OutputStream os) throws IOException {
        FileInputStream fis = null;
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                throw new FileNotFoundException(filePath);
            }
            fis = new FileInputStream(file);
            byte[] b = new byte[1024];
            int length;
            while ((length = fis.read(b)) > 0) {
                os.write(b, 0, length);
            }
        } catch (IOException e) {
            throw e;
        } finally {
            IOUtils.close(os);
            IOUtils.close(fis);
        }
    }

    /**
     * 移除路径中的请求前缀片段
     *
     * @param filePath 文件路径
     * @return 移除后的文件路径
     */
    public static String stripPrefix(String filePath) {
        return StringUtils.substringAfter(filePath, Constants.RESOURCE_PREFIX);
    }

    /**
     * 删除指定路径上的普通文件。
     *
     * @param filePath 待删除的本地文件路径
     * @return 文件存在且删除成功时为 true
     */
    public static boolean deleteFile(String filePath) {
        boolean flag = false;
        File file = new File(filePath);
        // 路径为文件且不为空则进行删除
        if (file.isFile() && file.exists()) {
            flag = file.delete();
        }
        return flag;
    }

    /**
     * 按文件名字符规则检查输入。
     *
     * @param filename 待检查的文件名
     * @return 全部字符符合规则时为 true
     */
    public static boolean isValidFilename(String filename) {
        return filename.matches(FILENAME_PATTERN);
    }

    /**
     * 检查下载路径是否包含连续两点，并验证扩展名。
     *
     * @param resource 待下载的文件名或路径
     * @return 路径通过检查且扩展名受支持时为 true
     */
    public static boolean checkAllowDownload(String resource) {
        // 禁止目录上跳级别
        if (StringUtils.contains(resource, "..")) {
            return false;
        }

        // 检查允许下载的文件规则
        return ArrayUtils.contains(MimeTypeUtils.DEFAULT_ALLOWED_EXTENSION, FileTypeUtils.getFileType(resource));
    }

    /**
     * 根据浏览器类型编码下载文件名。
     *
     * @param request 提供 User-Agent 的请求
     * @param fileName 原始文件名
     * @return 适用于响应头的文件名
     * @throws UnsupportedEncodingException 当前环境不支持文件名编码所需的字符集时
     */
    public static String setFileDownloadHeader(HttpServletRequest request, String fileName) throws UnsupportedEncodingException {
        final String agent = request.getHeader("USER-AGENT");
        String filename = fileName;
        if (agent.contains("MSIE")) {
            // IE浏览器
            filename = URLEncoder.encode(filename, "utf-8");
            filename = filename.replace("+", " ");
        } else if (agent.contains("Firefox")) {
            // 火狐浏览器
            filename = new String(fileName.getBytes(), "ISO8859-1");
        } else if (agent.contains("Chrome")) {
            // google浏览器
            filename = URLEncoder.encode(filename, "utf-8");
        } else {
            // 其它浏览器
            filename = URLEncoder.encode(filename, "utf-8");
        }
        return filename;
    }

    /**
     * 设置附件下载响应头，并允许跨域客户端读取文件名。
     *
     * @param response 文件下载响应
     * @param realFileName 包含扩展名的原始文件名
     * @throws UnsupportedEncodingException 当前环境不支持文件名编码所需的字符集时
     */
    public static void setAttachmentResponseHeader(HttpServletResponse response, String realFileName) throws UnsupportedEncodingException {
        String percentEncodedFileName = percentEncode(realFileName);

        StringBuilder contentDispositionValue = new StringBuilder();
        contentDispositionValue.append("attachment; filename=")
                .append(percentEncodedFileName)
                .append(";")
                .append("filename*=")
                .append("utf-8''")
                .append(percentEncodedFileName);

        response.addHeader("Access-Control-Expose-Headers", "Content-Disposition,download-filename");
        response.setHeader("Content-disposition", contentDispositionValue.toString());
        response.setHeader("download-filename", percentEncodedFileName);
    }

    /**
     * 使用 UTF-8 做百分号编码，将空格表示为 %20。
     *
     * @param s 待编码的文本
     * @return 编码后的文本
     * @throws UnsupportedEncodingException 当前环境不支持文件名编码所需的字符集时
     */
    public static String percentEncode(String s) throws UnsupportedEncodingException {
        String encode = URLEncoder.encode(s, StandardCharsets.UTF_8.toString());
        return encode.replaceAll("\\+", "%20");
    }

    /**
     * 移除 Unix 或 Windows 路径中的目录部分。
     *
     * @param fileName 文件路径
     * @return 含扩展名的文件名，输入为 null 时返回 null
     */
    public static String getName(String fileName) {
        if (fileName == null) {
            return null;
        }
        int lastUnixPos = fileName.lastIndexOf('/');
        int lastWindowsPos = fileName.lastIndexOf('\\');
        int index = Math.max(lastUnixPos, lastWindowsPos);
        return fileName.substring(index + 1);
    }

    /**
     * 移除路径中的目录及最后一个文件扩展名。
     *
     * @param fileName 文件路径
     * @return 不含扩展名的文件名，输入为 null 时返回 null
     */
    public static String getNameNotSuffix(String fileName) {
        if (fileName == null) {
            return null;
        }
        String baseName = FilenameUtils.getBaseName(fileName);
        return baseName;
    }
}
