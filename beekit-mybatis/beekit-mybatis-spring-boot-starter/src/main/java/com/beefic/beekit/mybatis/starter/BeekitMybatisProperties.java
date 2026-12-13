package com.beefic.beekit.mybatis.starter;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.ZoneId;

/**
 * 实体字段自动填充配置
 *
 * @param zoneId 审计时间使用的时区，默认使用 JVM 系统时区
 * @author Beefic
 */
@ConfigurationProperties("beekit.mybatis")
public record BeekitMybatisProperties(ZoneId zoneId) {

    public BeekitMybatisProperties {
        if (zoneId == null) {
            zoneId = ZoneId.systemDefault();
        }
    }
}
