package com.ruoyi.common.utils.spring;

import com.ruoyi.common.utils.StringUtils;
import org.springframework.aop.framework.Advised;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.NoSuchBeanDefinitionException;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * spring工具类 方便在非spring管理环境中获取bean
 *
 * @author ruoyi
 */
@Component
public final class SpringUtils implements BeanFactoryPostProcessor, ApplicationContextAware {
    /** 提供 Bean 名称及类型查询的工厂。 */
    private static ConfigurableListableBeanFactory beanFactory;

    /** 当前 Spring 应用上下文。 */
    private static ApplicationContext applicationContext;

    /**
     * 将操作推迟到当前事务提交后执行，未开启事务时立即执行。
     *
     * @param action 提交成功后要执行的操作
     */
    public static void afterCommit(Runnable action) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            action.run();
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            /** 事务成功提交后执行注册的操作。 */
            @Override
            public void afterCommit() {
                action.run();
            }
        });
    }

    /**
     * 保存容器的 Bean 工厂，供静态查询方法使用。
     *
     * @param beanFactory 当前容器的 Bean 工厂
     * @throws BeansException 初始化 Spring 容器回调失败时
     */
    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        SpringUtils.beanFactory = beanFactory;
    }

    /**
     * 记录应用上下文，供后续读取环境配置。
     *
     * @param applicationContext Spring 应用上下文
     * @throws BeansException 初始化 Spring 容器回调失败时
     */
    @Override
    public void setApplicationContext(ApplicationContext applicationContext) throws BeansException {
        SpringUtils.applicationContext = applicationContext;
    }

    /**
     * 通过名称从容器获取 Bean。
     *
     * @param <T> 期望的 Bean 类型
     * @param name Bean 名称或别名
     * @return 对应的 Bean 实例
     * @throws BeansException 找不到匹配的 Bean 或实例创建失败时
     */
    @SuppressWarnings("unchecked")
    public static <T> T getBean(String name) throws BeansException {
        return (T) beanFactory.getBean(name);
    }

    /**
     * 按类型从容器查找 Bean。
     *
     * @param <T> 期望的 Bean 类型
     * @param clz 期望的 Bean 类型
     * @return 满足类型要求的 Bean 实例
     * @throws BeansException 找不到匹配的 Bean 或实例创建失败时
     */
    public static <T> T getBean(Class<T> clz) throws BeansException {
        T result = (T) beanFactory.getBean(clz);
        return result;
    }

    /**
     * 检查容器是否已注册指定名称的 Bean。
     *
     * @param name Bean 名称
     * @return 可以按该名称查找时为 true
     */
    public static boolean containsBean(String name) {
        return beanFactory.containsBean(name);
    }

    /**
     * 判断容器中指定 Bean 的作用域。
     *
     * @param name Bean 名称
     * @return 采用单例作用域时为 true
     * @throws NoSuchBeanDefinitionException 容器中没有注册指定名称的 Bean 时
     */
    public static boolean isSingleton(String name) throws NoSuchBeanDefinitionException {
        return beanFactory.isSingleton(name);
    }

    /**
     * 查询指定名称对应的 Bean 类型。
     *
     * @param name Bean 名称
     * @return 容器推断的类型，无法确定时可为空
     * @throws NoSuchBeanDefinitionException 容器中没有注册指定名称的 Bean 时
     */
    public static Class<?> getType(String name) throws NoSuchBeanDefinitionException {
        return beanFactory.getType(name);
    }

    /**
     * 列出容器为指定 Bean 注册的别名。
     *
     * @param name Bean 名称
     * @return 所有已注册的别名
     * @throws NoSuchBeanDefinitionException 容器中没有注册指定名称的 Bean 时
     */
    public static String[] getAliases(String name) throws NoSuchBeanDefinitionException {
        return beanFactory.getAliases(name);
    }

    /**
     * 核对调用方与当前 AOP 代理的目标类型，支持同类方法间调用。
     *
     * @param <T> 待代理对象的类型
     * @param invoker 当前方法的调用实例
     * @return 目标类型一致时返回当前代理，否则返回调用实例
     */
    @SuppressWarnings("unchecked")
    public static <T> T getAopProxy(T invoker) {
        Object proxy = AopContext.currentProxy();
        if (((Advised) proxy).getTargetSource().getTargetClass() == invoker.getClass()) {
            return (T) proxy;
        }
        return invoker;
    }

    /**
     * 从 Spring 环境读取当前激活的配置。
     *
     * @return 已激活的环境名列表，未激活时为空数组
     */
    public static String[] getActiveProfiles() {
        return applicationContext.getEnvironment().getActiveProfiles();
    }

    /**
     * 获取当前的环境配置，当有多个环境配置时，只获取第一个
     *
     * @return 当前的环境配置
     */
    public static String getActiveProfile() {
        final String[] activeProfiles = getActiveProfiles();
        return StringUtils.isNotEmpty(activeProfiles) ? activeProfiles[0] : null;
    }

    /**
     * 获取配置文件中的值
     *
     * @param key 配置文件的key
     * @return 当前的配置文件的值
     *
     */
    public static String getRequiredProperty(String key) {
        return applicationContext.getEnvironment().getRequiredProperty(key);
    }
}
