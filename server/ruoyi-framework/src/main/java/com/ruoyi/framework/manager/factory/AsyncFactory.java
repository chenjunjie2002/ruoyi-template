package com.ruoyi.framework.manager.factory;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruoyi.common.constant.Constants;
import com.ruoyi.common.constant.OperLogConstants;
import com.ruoyi.common.core.domain.entity.SysLogininfor;
import com.ruoyi.common.core.domain.entity.SysOperLog;
import com.ruoyi.common.enums.LoginStatus;
import com.ruoyi.common.utils.LogUtils;
import com.ruoyi.common.utils.ServletUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.http.UserAgentUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.common.utils.spring.SpringUtils;
import com.ruoyi.framework.config.properties.OperLogProperties;
import com.ruoyi.system.feign.AddressUtils;
import com.ruoyi.system.service.ISysLogininforService;
import com.ruoyi.system.service.ISysOperLogService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.log4j.Log4j2;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyContext;
import org.apache.rocketmq.client.consumer.listener.ConsumeConcurrentlyStatus;
import org.apache.rocketmq.client.consumer.listener.MessageListenerConcurrently;
import org.apache.rocketmq.client.producer.DefaultMQProducer;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.common.message.MessageExt;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.util.List;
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
    /**
     * 在请求线程采集登录来源，再创建异步记录任务。
     *
     * @param username 登录账号
     * @param status 登录状态
     * @param message 日志消息
     * @param args 日志格式化参数
     * @return 负责补充属地并写入登录日志的任务
     */
    public static TimerTask recordLogininfor(final String username, final String status, final String message,
                                             final Object... args) {
        final String userAgent = ServletUtils.getRequest().getHeader("User-Agent");
        final String ip = IpUtils.getIpAddr();
        return new TimerTask() {
            /** 解析客户端属地、系统和浏览器，记录本次登录事件。 */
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
                LogUtils.logLogin(s.toString(), args);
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
                    logininfor.setStatus(LoginStatus.SUCCESS.getValue());
                } else if (Constants.LOGIN_FAIL.equals(status)) {
                    logininfor.setStatus(LoginStatus.FAILURE.getValue());
                }
                // 插入数据
                SpringUtils.getBean(ISysLogininforService.class).insertLogininfor(logininfor);
            }
        };
    }

    /** 执行本地异步日志写入的线程池。 */
    private final ExecutorService executor;
    /** 保存操作日志的业务服务。 */
    private final ISysOperLogService logs;
    /** 日志投递模式及消息队列配置。 */
    private final OperLogProperties properties;
    /** 用于转换日志消息正文的 JSON 映射器。 */
    private final ObjectMapper json;
    /** 发送操作日志消息的 RocketMQ 生产者。 */
    private DefaultMQProducer producer;
    /** 订阅操作日志消息的 RocketMQ 消费者。 */
    private DefaultMQPushConsumer consumer;

    /**
     * 初始化异步操作日志的执行、序列化和投递依赖。
     *
     * @param executor 用于投递的虚拟线程池
     * @param logs 操作日志持久化服务
     * @param properties 投递模式和消息队列配置
     * @param json 消息序列化器
     */
    public AsyncFactory(@Qualifier("virtualThreadPool") ExecutorService executor, ISysOperLogService logs,
                        OperLogProperties properties, ObjectMapper json) {
        this.executor = executor;
        this.logs = logs;
        this.properties = properties;
        this.json = json;
    }

    /**
     * 按投递配置启动 RocketMQ 生产者和消费者，本地模式跳过启动。
     *
     * @throws Exception 配置的消息生产者或消费者启动失败时
     */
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
        consumer.registerMessageListener((MessageListenerConcurrently) (List<MessageExt> messages, ConsumeConcurrentlyContext context) -> {
            for (MessageExt message : messages) {
                try {
                    SysOperLog entry = json.readValue(message.getBody(), SysOperLog.class);
                    if (StrUtil.isBlank(entry.getId()) || !entry.getId().equals(message.getKeys())) {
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

    /** 关闭已启动的操作日志生产者和消费者。 */
    @PreDestroy
    void stopMessaging() {
        if (producer != null) {
            producer.shutdown();
        }
        if (consumer != null) {
            consumer.shutdown();
        }
    }

    /**
     * 异步补充属地并投递日志，超过消息大小限制时改为本地写入。
     *
     * @param entry 调用线程已采集完毕的日志快照
     */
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
                            producer.sendOneway(new Message(properties.getTopic(), null, entry.getId(), payload));
                            return;
                        }
                        log.warn("操作日志 {} 超过消息大小限制，改用本地异步写入", entry.getId());
                    }
                    logs.insertOperlog(entry);
                } catch (Exception e) {
                    log.error("操作日志投递失败，编号 {}", entry.getId(), e);
                }
            });
        } catch (RuntimeException e) {
            log.error("操作日志提交失败，编号 {}", entry.getId(), e);
        }
    }
}
