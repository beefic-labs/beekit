package com.beefic.beekit.mybatis.starter;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusAutoConfiguration;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.beefic.beekit.mybatis.core.entity.BaseEntity;
import com.beefic.beekit.mybatis.core.handler.DefaultEntityFillHandler;
import com.beefic.beekit.mybatis.core.spi.OperatorProvider;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.apache.ibatis.session.SqlSessionFactory;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesBindException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证宿主应用通过 Spring Boot 发现和使用填充处理器
 *
 * @author Beefic
 */
class BeekitMybatisAutoConfigurationTest {

    /**
     * 通过宿主应用的自动配置入口验证 Starter 注册
     *
     * @author Beefic
     */
    @EnableAutoConfiguration
    static class Application {}

    @Test
    void defaultsToSystemZoneAndAnonymousOperator() {
        try (var context = context()) {
            context.refresh();
            var handler = context.getBean(MetaObjectHandler.class);
            var definitions = Arrays.asList(context.getBeanDefinitionNames());
            int beekit = definitions.indexOf(BeekitMybatisAutoConfiguration.class.getName());
            assertTrue(beekit >= 0 && beekit < definitions.indexOf(MybatisPlusAutoConfiguration.class.getName()));
            assertSame(handler, sessionHandler(context));
            assertInstanceOf(DefaultEntityFillHandler.class, handler);
            assertTrue(context.getBeansOfType(Clock.class).isEmpty());
            assertTrue(context.getBeansOfType(OperatorProvider.class).isEmpty());
            var entity = insert(handler, ZoneId.systemDefault());
            assertNull(entity.getCreateBy());
            assertNull(entity.getUpdateBy());
        }
    }

    @Test
    void usesConfiguredZoneAndReadsOperatorOnEachFill() {
        var system = ZoneId.systemDefault();
        var zone = system.getRules().equals(ZoneOffset.UTC.getRules()) ? ZoneOffset.MAX : ZoneOffset.UTC;
        var operator = new AtomicReference<>("author");
        try (var context = context()) {
            setZone(context, zone.getId());
            context.registerBean(OperatorProvider.class, () -> operator::get);
            context.registerBean(Clock.class, () -> Clock.fixed(java.time.Instant.EPOCH, system));
            context.refresh();
            var handler = context.getBean(MetaObjectHandler.class);
            var entity = insert(handler, zone);
            operator.set("editor");
            handler.updateFill(SystemMetaObject.forObject(entity));
            assertEquals("author", entity.getCreateBy());
            assertEquals("editor", entity.getUpdateBy());
            assertEquals(system, ZoneId.systemDefault());
            assertEquals(1, context.getBeansOfType(Clock.class).size());
        }
    }

    @Test
    void backsOffForHostHandler() {
        MetaObjectHandler custom = new DefaultEntityFillHandler(Clock.systemUTC(), () -> "custom");
        try (var context = context()) {
            context.registerBean(MetaObjectHandler.class, () -> custom);
            context.refresh();
            assertSame(custom, sessionHandler(context));
            assertSame(custom, context.getBean(MetaObjectHandler.class));
        }
    }

    @Test
    void rejectsInvalidZone() {
        try (var context = context()) {
            setZone(context, "Invalid/Zone");
            var failure = assertThrows(org.springframework.beans.BeansException.class, context::refresh);
            assertTrue(failure.contains(ConfigurationPropertiesBindException.class));
        }
    }

    private AnnotationConfigApplicationContext context() {
        var context = new AnnotationConfigApplicationContext();
        context.register(Application.class);
        return context;
    }

    private MetaObjectHandler sessionHandler(AnnotationConfigApplicationContext context) {
        var factory = context.getBean(SqlSessionFactory.class);
        return GlobalConfigUtils.getGlobalConfig(factory.getConfiguration()).getMetaObjectHandler();
    }

    private void setZone(AnnotationConfigApplicationContext context, String zone) {
        context.getEnvironment().getPropertySources().addFirst(
                new MapPropertySource("test", Map.of("beekit.mybatis.zone-id", zone)));
    }

    private BaseEntity insert(MetaObjectHandler handler, ZoneId zone) {
        var entity = new BaseEntity() {};
        var before = LocalDateTime.now(zone);
        handler.insertFill(SystemMetaObject.forObject(entity));
        assertFalse(entity.getCreateTime().isBefore(before));
        assertFalse(entity.getCreateTime().isAfter(LocalDateTime.now(zone)));
        assertEquals(entity.getCreateTime(), entity.getUpdateTime());
        return entity;
    }
}
