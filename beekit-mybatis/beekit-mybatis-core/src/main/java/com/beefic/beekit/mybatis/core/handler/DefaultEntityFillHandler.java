package com.beefic.beekit.mybatis.core.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.beefic.beekit.mybatis.core.entity.BaseEntity;
import com.beefic.beekit.mybatis.core.spi.OperatorProvider;
import org.apache.ibatis.reflection.MetaObject;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * 为 {@link BaseEntity} 子类填充创建和更新信息
 *
 * <p>每次填充只读取一次时间和操作者标识
 *
 * @author Beefic
 */
public final class DefaultEntityFillHandler implements MetaObjectHandler {

    private final Clock clock;
    private final OperatorProvider operatorProvider;

    /**
     * 创建基础实体填充处理器
     *
     * @param clock 审计时间使用的时钟，其时区决定本地时间
     * @param operatorProvider 当前操作者提供方
     * @throws NullPointerException 任一参数为 {@code null} 时抛出
     */
    public DefaultEntityFillHandler(Clock clock, OperatorProvider operatorProvider) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.operatorProvider = Objects.requireNonNull(operatorProvider, "operatorProvider");
    }

    /**
     * 插入时仅补齐值为 {@code null} 的审计字段
     *
     * @param metaObject 待插入实体的元对象
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        if (!(metaObject.getOriginalObject() instanceof BaseEntity)) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String operatorId = operatorProvider.getOperatorId();
        fillStrategy(metaObject, "createBy", operatorId);
        fillStrategy(metaObject, "createTime", now);
        fillStrategy(metaObject, "updateBy", operatorId);
        fillStrategy(metaObject, "updateTime", now);
    }

    /**
     * 更新时刷新更新时间，无法获取当前操作者时清空更新人
     *
     * @param metaObject 待更新实体的元对象
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        if (!(metaObject.getOriginalObject() instanceof BaseEntity)) {
            return;
        }

        LocalDateTime now = LocalDateTime.now(clock);
        String operatorId = operatorProvider.getOperatorId();
        // setFieldValByName 会跳过 null，导致旧更新人残留
        metaObject.setValue("updateBy", operatorId);
        setFieldValByName("updateTime", now, metaObject);
    }
}
