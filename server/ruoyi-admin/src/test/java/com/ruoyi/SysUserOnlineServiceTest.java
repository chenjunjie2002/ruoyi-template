package com.ruoyi;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.system.service.impl.SysUserOnlineServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** 验证在线会话分页不受 Redis 返回顺序变化的影响。 */
class SysUserOnlineServiceTest {
    /** 验证 Redis 返回顺序变化时跨页查询不会重复或漏掉会话。 */
    @Test
    void changingRedisOrderDoesNotRepeatOrSkipSessionsAcrossPages() {
        RedisCache cache = mock(RedisCache.class);
        SysUserOnlineServiceImpl service = new SysUserOnlineServiceImpl();
        ReflectionTestUtils.setField(service, "redisCache", cache);
        LoginUser newest = session("a", 300L);
        // 两个同毫秒登录的会话恰好跨页，必须用会话编号确定先后。
        LoginUser firstTie = session("b", 200L);
        LoginUser secondTie = session("c", 200L);
        LoginUser unknown = session("d", null);
        List<String> keys = List.of("a", "b", "c", "d");
        when(cache.keys(anyString())).thenReturn(keys).thenReturn(keys.reversed());
        List<LoginUser> sessions = List.of(newest, firstTie, secondTie, unknown);
        when(cache.<LoginUser>getCacheObjects(keys)).thenReturn(sessions);
        when(cache.<LoginUser>getCacheObjects(keys.reversed())).thenReturn(sessions.reversed());

        SysUserOnlineListDto query = new SysUserOnlineListDto();
        query.setPageSize(2);
        IPage<SysUserOnline> page = service.selectOnlineSessions(query);
        assertThat(page.getTotal()).isEqualTo(4);
        assertThat(page.getRecords()).extracting(SysUserOnline::getTokenId).containsExactly("a", "b");
        query.setPageNum(2);
        assertThat(service.selectOnlineSessions(query).getRecords()).extracting(SysUserOnline::getTokenId)
                .containsExactly("c", "d");
    }

    /**
     * 按指定令牌和登录时间构造在线会话。
     *
     * @param token 会话标识
     * @param time 登录时间戳
     * @return 用于排序和分页测试的登录信息
     */
    private LoginUser session(String token, Long time) {
        LoginUser login = new LoginUser(new SysUser().setUserName("tester"), Set.of());
        login.setToken(token);
        login.setLoginTime(time);
        return login;
    }
}
