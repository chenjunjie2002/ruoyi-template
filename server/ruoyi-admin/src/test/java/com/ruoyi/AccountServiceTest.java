package com.ruoyi;

import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.converter.SysUserConverter;
import com.ruoyi.common.core.domain.dto.*;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.UserStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.framework.web.service.SysLoginService;
import com.ruoyi.framework.web.service.SysPermissionService;
import com.ruoyi.framework.web.service.SysRegisterService;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysMenuService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.system.service.impl.SysUserServiceImpl;
import com.ruoyi.system.service.impl.facility.SysUserServiceImplFacility;
import org.junit.jupiter.api.Test;
import org.springframework.boot.info.BuildProperties;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 离线核对用户入口、密码、个人资料、注册及权限刷新。 */
class AccountServiceTest {
    /** 版本号优先选择构建时间，开发环境回退到配置值。 */
    @Test
    void resolvesBuildVersion() {
        RuoYiConfig config = new RuoYiConfig();
        config.setVersion("local");
        BuildProperties build = mock(BuildProperties.class);
        assertThat(config.resolveVersion(null)).isEqualTo("local");
        when(build.getTime()).thenReturn(Instant.ofEpochMilli(123456789L));
        assertThat(config.resolveVersion(build)).isEqualTo("123456789");
    }

    /** 注册关闭时不访问用户服务，开启时重复账号不会写入。 */
    @Test
    void rejectsClosedRegistrationAndExistingAccount() {
        SysRegisterService service = new SysRegisterService();
        ISysConfigService config = mock(ISysConfigService.class);
        ISysUserService users = mock(ISysUserService.class);
        ReflectionTestUtils.setField(service, "configService", config);
        ReflectionTestUtils.setField(service, "userService", users);
        SysRegisterDto form = new SysRegisterDto().setUsername("example").setPassword("Demo1234");
        assertThatThrownBy(() -> service.register(form)).hasMessageContaining("没有开启注册");
        verifyNoInteractions(users);
        when(config.selectConfigByKey(UserConstants.ACCOUNT_REGISTER)).thenReturn(Boolean.TRUE.toString());
        assertThatThrownBy(() -> service.register(form)).hasMessageContaining("账号已存在");
        verify(users, never()).registerUser(any(SysUser.class));
    }

    /** 关闭验证码时不读取 Redis，开启后正确答案不区分大小写并消费验证码。 */
    @Test
    void validatesLoginCaptcha() {
        SysLoginService login = new SysLoginService();
        ISysConfigService config = mock(ISysConfigService.class);
        RedisCache redis = mock(RedisCache.class);
        ReflectionTestUtils.setField(login, "configService", config);
        ReflectionTestUtils.setField(login, "redisCache", redis);
        assertThat(login.captcha().isCaptchaEnabled()).isFalse();
        login.validateCaptcha("example", "", "");
        verifyNoInteractions(redis);
        when(config.selectCaptchaEnabled()).thenReturn(true);
        String key = CacheConstants.CAPTCHA_CODE_KEY + "code";
        when(redis.getCacheObject(key)).thenReturn("aBc");
        login.validateCaptcha("example", "AbC", "code");
        verify(redis).deleteObject(key);
    }

    /** 身份刷新剔除停用和内置角色，停用账号不可续期。 */
    @Test
    void filtersDisabledRolesDuringRefresh() {
        SysPermissionService service = new SysPermissionService();
        ISysMenuService menus = mock(ISysMenuService.class);
        ISysUserService users = mock(ISysUserService.class);
        ReflectionTestUtils.setField(service, "menuService", menus);
        ReflectionTestUtils.setField(service, "userService", users);
        SysRole active = new SysRole("2").setStatus(EnableStatus.NORMAL.getValue());
        SysUser user = new SysUser("7").setStatus(UserStatus.OK.getValue()).setSysDeptId("11").setRoles(List.of(
                new SysRole(UserConstants.ADMIN_ROLE_ID).setStatus(EnableStatus.NORMAL.getValue()),
                active, new SysRole("4").setStatus(EnableStatus.DISABLED.getValue())));
        when(users.selectUserById("7")).thenReturn(user);
        when(menus.selectRolePermissions(List.of(active))).thenReturn(Set.of("system:role:list"));
        LoginUser login = new LoginUser("7", "old", user, Set.of());
        assertThat(service.refreshPermissions(login)).isTrue();
        assertThat(login.getPermissions()).containsExactly("system:role:list");
        assertThat(login.getDeptId()).isEqualTo("11");
        assertThat(user.getRoles()).containsExactly(active);
        user.setStatus(UserStatus.DISABLE.getValue());
        assertThat(service.refreshPermissions(login)).isFalse();
    }

    /** 修改个人资料保留所属部门与版本，头像只能选择自己的对象。 */
    @Test
    void profileKeepsDepartmentAndOwnAvatar() {
        SysUser user = SysUserConverter.updateUserProfileDtoToSysUser(new UpdateUserProfileDto().setVersion(8).setNickName("示例"));
        assertThat(user.getVersion()).isEqualTo(8);
        assertThat(user.getSysDeptId()).isEqualTo(UserConstants.KEEP_DEPT_ID);
        SysUserServiceImplFacility.checkAvatar(Constants.FILE_AVATAR_PREFIX + "2/image.png", "2");
        assertThatThrownBy(() -> SysUserServiceImplFacility.checkAvatar(Constants.FILE_AVATAR_PREFIX + "22/image.png", "2"))
                .isInstanceOf(ServiceException.class);
    }

    /** 修改密码和锁屏解锁均核对当前账号，拒绝旧密码错误及重复密码。 */
    @Test
    void checksPasswordChangeAndScreenUnlock() {
        String password = "LocalOnly9";
        SysUser user = new SysUser("8").setPassword(SecurityUtils.encryptPassword(password));
        SysUserServiceImplFacility.checkPassword(new UpdatePasswordDto(password, "NewLocal9"), user.getPassword());
        assertThatThrownBy(() -> SysUserServiceImplFacility.checkPassword(new UpdatePasswordDto(password, password),
                user.getPassword())).hasMessageContaining("不能与旧密码相同");
        SysLoginService service = new SysLoginService();
        ISysUserService users = mock(ISysUserService.class);
        ReflectionTestUtils.setField(service, "userService", users);
        when(users.selectUserByUserName("tester")).thenReturn(user);
        SecurityContext previous = SecurityContextHolder.getContext();
        try {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            LoginUser login = new LoginUser(user.setUserName("tester"), Set.of());
            context.setAuthentication(new UsernamePasswordAuthenticationToken(login, null));
            SecurityContextHolder.setContext(context);
            service.unlock(new UnlockScreenDto(password));
            assertThatThrownBy(() -> service.unlock(new UnlockScreenDto("wrong"))).hasMessageContaining("密码错误");
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    /** 示例账户增删改查全部局限于当前服务的内存集合。 */
    @Test
    void exercisesSampleUserCrud() {
        SysUserServiceImpl users = new SysUserServiceImpl();
        int initial = users.listTestUsers().size();
        users.saveTestUser(new TestUserCreateDto(19, "first", "15800000000"));
        assertThat(users.listTestUsers()).hasSize(initial + 1);
        users.updateTestUser(new TestUserUpdateDto(19, "second", "15800000001"));
        assertThat(users.getTestUser(19).getUsername()).isEqualTo("second");
        users.deleteTestUser(19);
        assertThatThrownBy(() -> users.getTestUser(19)).isInstanceOf(ServiceException.class);
    }
}
