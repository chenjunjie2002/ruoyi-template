package com.ruoyi.common.utils.file;

/**
 * 媒体类型工具类
 *
 * @author ruoyi
 */
public class MimeTypeUtils {
    /** PNG 图片媒体类型。 */
    public static final String IMAGE_PNG = "image/png";

    /** 以 jpg 标记的图片媒体类型。 */
    public static final String IMAGE_JPG = "image/jpg";

    /** JPEG 图片媒体类型。 */
    public static final String IMAGE_JPEG = "image/jpeg";

    /** BMP 位图媒体类型。 */
    public static final String IMAGE_BMP = "image/bmp";

    /** GIF 图片媒体类型。 */
    public static final String IMAGE_GIF = "image/gif";

    /** 允许识别为图片的扩展名。 */
    public static final String[] IMAGE_EXTENSION = {"bmp", "gif", "jpg", "jpeg", "png"};

    /** Flash 文件扩展名。 */
    public static final String[] FLASH_EXTENSION = {"swf", "flv"};

    /** 音视频及其他媒体文件扩展名。 */
    public static final String[] MEDIA_EXTENSION = {"swf", "flv", "mp3", "wav", "wma", "wmv", "mid", "avi", "mpg",
            "asf", "rm", "rmvb"};

    /** 视频文件扩展名。 */
    public static final String[] VIDEO_EXTENSION = {"mp4", "avi", "rmvb"};

    /** 默认允许上传的文件扩展名。 */
    public static final String[] DEFAULT_ALLOWED_EXTENSION = {
            // 图片
            "bmp", "gif", "jpg", "jpeg", "png",
            // word excel powerpoint
            "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt",
            // 压缩文件
            "rar", "zip", "gz", "bz2",
            // 视频格式
            "mp4", "avi", "rmvb",
            // pdf
            "pdf"};

    /**
     * 将支持的图片媒体类型映射为文件扩展名。
     *
     * @param prefix 图片的 MIME 类型
     * @return 不含点号的扩展名，未匹配时为空字符串
     */
    public static String getExtension(String prefix) {
        switch (prefix) {
            case IMAGE_PNG:
                return "png";
            case IMAGE_JPG:
                return "jpg";
            case IMAGE_JPEG:
                return "jpeg";
            case IMAGE_BMP:
                return "bmp";
            case IMAGE_GIF:
                return "gif";
            default:
                return "";
        }
    }
}
