package com.ruoyi;

import com.ruoyi.common.annotation.ChangeAudit;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.constant.ChangeLogConstants;
import com.ruoyi.common.core.domain.dto.SysChangeLogQueryDto;
import com.ruoyi.common.core.domain.entity.SysDictData;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.vo.ServerInfoVo;
import com.ruoyi.common.core.domain.vo.SysChangeLogVo;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.enums.ChangeAction;
import com.ruoyi.common.enums.ChangeObjectType;
import com.ruoyi.common.enums.ChangeSource;
import com.ruoyi.common.enums.NoticeStatus;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.mapper.SysLogininforMapper;
import com.ruoyi.system.mapper.SysOperLogMapper;
import com.ruoyi.system.service.impl.SysDictDataServiceImpl;
import com.ruoyi.system.service.impl.SysLogininforServiceImpl;
import com.ruoyi.system.service.impl.SysOperLogServiceImpl;
import com.ruoyi.system.service.impl.SysUserOnlineServiceImpl;
import com.ruoyi.system.service.impl.facility.SysChangeLogServiceImplFacility;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 离线核对缓存列表、日志、在线用户和服务器监控的边界。 */
class MonitoringServiceTest {
    /**
     * 字典管理修改字典数据时，入口、对象和操作各自使用对应的枚举及显示名称。
     *
     * @throws NoSuchMethodException 被审计的字典修改方法不存在
     */
    @Test
    void separatesAuditSourceFromObjectType() throws NoSuchMethodException {
        ChangeAudit audit = SysDictDataServiceImpl.class.getMethod("updateDictData", SysDictData.class)
                .getAnnotation(ChangeAudit.class);
        assertThat(audit.source()).isEqualTo(ChangeSource.DICT);
        assertThat(audit.objectType()).isEqualTo(ChangeObjectType.DATA);
        assertThat(audit.action()).isEqualTo(ChangeAction.UPDATE);
        assertThat(ChangeLogConstants.SOURCES).containsEntry(audit.source().getValue(), audit.source().getLabel());
        assertThat(ChangeLogConstants.OBJECTS).containsEntry(audit.objectType().getValue(), audit.objectType().getLabel());
        assertThat(ChangeLogConstants.ACTIONS).containsEntry(audit.action().getValue(), audit.action().getLabel());
        assertThat(ChangeLogConstants.NOTICE_STATUS).containsEntry(NoticeStatus.CLOSED.getValue(), NoticeStatus.CLOSED.getLabel());
    }

    /** 查询和清理分组只接受完整前缀，取值不得借用别的分组。 */
    @Test
    void confinesKeyOperationsToListedGroups() {
        RedisCache cache = spy(new RedisCache());
        String group = CacheConstants.SYS_DICT_KEY;
        String key = group + "color";
        doReturn(List.of(key, group + "abc")).when(cache).keys(group + "*");
        doReturn(true).when(cache).deleteObject(key);
        assertThat(cache.cacheKeys(group)).containsExactly(group + "abc", key);
        assertThatThrownBy(() -> cache.cacheKeys("*")).isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> cache.cacheValue(CacheConstants.SYS_CONFIG_KEY, key)).isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> cache.clearCacheName("*")).isInstanceOf(ServiceException.class);
        assertThatThrownBy(() -> cache.clearCacheKey(CacheConstants.AUTHORIZATION_VERSION)).isInstanceOf(ServiceException.class);
        cache.clearCacheKey(key);
        verify(cache).deleteObject(key);
        verify(cache, never()).keys("**");
    }

    /** 强退仅移除选定会话，已经过期的用户不再显示。 */
    @Test
    void forceLogoutOnlyDeletesOneSession() {
        RedisCache cache = mock(RedisCache.class);
        SysUserOnlineServiceImpl service = new SysUserOnlineServiceImpl();
        ReflectionTestUtils.setField(service, "redisCache", cache);
        service.forceLogout("abc");
        verify(cache).deleteObject(CacheConstants.LOGIN_TOKEN_KEY + "abc");
        verifyNoMoreInteractions(cache);
        assertThat(service.loginUserToUserOnline(null)).isNull();
    }

    /** 缺失采样时不除以零，正常采样返回百分比。 */
    @Test
    void serverStatisticsHandleMissingSamples() {
        ServerInfoVo.Cpu cpu = new ServerInfoVo.Cpu();
        assertThat(List.of(cpu.getSys(), cpu.getUsed(), cpu.getFree(), cpu.getWait())).containsOnly(0.0);
        assertThat(cpu.setTotal(8).setUsed(3).getUsed()).isEqualTo(37.5);
        assertThat(new ServerInfoVo.Mem().getUsage()).isZero();
        assertThat(new ServerInfoVo.Jvm().getUsage()).isZero();
        assertThat(new ServerInfoVo.Jvm().setTotal(100).setFree(10).getUsage()).isEqualTo(90);
    }

    /** 变更详情不回显密码，普通账号只能看到掩码，超出权限的类型不可查。 */
    @Test
    void changeHistoryEnforcesVisibilityAndMasking() {
        String payload = "[{\"password\":[\"old\",\"new\"]},{\"email\":[\"a\",\"b\"]}]";
        List<SysChangeLogVo.FieldChange> masked = SysChangeLogServiceImplFacility.visibleFields(ChangeObjectType.USER.getValue(), payload, false);
        assertThat(masked).hasSize(1);
        assertThat(masked.getFirst().isMasked()).isTrue();
        assertThat(masked.getFirst().getAfterValue()).isEqualTo(ChangeLogConstants.MASK);
        List<SysChangeLogVo.FieldChange> full = SysChangeLogServiceImplFacility.visibleFields(ChangeObjectType.USER.getValue(), payload, true);
        assertThat(full).hasSize(1);
        assertThat(full.getFirst().getBeforeValue()).isEqualTo("a");
        SysChangeLogQueryDto query = new SysChangeLogQueryDto().setObjectType(ChangeObjectType.ROLE.getValue());
        assertThatThrownBy(() -> SysChangeLogServiceImplFacility.checkQuery(query, Set.of(ChangeObjectType.USER.getValue())))
                .isInstanceOf(ServiceException.class);
    }

    /** 登录日志补齐登录时间，删除前按编号去重，拒绝空编号。 */
    @Test
    void validatesLoginLogDeletesAndTimestamps() {
        SysLogininforServiceImpl service = new SysLogininforServiceImpl();
        SysLogininforMapper mapper = mock(SysLogininforMapper.class);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        SysLogininfor log = new SysLogininfor();
        when(mapper.insert(log)).thenReturn(1);
        service.insertLogininfor(log);
        assertThat(log.getLoginTime()).isNotNull();
        service.deleteLogininforByIds(new String[]{"3", "2", "3"});
        verify(mapper).deleteByIds(List.of("2", "3"));
        assertThatThrownBy(() -> service.deleteLogininforByIds(new String[]{"3", " "})).isInstanceOf(ServiceException.class);
    }

    /** 操作日志重复投递不覆盖原记录，空编号集合不清空日志。 */
    @Test
    void repeatedOperationLogKeepsOriginalRecord() {
        SysOperLogServiceImpl service = new SysOperLogServiceImpl();
        SysOperLogMapper mapper = mock(SysOperLogMapper.class);
        ReflectionTestUtils.setField(service, "baseMapper", mapper);
        SysOperLog log = new SysOperLog().setId("77");
        when(mapper.insert(log)).thenThrow(new DuplicateKeyException("id"));
        service.insertOperlog(log);
        assertThat(service.deleteOperLogByIds(new String[0])).isZero();
        verify(mapper).insert(log);
        verifyNoMoreInteractions(mapper);
    }
}
