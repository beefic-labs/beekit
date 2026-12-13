package com.beefic.beekit.mybatis.core.spi;

/**
 * 审计字段的操作者标识提供方
 *
 * <p>由宿主应用实现。多个线程共享填充处理器时，实现应能安全地获取各自的操作者标识。
 *
 * @author Beefic
 */
@FunctionalInterface
public interface OperatorProvider {

    /**
     * 获取当前操作者标识
     *
     * @return 当前操作者标识，无法获取时返回 {@code null}
     */
    String getOperatorId();
}
