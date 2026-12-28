package com.ruoyi.common.core.domain.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;
import lombok.experimental.FieldNameConstants;

/**
 * 路由显示信息
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Accessors(chain = true)
@FieldNameConstants
public class MetaVo {
    /**
     * 侧边栏和面包屑中的标题
     *
     * @required
     * @NotNull
     */
    private String title;

    /**
     * 菜单图标标识
     *
     * @required
     * @Nullable
     */
    private String icon;

    /**
     * 为 true 时禁用页面缓存
     *
     * @required
     * @NotNull
     */
    private boolean noCache;

    /**
     * 内链访问地址，以 http:// 或 https:// 开头
     *
     * @required
     * @Nullable
     */
    private String link;

    /**
     * 创建指定标题和图标的路由显示信息。
     *
     * @param title 侧边栏和面包屑中的标题
     * @param icon 菜单图标标识
     */
    public MetaVo(String title, String icon) {
        this.title = title;
        this.icon = icon;
    }

    /**
     * 创建指定缓存策略的路由显示信息。
     *
     * @param title 侧边栏和面包屑中的标题
     * @param icon 菜单图标标识
     * @param noCache 是否禁用页面缓存
     */
    public MetaVo(String title, String icon, boolean noCache) {
        this.title = title;
        this.icon = icon;
        this.noCache = noCache;
    }

    /**
     * 创建指定内链地址的路由显示信息。
     *
     * @param title 侧边栏和面包屑中的标题
     * @param icon 菜单图标标识
     * @param link 内链访问地址
     */
    public MetaVo(String title, String icon, String link) {
        this.title = title;
        this.icon = icon;
        this.link = link;
    }
}
