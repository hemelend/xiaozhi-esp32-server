package xiaozhi.testsupport;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.time.Duration;

import org.junit.jupiter.api.Assumptions;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.PropertySourcesPropertyResolver;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

import io.lettuce.core.RedisClient;
import io.lettuce.core.RedisURI;
import io.lettuce.core.api.StatefulRedisConnection;
import lombok.extern.slf4j.Slf4j;

/**
 * A few. @SpringBootTest If it's true, MySQL and Redis.When these two dependencies don't exist locally,,
 * whole test skip,Don't. Spring The context doesn't turn into a bunch of things you don't understand.;
 * CI Reliance must be real.,If you can't find it, you can just make it red..
 */
@Slf4j
public final class IntegrationTestEnvironment {

    /** Profile for integration testing,It's the same thing as the app itself. */
    private static final String[] CONFIG_FILES = {"application.yml", "application-dev.yml"};

    private static Boolean available;
    private static String problem;

    private IntegrationTestEnvironment() {
    }

    /**
     * It's in the test class for the library. @BeforeAll Lee..
     * Local dependence skips the whole class,CI If you don't rely on each other, you lose..
     */
    public static void requireDatabaseAndRedis() {
        String issue = probe();
        if (issue == null) {
            return;
        }
        if (isCi()) {
            throw new IllegalStateException(
                    "CI In the environment." + issue + ",These integration tests have to run.,Can't skip");
        }
        log.warn("Skip Dependency MySQL and Redis Integrated Test:{}", issue);
        Assumptions.assumeTrue(false, issue);
    }

    /** GitHub Actions It's on. CI=true */
    public static boolean isCi() {
        String value = System.getenv("CI");
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        return !trimmed.isEmpty() && !"false".equalsIgnoreCase(trimmed);
    }

    /**
     * 取当前配置里的数据源地址。
     * 需要在不改配置文件的前提下换一个连接时区时，测试用它拿到原地址再拼参数。
     */
    public static String resolveDatasourceUrl() {
        PropertySourcesPropertyResolver resolver = resolver();
        return firstNonBlank(resolver.getProperty("spring.datasource.druid.url", ""),
                resolver.getProperty("spring.datasource.url", ""));
    }

    /** 依赖都齐返回 null，不齐返回缺什么 */
    static synchronized String probe() {
        if (available != null) {
            return problem;
        }
        PropertySourcesPropertyResolver resolver = resolver();
        StringBuilder issues = new StringBuilder();

        String url = resolveDatasourceUrl();
        String username = firstNonBlank(resolver.getProperty("spring.datasource.druid.username", ""),
                resolver.getProperty("spring.datasource.username", ""));
        String password = firstNonBlank(resolver.getProperty("spring.datasource.druid.password", ""),
                resolver.getProperty("spring.datasource.password", ""));
        if (url.isBlank()) {
            issues.append("No data source address found in configuration;");
        } else {
            try {
                DriverManager.setLoginTimeout(5);
                try (Connection connection = DriverManager.getConnection(url, username, password)) {
                    connection.isValid(3);
                }
            } catch (Exception e) {
                issues.append("It's not connected. MySQL(").append(e.getMessage()).append(");");
            }
        }

        String redisHost = resolver.getProperty("spring.data.redis.host", "localhost");
        int redisPort = resolver.getProperty("spring.data.redis.port", Integer.class, 6379);
        String redisPassword = resolver.getProperty("spring.data.redis.password", "");
        try {
            RedisURI.Builder builder = RedisURI.builder()
                    .withHost(redisHost)
                    .withPort(redisPort)
                    .withTimeout(Duration.ofSeconds(3));
            if (redisPassword != null && !redisPassword.isBlank()) {
                builder.withPassword(redisPassword.toCharArray());
            }
            RedisClient client = RedisClient.create(builder.build());
            try {
                StatefulRedisConnection<String, String> connection = client.connect();
                connection.sync().ping();
                connection.close();
            } finally {
                client.shutdown();
            }
        } catch (Exception e) {
            issues.append("It's not connected. Redis(").append(e.getMessage()).append(");");
        }

        if (issues.length() == 0) {
            available = Boolean.TRUE;
            problem = null;
        } else {
            available = Boolean.FALSE;
            problem = issues.toString();
        }
        return problem;
    }

    /** Read your own configuration.,Command line -D Parameter higher priority,Consistent with application */
    private static PropertySourcesPropertyResolver resolver() {
        ConfigurableEnvironment environment = new StandardEnvironment();
        YamlPropertySourceLoader loader = new YamlPropertySourceLoader();
        for (String name : CONFIG_FILES) {
            Resource resource = new ClassPathResource(name);
            if (!resource.exists()) {
                continue;
            }
            try {
                for (PropertySource<?> source : loader.load(name, resource)) {
                    environment.getPropertySources().addLast(source);
                }
            } catch (IOException e) {
                log.warn("Read Configuration {} Failed:{}", name, e.getMessage());
            }
        }
        return new PropertySourcesPropertyResolver(environment.getPropertySources());
    }

    private static String firstNonBlank(String first, String second) {
        return first != null && !first.isBlank() ? first : (second == null ? "" : second);
    }
}
