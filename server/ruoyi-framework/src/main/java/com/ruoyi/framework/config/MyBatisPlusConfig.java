package com.ruoyi.framework.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.BlockAttackInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.ruoyi.common.constant.UserConstants;
import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.utils.SecurityUtils;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import java.time.LocalDateTime;

/**
 * Mybatis Plus 配置
 *
 * @author ruoyi
 */
// 事务通知先于变更审计进入，保证前后快照与强制写入使用同一个事务。
@EnableTransactionManagement(proxyTargetClass = true, order = Ordered.LOWEST_PRECEDENCE - 1)
@Configuration
public class MyBatisPlusConfig implements MetaObjectHandler {
    /**
     * 新增基础实体时设置初始版本、创建人和更新人等审计字段。
     *
     * @param metaObject 待新增实体的元对象
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        if (metaObject.getOriginalObject() instanceof BaseEntity entity) {
            LocalDateTime now = LocalDateTime.now();
            String operator = currentOperator();
            entity.setVersion(0);
            entity.setCreateBy(operator);
            entity.setCreateTime(now);
            entity.setUpdateBy(operator);
            entity.setUpdateTime(now);
        }
    }

    /**
     * 更新基础实体时填写当前操作人和更新时间。
     *
     * @param metaObject 待更新实体的元对象
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.getOriginalObject() instanceof BaseEntity entity) {
            entity.setUpdateBy(currentOperator());
            entity.setUpdateTime(LocalDateTime.now());
        }
    }

    /**
     * 从当前认证读取操作者，匿名或未登录时使用系统身份。
     *
     * @return 审计字段使用的账号名
     */
    private String currentOperator() {
        Authentication authentication = SecurityUtils.getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return UserConstants.SYSTEM_OPERATOR;
        }
        return authentication.getName();
    }

    /**
     * 依次装配乐观锁、全表写入保护和分页插件。
     *
     * @return 应用使用的 MyBatis-Plus 拦截器链
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 乐观锁插件
        interceptor.addInnerInterceptor(optimisticLockerInnerInterceptor());
        // 阻断插件
        interceptor.addInnerInterceptor(blockAttackInnerInterceptor());
        // 分页插件
        interceptor.addInnerInterceptor(paginationInnerInterceptor());
        return interceptor;
    }

    /**
     * 创建按 MySQL 方言生成分页语句的插件。
     *
     * @return 分页拦截器
     */
    public PaginationInnerInterceptor paginationInnerInterceptor() {
        PaginationInnerInterceptor paginationInnerInterceptor = new PaginationInnerInterceptor(DbType.MYSQL);
        // 不限制单页条数
        paginationInnerInterceptor.setMaxLimit(-1L);
        return paginationInnerInterceptor;
    }

    /**
     * 为版本字段注册并发更新校验。
     *
     * @return 乐观锁拦截器
     */
    public OptimisticLockerInnerInterceptor optimisticLockerInnerInterceptor() {
        return new OptimisticLockerInnerInterceptor();
    }

    /**
     * 拦截没有有效更新或删除条件的全表写入。
     *
     * @return 全表写入保护拦截器
     */
    public BlockAttackInnerInterceptor blockAttackInnerInterceptor() {
        return new BlockAttackInnerInterceptor();
    }
}
