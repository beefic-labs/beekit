package com.beefic.beekit.mybatis.starter;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.beefic.beekit.mybatis.core.handler.DefaultEntityFillHandler;
import com.beefic.beekit.mybatis.core.spi.OperatorProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

import java.time.Clock;

/**
 * 为未自行注册填充处理器的应用提供实体审计字段填充
 *
 * @author Beefic
 */
@AutoConfiguration(before = MybatisPlusAutoConfiguration.class)
@EnableConfigurationProperties(BeekitMybatisProperties.class)
public class BeekitMybatisAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    DefaultEntityFillHandler defaultEntityFillHandler(BeekitMybatisProperties properties,
                                                      ObjectProvider<OperatorProvider> operators) {
        return new DefaultEntityFillHandler(Clock.system(properties.zoneId()),
                operators.getIfAvailable(() -> () -> null));
    }
}
