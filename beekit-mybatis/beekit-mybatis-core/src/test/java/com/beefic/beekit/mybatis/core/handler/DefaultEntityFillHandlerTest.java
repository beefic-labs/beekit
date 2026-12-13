package com.beefic.beekit.mybatis.core.handler;

import com.beefic.beekit.mybatis.core.entity.BaseEntity;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.reflection.SystemMetaObject;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 基础实体审计字段的填充策略
 *
 * @author Beefic
 */
class DefaultEntityFillHandlerTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 8, 0);
    private static final LocalDateTime BEFORE = NOW.minusDays(1);

    private final BaseEntity entity = new BaseEntity() {};
    private final MetaObject metaObject = SystemMetaObject.forObject(entity);
    private final CountingClock clock = new CountingClock();
    private int operatorReads;
    private final DefaultEntityFillHandler handler =
            new DefaultEntityFillHandler(clock, () -> "operator-" + ++operatorReads);

    @Test
    void insertUsesOneTimeAndOneOperatorForAllAuditFields() {
        handler.insertFill(metaObject);

        assertEquals(1, clock.reads);
        assertEquals(1, operatorReads);
        assertEquals("operator-1", entity.getCreateBy());
        assertEquals("operator-1", entity.getUpdateBy());
        assertEquals(NOW, entity.getCreateTime());
        assertEquals(NOW, entity.getUpdateTime());
        assertNull(entity.getDeleted());
    }

    @Test
    void insertFillsOnlyMissingValues() {
        entity.setCreateBy("author");
        entity.setUpdateTime(BEFORE);
        entity.setDeleted(false);

        handler.insertFill(metaObject);

        assertEquals("author", entity.getCreateBy());
        assertEquals(NOW, entity.getCreateTime());
        assertEquals("operator-1", entity.getUpdateBy());
        assertEquals(BEFORE, entity.getUpdateTime());
        assertEquals(Boolean.FALSE, entity.getDeleted());
    }

    @Test
    void updateRefreshesOnlyUpdateFields() {
        entity.setCreateBy("author");
        entity.setCreateTime(BEFORE);
        entity.setUpdateBy("previous");
        entity.setUpdateTime(BEFORE);
        entity.setDeleted(true);

        handler.updateFill(metaObject);

        assertEquals(1, clock.reads);
        assertEquals(1, operatorReads);
        assertEquals("author", entity.getCreateBy());
        assertEquals(BEFORE, entity.getCreateTime());
        assertEquals("operator-1", entity.getUpdateBy());
        assertEquals(NOW, entity.getUpdateTime());
        assertEquals(Boolean.TRUE, entity.getDeleted());
    }

    @Test
    void updateOnEmptyEntityLeavesCreationAndDeletionFieldsUnset() {
        handler.updateFill(metaObject);

        assertEquals("operator-1", entity.getUpdateBy());
        assertEquals(NOW, entity.getUpdateTime());
        assertNull(entity.getCreateBy());
        assertNull(entity.getCreateTime());
        assertNull(entity.getDeleted());
    }

    @Test
    void insertWithoutOperatorStillFillsBothTimes() {
        new DefaultEntityFillHandler(clock, () -> null).insertFill(metaObject);

        assertNull(entity.getCreateBy());
        assertNull(entity.getUpdateBy());
        assertEquals(NOW, entity.getCreateTime());
        assertEquals(NOW, entity.getUpdateTime());
    }

    @Test
    void updateWithoutOperatorClearsPreviousUpdater() {
        entity.setUpdateBy("previous");

        new DefaultEntityFillHandler(clock, () -> null).updateFill(metaObject);

        assertNull(entity.getUpdateBy());
        assertEquals(NOW, entity.getUpdateTime());
    }

    @Test
    void ignoresUnrelatedObjectsWithMatchingPropertyNames() {
        Map<String, Object> other = new HashMap<>();
        other.put("updateBy", "unchanged");
        MetaObject otherMetaObject = SystemMetaObject.forObject(other);

        handler.insertFill(otherMetaObject);
        handler.updateFill(otherMetaObject);

        assertEquals(Map.of("updateBy", "unchanged"), other);
        assertEquals(0, clock.reads);
        assertEquals(0, operatorReads);
    }

    @Test
    void providerFailurePropagatesBeforeAnyWrite() {
        IllegalStateException failure = new IllegalStateException("operator lookup failed");
        DefaultEntityFillHandler failingHandler = new DefaultEntityFillHandler(clock, () -> {
            throw failure;
        });

        assertSame(failure, assertThrows(IllegalStateException.class, () -> failingHandler.insertFill(metaObject)));
        assertSame(failure, assertThrows(IllegalStateException.class, () -> failingHandler.updateFill(metaObject)));
        assertNull(entity.getCreateTime());
        assertNull(entity.getUpdateTime());
    }

    @Test
    void requiresBothConstructorArguments() {
        assertThrows(NullPointerException.class, () -> new DefaultEntityFillHandler(null, () -> null));
        assertThrows(NullPointerException.class, () -> new DefaultEntityFillHandler(clock, null));
    }

    /**
     * 记录读取次数的固定时钟
     *
     * @author Beefic
     */
    private static final class CountingClock extends Clock {
        private static final Instant FIXED_INSTANT = Instant.parse("2026-01-01T00:00:00Z");

        private int reads;

        @Override
        public ZoneId getZone() {
            return ZoneOffset.ofHours(8);
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(FIXED_INSTANT, zone);
        }

        @Override
        public Instant instant() {
            reads++;
            return FIXED_INSTANT;
        }
    }
}
