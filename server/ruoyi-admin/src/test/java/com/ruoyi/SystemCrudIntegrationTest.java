package com.ruoyi;

import com.alibaba.excel.EasyExcel;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.dto.SysOperLogExportDto;
import com.ruoyi.common.core.domain.entity.SysConfig;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.entity.SysNotice;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.core.domain.entity.SysPost;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.core.domain.pojo.SysConfigQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysLogininforQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysNoticeReadQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysOperLogExportPojo;
import com.ruoyi.common.core.domain.pojo.SysOperLogQueryPojo;
import com.ruoyi.common.core.domain.pojo.SysPostQueryPojo;
import com.ruoyi.common.core.domain.vo.SysNoticeReadUserVo;
import com.ruoyi.common.enums.EnableStatus;
import com.ruoyi.common.enums.LoginStatus;
import com.ruoyi.common.enums.NoticeStatus;
import com.ruoyi.common.enums.NoticeType;
import com.ruoyi.common.enums.YesNo;
import com.ruoyi.system.service.ISysConfigService;
import com.ruoyi.system.service.ISysLogininforService;
import com.ruoyi.system.service.ISysNoticeReadService;
import com.ruoyi.system.service.ISysNoticeService;
import com.ruoyi.system.service.ISysOperLogService;
import com.ruoyi.system.service.ISysPostService;
import com.ruoyi.system.service.ISysUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** 只在显式指定的本机隔离环境运行，每条用例结束后回滚。 */
@EnabledIfEnvironmentVariable(named = "RUOYI_ENGINEERING_IT", matches = "isolated")
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_DRUID_MASTER_URL", matches = "jdbc:mysql://127[.]0[.]0[.]1:(?!3306/)[0-9]+/.*")
@EnabledIfEnvironmentVariable(named = "SPRING_DATA_REDIS_HOST", matches = "127[.]0[.]0[.]1")
@SpringBootTest(classes = RuoYiApplication.class, properties = "xxl.job.enabled=false")
@Transactional
class SystemCrudIntegrationTest {
    /** 获取模拟登录用户的服务。 */
    @Autowired private ISysUserService users;
    /** 系统参数维护服务。 */
    @Autowired private ISysConfigService configs;
    /** 岗位维护服务。 */
    @Autowired private ISysPostService posts;
    /** 通知公告维护服务。 */
    @Autowired private ISysNoticeService notices;
    /** 公告阅读记录服务。 */
    @Autowired private ISysNoticeReadService reads;
    /** 登录日志查询与清理服务。 */
    @Autowired private ISysLogininforService logins;
    /** 操作日志查询与清理服务。 */
    @Autowired private ISysOperLogService operations;

    /** 为系统管理测试建立登录上下文。 */
    @BeforeEach
    void login() {
        SysUser admin = users.selectUserById(UserConstants.ADMIN_USER_ID);
        LoginUser viewer = new LoginUser(admin.getId(), admin.getSysDeptId(), admin, Set.of(Constants.ALL_PERMISSION));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(viewer, null, List.of()));
    }

    /** 清理当前测试线程绑定的用户。 */
    @AfterEach
    void clearUser() {
        SecurityContextHolder.clearContext();
    }

    /** 验证已删除的配置键与岗位编码可重新使用。 */
    @Test
    void deletedConfigKeysAndPostCodesCanBeReused() {
        for (int i = 0; i < 2; i++) {
            SysConfig config = new SysConfig().setConfigName("回归参数").setConfigKey("test.reuse")
                    .setConfigValue("test").setConfigType(YesNo.NO.getValue());
            configs.insertConfig(config);
            SysConfigQueryPojo query = new SysConfigQueryPojo().setConfigKey(config.getConfigKey());
            assertThat(configs.selectConfigList(query, new Page<SysConfig>(1, 10)).getTotal()).isOne();
            configs.deleteConfigByIds(new String[]{config.getId()});
            assertThat(configs.selectConfigList(query)).isEmpty();

            SysPost post = new SysPost().setPostCode("it_post").setPostName("回归岗位")
                    .setPostSort(1).setStatus(EnableStatus.NORMAL.getValue());
            posts.insertPost(post);
            SysPostQueryPojo filter = new SysPostQueryPojo().setPostCode(post.getPostCode());
            assertThat(posts.selectPostList(filter, new Page<SysPost>(1, 10)).getTotal()).isOne();
            assertThat(posts.deletePostByIds(new String[]{post.getId()})).isOne();
            assertThat(posts.selectPostList(filter)).isEmpty();
        }
    }

    /** 验证重复阅读不会产生多条记录，删除通知时同步处理阅读状态。 */
    @Test
    void repeatedReadsAreIdempotentAndFollowNoticeDeletion() {
        String userId = UserConstants.ADMIN_USER_ID;
        int unread = reads.selectUnreadCount(userId);
        SysNotice notice = new SysNotice().setNoticeTitle("回归公告").setNoticeType(NoticeType.ANNOUNCEMENT.getValue())
                .setNoticeContent("<p>隔离环境📣</p>").setStatus(NoticeStatus.NORMAL.getValue());
        notices.insertNotice(notice);
        String id = notice.getId();
        assertThat(notices.selectNoticeById(id).getNoticeContent()).isEqualTo(notice.getNoticeContent());
        assertThat(reads.selectUnreadCount(userId)).isEqualTo(unread + 1);
        reads.markRead(id, userId);
        reads.markReadBatch(userId, new String[]{id, id});
        SysNoticeReadQueryPojo query = new SysNoticeReadQueryPojo().setNoticeId(id).setFilterUserId(userId);
        IPage<SysNoticeReadUserVo> readers = reads.selectReadUsersByNoticeId(query, new Page<SysNoticeReadUserVo>(1, 10));
        assertThat(readers.getTotal()).isOne();
        String readId = readers.getRecords().getFirst().getReadId();
        assertThat(reads.getById(readId).getVersion()).isZero();
        assertThat(reads.selectUnreadCount(userId)).isEqualTo(unread);
        notices.deleteNoticeByIds(new String[]{id});
        assertThat(notices.selectNoticeById(id)).isNull();
        assertThat(reads.getById(readId)).isNull();
    }

    /**
     * 验证日志导出顺序与查询一致，并限制只能移除可清理的日志。
     *
     * @throws IOException 读取导出的日志工作簿失败时
     */
    @Test
    void logExportsRespectSortOrderAndOnlyClearableRowsCanBeRemoved() throws IOException {
        SysLogininfor login = new SysLogininfor().setUserName("log_it").setStatus(LoginStatus.SUCCESS.getValue());
        logins.insertLogininfor(login);
        SysLogininforQueryPojo filter = new SysLogininforQueryPojo().setFilterInfoId(login.getId()).setStatus(LoginStatus.SUCCESS.getValue());
        assertThat(logins.selectLogininforList(filter, new Page<SysLogininfor>(1, 10)).getTotal()).isOne();
        assertThat(logins.deleteLogininforByIds(new String[]{login.getId()})).isOne();
        assertThat(logins.selectLogininforList(filter)).isEmpty();

        SysOperLog fast = new SysOperLog().setTraceId("trace_it").setCostTime(1L).setClearable(false);
        SysOperLog slow = new SysOperLog().setTraceId(fast.getTraceId()).setCostTime(10L).setClearable(true);
        operations.insertOperlog(fast);
        operations.insertOperlog(slow);
        SysOperLogQueryPojo query = new SysOperLogQueryPojo().setTraceId(fast.getTraceId()).setBusinessTypes(new Integer[0])
                .setOrderByColumn(SysOperLog.Fields.costTime).setIsAsc("ascending");
        assertThat(operations.selectOperLogList(query, new Page<SysOperLog>(1, 10)).getRecords())
                .extracting(SysOperLog::getId).containsExactly(fast.getId(), slow.getId());
        MockHttpServletResponse response = new MockHttpServletResponse();
        operations.exportOperLogs(response, new SysOperLogExportDto().setTraceId(query.getTraceId())
                .setOrderByColumn(query.getOrderByColumn()).setIsAsc(query.getIsAsc()));
        List<SysOperLogExportPojo> rows = EasyExcel.read(new ByteArrayInputStream(response.getContentAsByteArray()))
                .head(SysOperLogExportPojo.class).sheet().doReadSync();
        assertThat(rows).extracting(SysOperLogExportPojo::getOperId).containsExactly(fast.getId(), slow.getId());
        assertThat(operations.deleteOperLogByIds(new String[]{fast.getId(), slow.getId()})).isOne();
        assertThat(operations.selectTrace(fast.getTraceId())).extracting(SysOperLog::getId).containsExactly(fast.getId());
    }
}
