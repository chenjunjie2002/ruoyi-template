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
 * 查询在线会话，处理强制退出和权限缓存失效。
 *
 * @author ruoyi
 */
@Service
public class SysUserOnlineServiceImpl extends ServiceImpl<SysUserOnlineMapper, SysUserOnline> implements ISysUserOnlineService {
    @Autowired
    private RedisCache redisCache;

    /** 事务提交后更新缓存中的全局授权版本，使旧会话权限失效。 */
    @Override
    public void invalidatePermissionsAfterCommit() {
        SpringUtils.afterCommit(() -> redisCache.setCacheObject(CacheConstants.AUTHORIZATION_VERSION, IdUtil.fastSimpleUUID()));
    }

    /**
     * 按登录 IP 精确匹配单个会话并提取在线用户信息。
     *
     * @param ipaddr 目标登录 IP
     * @param user 待匹配的登录会话
     * @return 匹配的在线用户，不匹配时返回 null
     */
    @Override
    public SysUserOnline selectOnlineByIpaddr(String ipaddr, LoginUser user) {
        if (StringUtils.equals(ipaddr, user.getIpaddr())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 按用户名精确匹配单个会话并提取在线用户信息。
     *
     * @param userName 目标登录用户名
     * @param user 待匹配的登录会话
     * @return 匹配的在线用户，不匹配时返回 null
     */
    @Override
    public SysUserOnline selectOnlineByUserName(String userName, LoginUser user) {
        if (StringUtils.equals(userName, user.getUsername())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 同时匹配登录 IP 和用户名后提取在线用户信息。
     *
     * @param ipaddr 目标登录 IP
     * @param userName 目标登录用户名
     * @param user 待匹配的登录会话
     * @return 匹配的在线用户，任一条件不匹配时返回 null
     */
    @Override
    public SysUserOnline selectOnlineByInfo(String ipaddr, String userName, LoginUser user) {
        if (StringUtils.equals(ipaddr, user.getIpaddr()) && StringUtils.equals(userName, user.getUsername())) {
            return loginUserToUserOnline(user);
        }
        return null;
    }

    /**
     * 提取会话标识、用户、终端、部门及登录信息。
     *
     * @param user 登录会话
     * @return 在线用户信息，会话或用户为空时返回 null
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

    /**
     * 批量插入在线会话，遇到重复键时更新已存在的记录。
     *
     * @param list 非空的在线会话列表
     * @return 数据库返回的受影响行数，可能与输入条数不同
     */
    @Override
    public int batchInsertOrUpdate(List<SysUserOnline> list) {
        return baseMapper.batchInsertOrUpdate(list);
    }

    /**
     * 按主键批量物理删除在线会话，调用前须确认允许移除原始记录。
     *
     * @param list 待删除的在线会话主键列表，不能为空
     * @return 实际删除的记录数
     */
    @Override
    public int deleteByPrimaryKeyIn(List<String> list) {
        return baseMapper.deleteByPrimaryKeyIn(list);
    }

    /**
     * 按主键批量更新在线会话，映射列的空值也会参与写入。
     *
     * @param list 包含主键和目标字段值的非空列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int updateBatch(List<SysUserOnline> list) {
        return baseMapper.updateBatch(list);
    }

    /**
     * 批量新增在线会话，空值字段使用数据库列的默认值。
     *
     * @param list 非空的在线会话列表
     * @return 数据库返回的受影响行数
     */
    @Override
    public int batchInsertSelectiveUseDefaultForNull(List<SysUserOnline> list) {
        return baseMapper.batchInsertSelectiveUseDefaultForNull(list);
    }

    /**
     * 插入在线会话，遇到重复键时更新已存在的记录。本方法不写入会话数据。
     *
     * @param record 待写入的在线会话
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdate(SysUserOnline record) {
        return baseMapper.insertOnDuplicateUpdate(record);
    }

    /**
     * 仅使用有值的字段插入在线会话，遇到重复键时更新相应字段。
     *
     * @param record 待写入的在线会话，省略空字段可保留已有值
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOnDuplicateUpdateSelective(SysUserOnline record) {
        return baseMapper.insertOnDuplicateUpdateSelective(record);
    }

    /**
     * 插入包含会话数据的在线会话，遇到重复键时更新已存在的记录。
     *
     * @param record 包含长字段的在线会话
     * @return 数据库返回的受影响行数
     */
    @Override
    public int insertOrUpdateWithBLOBs(SysUserOnline record) {
        return baseMapper.insertOrUpdateWithBLOBs(record);
    }

    /**
     * 从登录缓存中筛选在线会话，按登录时间倒序、会话编号升序稳定分页。
     *
     * @param sysUserOnlineListDto 在线会话筛选条件和分页参数
     * @return 符合条件的在线用户分页结果
     */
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

    /**
     * 移除指定会话的登录缓存，使该会话退出登录。
     *
     * @param tokenId 待退出的会话编号
     */
    @Override
    public void forceLogout(String tokenId) {
        redisCache.deleteObject(CacheConstants.LOGIN_TOKEN_KEY + tokenId);
    }
}
