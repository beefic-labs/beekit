# Beekit

Beekit 是由 [Beefic](https://beefic.com) 发起的开源 Java 组件库，面向需要在不同应用中复用通用技术能力的开发者。

项目以 **Java 21** 为基线，按能力划分组件，便于独立引入和组合。基础组件尽量保持框架无关，集成时优先利用框架原生能力。遵循最小必要依赖原则，优先使用 Java 标准库，复杂能力按需复用成熟的第三方库。

## 模块结构

| 模块 | 职责与现状 |
| --- | --- |
| [beekit-bom](beekit-bom/) | 统一管理组件版本。导入 BOM 本身不会引入任何组件。 |
| [beekit-mybatis](beekit-mybatis/) | Core 提供基础实体 `BaseEntity` 和审计字段自动填充。Starter 自动注册默认处理器，详见[使用指南](beekit-mybatis/README.md)。 |

## 快速构建

需要 **JDK 21 或更高版本**。推荐使用项目自带的 Maven Wrapper，无需预装 Maven。首次运行时会自动下载并缓存指定版本的 Maven。

在仓库根目录运行对应平台的命令。

**macOS / Linux**

```bash
./mvnw clean verify
```

**Windows（PowerShell）**

```powershell
.\mvnw.cmd clean verify
```

也可以使用本地 Maven 3.9.0 或更高版本运行 `mvn clean verify`。

## 参与贡献

欢迎反馈问题、提出组件建议、贡献代码或改进文档。

- 反馈问题时，请提供运行环境、最小复现步骤、预期和实际结果，并移除敏感信息。
- 提议新组件时，请说明具体的复用场景和现有方案的不足。
- 提交变更时，请说明影响范围和验证结果，并同步更新相关测试和文档。

## 开源协议

Beekit 采用 [MIT License](LICENSE)。

Copyright (c) 2026 Beefic

官方网站：[https://beefic.com](https://beefic.com)
