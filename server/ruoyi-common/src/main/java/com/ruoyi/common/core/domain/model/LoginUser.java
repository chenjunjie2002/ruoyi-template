package com.ruoyi.common.core.domain.model;

import com.alibaba.fastjson2.annotation.JSONField;
import com.ruoyi.common.core.domain.entity.SysUser;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.FieldNameConstants;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Set;

/**
 * 登录用户身份权限
 *
 * @author ruoyi
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@FieldNameConstants
@ToString(onlyExplicitlyIncluded = true)
public class LoginUser implements UserDetails {
    /** Java 序列化版本标识 */
    private static final long serialVersionUID = 1L;

    /** 当前登录用户编号 */
    @ToString.Include
    private String userId;

    /** 登录用户所属部门编号 */
    private String deptId;

    /** 服务端登录会话的唯一标识，用于定位缓存 */
    private String token;

    /** 最近一次登录或续期的 Unix 毫秒时间戳 */
    private Long loginTime;

    /** 当前会话过期的 Unix 毫秒时间戳 */
    private Long expireTime;

    /**
     * 登录IP地址
     */
    private String ipaddr;

    /**
     * 登录地点
     */
    private String loginLocation;

    /**
     * 浏览器类型
     */
    private String browser;

    /**
     * 操作系统
     */
    private String os;

    /**
     * 权限列表
     */
    private Set<String> permissions;

    /** 本次会话已核对的权限版本。 */
    private String authorizationVersion;

    /** 用于认证和权限校验的用户资料 */
    private SysUser user;

    /**
     * 按账号资料和已授予的权限构造登录主体。
     *
     * @param user 账号资料
     * @param permissions 当前账号的权限标识集合
     */
    public LoginUser(SysUser user, Set<String> permissions) {
        this.user = user;
        this.permissions = permissions;
    }

    /**
     * 构造包含用户编号和所属部门的登录主体。
     *
     * @param userId 用户编号
     * @param deptId 所属部门编号
     * @param user 账号资料
     * @param permissions 当前账号的权限标识集合
     */
    public LoginUser(String userId, String deptId, SysUser user, Set<String> permissions) {
        this.userId = userId;
        this.deptId = deptId;
        this.user = user;
        this.permissions = permissions;
    }

    /**
     * 向认证组件提供用户的密码摘要，序列化会话时排除此属性。
     *
     * @return 用户记录中保存的密码摘要
     */
    @JSONField(serialize = false)
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    /**
     * 读取 Spring Security 用于标识当前用户的账号。
     *
     * @return 用户登录名
     */
    @Override
    public String getUsername() {
        return user.getUserName();
    }

    /**
     * 提供认证框架的账号有效期标志。
     *
     * @return 固定为 true，本类不限制账号有效期
     */
    @JSONField(serialize = false)
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * 提供认证框架的账号锁定标志。
     *
     * @return 固定为 true，登录失败次数由密码服务校验
     */
    @JSONField(serialize = false)
    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    /**
     * 提供认证框架的凭据有效期标志。
     *
     * @return 固定为 true，密码到期提醒由登录服务计算
     */
    @JSONField(serialize = false)
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 提供认证框架的账号启用标志。
     *
     * @return 固定为 true，账号状态在加载用户时校验
     */
    @JSONField(serialize = false)
    @Override
    public boolean isEnabled() {
        return true;
    }

    /**
     * 保留认证框架的权限入口，业务鉴权使用 permissions。
     *
     * @return 固定为 null，未映射 Spring Security 权限对象
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return null;
    }
}
