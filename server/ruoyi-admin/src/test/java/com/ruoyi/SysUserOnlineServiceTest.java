package com.ruoyi;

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

class SysUserOnlineServiceTest {
    @Test
    void changingRedisOrderDoesNotRepeatOrSkipSessionsAcrossPages() {
        var cache = mock(RedisCache.class);
        var service = new SysUserOnlineServiceImpl();
        ReflectionTestUtils.setField(service, "redisCache", cache);
        var newest = session("a", 300L);
        // 两个同毫秒登录的会话恰好跨页，必须用会话编号确定先后。
        var firstTie = session("b", 200L);
        var secondTie = session("c", 200L);
        var unknown = session("d", null);
        var keys = List.of("a", "b", "c", "d");
        when(cache.keys(anyString())).thenReturn(keys).thenReturn(keys.reversed());
        var sessions = List.of(newest, firstTie, secondTie, unknown);
        when(cache.<LoginUser>getCacheObjects(keys)).thenReturn(sessions);
        when(cache.<LoginUser>getCacheObjects(keys.reversed())).thenReturn(sessions.reversed());

        var query = new SysUserOnlineListDto();
        query.setPageSize(2);
        var page = service.selectOnlineSessions(query);
        assertThat(page.getTotal()).isEqualTo(4);
        assertThat(page.getRecords()).extracting(SysUserOnline::getTokenId).containsExactly("a", "b");
        query.setPageNum(2);
        assertThat(service.selectOnlineSessions(query).getRecords()).extracting(SysUserOnline::getTokenId)
                .containsExactly("c", "d");
    }

    private LoginUser session(String token, Long time) {
        var login = new LoginUser(new SysUser().setUserName("tester"), Set.of());
        login.setToken(token);
        login.setLoginTime(time);
        return login;
    }
}
