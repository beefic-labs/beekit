# 实体字段自动填充

以文章发布为例，业务代码只设置文章 ID 和标题。插入和更新时，MyBatis-Plus 调用 Beekit 的默认处理器记录时间和操作者。

## 在 Spring Boot 应用中接入

示例使用 Java 21 和 Spring Boot 4.1.3，假设应用已配置数据源、数据库驱动和下划线转驼峰映射。

在应用的 `dependencies` 中添加以下依赖。Beekit Starter 已包含 MyBatis-Plus Boot 4 Starter。若已导入同版本 `beekit-bom`，可省略这里的 `version`。

```xml
<dependency>
    <groupId>com.beefic.beekit</groupId>
    <artifactId>beekit-mybatis-spring-boot-starter</artifactId>
    <version>0.1.0</version>
</dependency>
```

### 设置审计时间

在 `application.yml` 中指定文章使用的时区。

```yaml
beekit:
  mybatis:
    zone-id: Asia/Shanghai
```

省略 `zone-id` 时使用启动时的 JVM 系统时区，非法时区会导致配置绑定失败。处理器使用独立的 `Clock`，不会注册时钟 Bean、使用应用已有的时钟或修改 JVM 时区。写入的 `LocalDateTime` 不携带时区。

### 准备文章表和实体

```sql
CREATE TABLE article (
    id BIGINT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    create_by VARCHAR(64),
    create_time TIMESTAMP NOT NULL,
    update_by VARCHAR(64),
    update_time TIMESTAMP NOT NULL,
    deleted SMALLINT DEFAULT 0 NOT NULL
);
```

将以下类分别放在启动类所在包或其子包中。

```java
import com.baomidou.mybatisplus.annotation.TableName;
import com.beefic.beekit.mybatis.core.entity.BaseEntity;

@TableName("article")
public class Article extends BaseEntity {
    public Long id;
    public String title;
}
```

```java
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ArticleMapper extends BaseMapper<Article> {}
```

### 提供当前操作者（可选）

未声明 `OperatorProvider` 时，默认处理器仍填充时间，当前操作者标识为 `null`。下面以已有 Spring MVC 的应用为例，在每次填充时读取当前请求的登录身份。后台任务或匿名请求没有身份时返回 `null`。

```java
import com.beefic.beekit.mybatis.core.spi.OperatorProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration(proxyBeanMethods = false)
public class AuditConfiguration {
    @Bean
    OperatorProvider operatorProvider() {
        return () -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
                var user = attrs.getRequest().getUserPrincipal();
                return user == null ? null : user.getName();
            }
            return null;
        };
    }
}
```

如果应用已声明 `MetaObjectHandler` Bean，Starter 会保留该处理器，填充规则、时区和操作者由应用自行处理。

### 插入并更新文章

```java
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ArticleService {
    private final ArticleMapper mapper;

    public ArticleService(ArticleMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public void publish(long id) {
        Article article = new Article();
        article.id = id;
        article.title = "初稿";
        mapper.insert(article);

        article.title = "发布稿";
        mapper.updateById(article);
    }
}
```

## 填充结果

每次填充一个实体只读取一次时间和操作者。未预设时间时，新文章的创建时间和更新时间相同，后续更新只刷新更新信息。

| 字段 | 插入 | 更新 |
| --- | --- | --- |
| `createBy`、`createTime` | 仅补齐为 `null` 的字段 | 不处理 |
| `updateBy` | 为 `null` 时填入当前操作者 | 覆盖为当前操作者，无法获取时写入 `NULL` |
| `updateTime` | 为 `null` 时填入当前时间 | 始终刷新 |
| `deleted` | 由 MyBatis-Plus 管理逻辑删除，填充处理器不赋值 | 不处理 |

例如，用户创建文章后，未提供身份的任务再更新该文章，`create_by` 仍是创建人，`update_by` 会清空。请允许操作者列存储 `NULL`。

更新时使用 `updateById(entity)` 或 `update(entity, wrapper)`。仅传 `wrapper` 时没有可填充的实体。自定义 SQL 需包含相应的审计列，才能将填充值写入数据库。
