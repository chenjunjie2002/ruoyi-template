package com.ruoyi.framework.manager.factory;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.utils.LogUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.UserAgentUtils;
import com.ruoyi.common.utils.ip.AddressUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.framework.config.properties.OperLogProperties;
import com.ruoyi.system.service.ISysLogininforService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.log4j.Log4j2;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.TimerTask;
import java.util.concurrent.ExecutorService;

/**
 * 异步工厂（产生任务用）
 *
 * @author ruoyi
 */
@Component
@Log4j2
public class AsyncFactory {
    private static final Logger sys_user_logger = LoggerFactory.getLogger("sys-user");

    /**
     * 记录登录信息
     *
     * @param username 用户名
     * @param status   状态
     * @param message  消息
     * @param args     列表
     * @return 任务task
     */
    public static TimerTask recordLogininfor(final String username, final String status, final String message,
                                             final Object... args) {
        final String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        final String ip = IpUtils.getIpAddr();
        return new TimerTask() {
            @Override
            public void run() {
                String address = AddressUtils.getRealAddressByIP(ip);
                StringBuilder s = new StringBuilder();
                s.append(LogUtils.getBlock(ip));
                s.append(address);
                s.append(LogUtils.getBlock(username));
                s.append(LogUtils.getBlock(status));
                s.append(LogUtils.getBlock(message));
                // 打印信息到日志
                sys_user_logger.info(s.toString(), args);
                // 获取客户端操作系统
                String os = UserAgentUtils.getOperatingSystem(userAgent);
                // 获取客户端浏览器
                String browser = UserAgentUtils.getBrowser(userAgent);
                // 封装对象
                SysLogininfor logininfor = new SysLogininfor();
                logininfor.setUserName(username);
                logininfor.setIpaddr(ip);
                logininfor.setLoginLocation(address);
                logininfor.setBrowser(browser);
                logininfor.setOs(os);
                logininfor.setMsg(message);
                // 日志状态
                if (StringUtils.equalsAny(status, Constants.LOGIN_SUCCESS, Constants.LOGOUT, Constants.REGISTER)) {
                    logininfor.setStatus(Constants.SUCCESS);
                } else if (Constants.LOGIN_FAIL.equals(status)) {
                    logininfor.setStatus(Constants.FAIL);
                }
                // 插入数据
                SpringUtils.getBean(ISysLogininforService.class).insertLogininfor(logininfor);
            }
        };
    }

    private final ExecutorService executor;
    private final ISysOperLogService logs;
    private final OperLogProperties properties;
    private final ObjectMapper json;
    private DefaultMQProducer producer;
    private DefaultMQPushConsumer consumer;

    public AsyncFactory(@Qualifier("virtualThreadPool") ExecutorService executor, ISysOperLogService logs,
                        OperLogProperties properties, ObjectMapper json) {
        this.executor = executor;
        this.logs = logs;
        this.properties = properties;
        this.json = json;
    }

    @PostConstruct
    void startMessaging() throws Exception {
        if (OperLogConstants.ASYNC.equals(properties.getMode())) {
            return;
        }
        if (!OperLogConstants.ROCKETMQ.equals(properties.getMode()) || StrUtil.hasBlank(
                properties.getNameServer(), properties.getTopic())) {
            throw new IllegalArgumentException("请检查 ruoyi.oper-log 投递方式、NameServer 和 Topic");
        }
        String topic = properties.getTopic();
        producer = new DefaultMQProducer(topic + "-producer");
        producer.setNamesrvAddr(properties.getNameServer());
        consumer = new DefaultMQPushConsumer(topic + "-consumer");
        consumer.setNamesrvAddr(properties.getNameServer());
        consumer.subscribe(topic, "*");
        consumer.registerMessageListener((MessageListenerConcurrently) (messages, context) -> {
            for (MessageExt message : messages) {
                try {
                    SysOperLog entry = json.readValue(message.getBody(), SysOperLog.class);
                    if (StrUtil.isBlank(entry.getOperId()) || !entry.getOperId().equals(message.getKeys())) {
                        log.warn("操作日志消息编号不一致，消息 ID {}", message.getMsgId());
                        continue;
                    }
                    logs.insertOperlog(entry);
                } catch (Exception e) {
                    log.error("操作日志消费失败，消息 ID {}", message.getMsgId(), e);
                }
            }
            // 最大努力通知，失败只记本地错误，不阻塞同批其余消息。
            return ConsumeConcurrentlyStatus.CONSUME_SUCCESS;
        });
        try {
            producer.start();
            consumer.start();
        } catch (Exception e) {
            stopMessaging();
            throw e;
        }
    }

    @PreDestroy
    void stopMessaging() {
        if (producer != null) {
            producer.shutdown();
        }
        if (consumer != null) {
            consumer.shutdown();
        }
    }

    /** 调用线程已完成快照，后续不再读取 Servlet、登录状态和业务数据源。 */
    public void recordOper(SysOperLog entry) {
        try {
            executor.execute(() -> {
                try {
                    if (StrUtil.isNotBlank(entry.getOperIp())) {
                        entry.setOperLocation(AddressUtils.getRealAddressByIP(entry.getOperIp()));
                    }
                    if (producer != null) {
                        byte[] payload = json.writeValueAsBytes(entry);
                        if (payload.length <= producer.getMaxMessageSize()) {
                            producer.sendOneway(new Message(properties.getTopic(), null, entry.getOperId(), payload));
                            return;
                        }
                        log.warn("操作日志 {} 超过消息大小限制，改用本地异步写入", entry.getOperId());
                    }
                    logs.insertOperlog(entry);
                } catch (Exception e) {
                    log.error("操作日志投递失败，编号 {}", entry.getOperId(), e);
                }
            });
        } catch (RuntimeException e) {
            log.error("操作日志提交失败，编号 {}", entry.getOperId(), e);
        }
    }
}
