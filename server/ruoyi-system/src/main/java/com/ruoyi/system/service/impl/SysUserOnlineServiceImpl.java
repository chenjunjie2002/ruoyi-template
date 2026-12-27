package com.ruoyi.system.service.impl;

import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ruoyi.common.constant.CacheConstants;
import com.ruoyi.common.core.domain.dto.SysUserOnlineListDto;
import com.ruoyi.common.core.domain.entity.SysUserOnline;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.system.mapper.SysUserOnlineMapper;
import com.ruoyi.system.service.ISysUserOnlineService;
import com.ruoyi.system.service.impl.facility.SysUserOnlineServiceImplFacility;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * 在线用户 服务层处理
 *
 * @author ruoyi
 */
@Service
public class SysUserOnlineServiceImpl extends ServiceImpl<SysUserOnlineMapper, SysUserOnline> implements ISysUserOnlineService {
    @Autowired
    private RedisCache redisCache;

    @Override
    public void invalidatePermissionsAfterCommit() {
        SpringUtils.afterCommit(() -> redisCache.setCacheObject(CacheConstants.AUTHORIZATION_VERSION, IdUtil.fastSimpleUUID()));
    }

    /**
     * 通过登录地址查询信息
     *
     * @param ipaddr 登录地址
     * @param user   用户信息
     * @return 在线用户信息
     */
    @Override
    public SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user) {
        if (StringUtils.equals(ipaddr, user.getIpaddr())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 通过用户名称查询信息
     *
     * @param userName 用户名称
     * @param user     用户信息
     * @return 在线用户信息
     */
    @Override
    public SysUserOnline selectOnlineByUserName(String userName, LoginUser user) {
        if (StringUtils.equals(userName, user.getUsername())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 通过登录地址/用户名称查询信息
     *
     * @param ipaddr   登录地址
     * @param userName 用户名称
     * @param user     用户信息
     * @return 在线用户信息
     */
    @Override
    public SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user) {
        if (StringUtils.equals(ipaddr, user.getIpaddr()) && StringUtils.equals(userName, user.getUsername())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 设置在线用户信息
     *
     * @param user 用户信息
     * @return 在线用户
     */
    @Override
    public SysUserOnline loginUserToUserOnline(LoginUser user) {
        if (StringUtils.isNull(user) || StringUtils.isNull(user.getUser())) {
            return null;
        }
        SysUserOnline sysUserOnline = new SysUserOnline();
        sysUserOnline.setTokenId(user.getToken());
        sysUserOnline.setUserName(user.getUsername());
        sysUserOnline.setIpaddr(user.getIpaddr());
        sysUserOnline.setLoginLocation(user.getLoginLocation());
        sysUserOnline.setBrowser(user.getBrowser());
        sysUserOnline.setOs(user.getOs());
        sysUserOnline.setLoginTime(user.getLoginTime());
        if (StringUtils.isNotNull(user.getUser().getDept())) {
            sysUserOnline.setDeptName(user.getUser().getDept().getDeptName());
        }
        return sysUserOnline;
    }

    @Override
    public int batchInsertOrUpdate(List<SysUserOnline> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    @Override
    public int updateBatch(List<SysUserOnline> list) {
        return baseMapper.updateBatch(list);
    }

    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUserOnline> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    @Override
    public int insertOnDuplicateUpdate(SysUserOnline record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    @Override
    public int insertOnDuplicateUpdateSelective(SysUserOnline record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    @Override
    public int insertOrUpdateWithBLOBs(SysUserOnline record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }

    @Override
    public IPage<SysUserOnline> selectOnlineSessions(SysUserOnlineListDto sysUserOnlineListDto) {
        Collection<String> keys = redisCache.keys(CacheConstants.LOGIN_TOKEN_KEY + "*");
        List<LoginUser> users = redisCache.getCacheObjects(keys);
        List<SysUserOnline> result = new ArrayList<SysUserOnline>();
        for (LoginUser user : users) {
            SysUserOnline session = loginUserToUserOnline(user);
            if (SysUserOnlineServiceImplFacility.matchesSession(session, sysUserOnlineListDto)) {
                result.add(session);
            }
        }
        // Redis 键没有固定顺序，同一毫秒登录的会话也需要稳定的分页顺序。
        result.sort(Comparator.comparing(SysUserOnline::getLoginTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(SysUserOnline::getTokenId, Comparator.nullsLast(Comparator.naturalOrder())));
        IPage<SysUserOnline> page = sysUserOnlineListDto.toPage();
        int start = (int) Math.min(page.offset(), result.size());
        int end = (int) Math.min(start + page.getSize(), result.size());
        return page.setTotal(result.size()).setRecords(result.subList(start, end));
    }

    @Override
    public void forceLogout(String tokenId) {
        redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
    }
}
