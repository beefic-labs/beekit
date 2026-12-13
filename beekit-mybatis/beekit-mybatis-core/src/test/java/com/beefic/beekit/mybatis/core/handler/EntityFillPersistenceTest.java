package com.beefic.beekit.mybatis.core.handler;

import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.MybatisSqlSessionFactoryBuilder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils;
import com.beefic.beekit.mybatis.core.entity.BaseEntity;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 验证 MyBatis-Plus 生成的 SQL 实际写入审计字段
 *
 * @author Beefic
 */
class EntityFillPersistenceTest {

    @Test
    void updateByIdWritesNullOverPreviousOperator() throws Exception {
        JdbcDataSource source = new JdbcDataSource();
        source.setURL("jdbc:h2:mem:entity_fill");
        var configuration = new MybatisConfiguration(new Environment("test", new JdbcTransactionFactory(), source));
        var operator = new AtomicReference<>("author");
        Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
        GlobalConfigUtils.getGlobalConfig(configuration)
                .setMetaObjectHandler(new DefaultEntityFillHandler(clock, operator::get));
        configuration.addMapper(ArticleMapper.class);
        var factory = new MybatisSqlSessionFactoryBuilder().build(configuration);

        try (var session = factory.openSession(); var sql = session.getConnection().createStatement()) {
            sql.execute("""
                    CREATE TABLE article (
                        id BIGINT PRIMARY KEY, title VARCHAR(100),
                        create_by VARCHAR(64), create_time TIMESTAMP,
                        update_by VARCHAR(64), update_time TIMESTAMP,
                        deleted INT DEFAULT 0 NOT NULL
                    )
                    """);
            ArticleMapper mapper = session.getMapper(ArticleMapper.class);
            Article article = new Article();
            article.id = 1L;
            article.title = "Draft";
            mapper.insert(article);

            Article loaded = mapper.selectById(1L);
            assertEquals("author", loaded.getUpdateBy());
            operator.set(null);
            loaded.title = "Published";
            assertEquals(1, mapper.updateById(loaded));
            assertNull(loaded.getUpdateBy());

            Article anonymous = new Article();
            anonymous.id = 2L;
            mapper.insert(anonymous);
            session.commit();

            Article updated = mapper.selectById(1L);
            assertNull(updated.getUpdateBy());
            assertEquals("author", updated.getCreateBy());
            assertEquals(clock.instant(), updated.getCreateTime().toInstant(ZoneOffset.UTC));
            assertEquals("Published", updated.title);
            assertEquals(Boolean.FALSE, updated.getDeleted());

            Article inserted = mapper.selectById(2L);
            assertNull(inserted.getCreateBy());
            assertNull(inserted.getUpdateBy());
        }
    }

    /**
     * 测试文章
     *
     * @author Beefic
     */
    @TableName("article")
    static class Article extends BaseEntity {
        Long id;
        String title;
    }

    /**
     * 测试文章映射
     *
     * @author Beefic
     */
    interface ArticleMapper extends BaseMapper<Article> {}
}
