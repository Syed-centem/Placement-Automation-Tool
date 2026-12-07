package com.recruitment.placement_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableAsync;

import java.net.URI;
import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
@EnableAsync
public class PlacementSystemApplication {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(PlacementSystemApplication.class);
        app.addInitializers(new CloudDatabaseInitializer());
        app.run(args);
    }

    /**
     * Automatically translates Railway / cloud MySQL environment variables
     * (MYSQL_URL or MYSQLHOST/MYSQLPORT/MYSQLDATABASE/MYSQLUSER/MYSQLPASSWORD)
     * into Spring Boot JDBC properties when DB_URL / SPRING_DATASOURCE_URL is absent.
     */
    static class CloudDatabaseInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {
        @Override
        public void initialize(ConfigurableApplicationContext context) {
            ConfigurableEnvironment env = context.getEnvironment();
            if (hasText(env.getProperty("DB_URL")) || hasText(env.getProperty("SPRING_DATASOURCE_URL"))) {
                return;
            }

            Map<String, Object> overrides = new HashMap<>();
            String postgresUrl = env.getProperty("DATABASE_URL");
            String mysqlUrl = env.getProperty("MYSQL_URL");
            if (!hasText(mysqlUrl)) {
                mysqlUrl = env.getProperty("MYSQL_PUBLIC_URL");
            }

            if (hasText(postgresUrl) && (postgresUrl.startsWith("postgres://") || postgresUrl.startsWith("postgresql://"))) {
                try {
                    URI uri = URI.create(postgresUrl.replaceFirst("^postgres://", "postgresql://"));
                    String host = uri.getHost();
                    int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                    String db = uri.getPath() != null && uri.getPath().startsWith("/")
                            ? uri.getPath().substring(1) : "postgres";
                    overrides.put("spring.datasource.url", "jdbc:postgresql://" + host + ":" + port + "/" + db);
                    if (hasText(uri.getUserInfo())) {
                        String[] parts = uri.getUserInfo().split(":", 2);
                        overrides.put("spring.datasource.username", parts[0]);
                        if (parts.length > 1) overrides.put("spring.datasource.password", parts[1]);
                    }
                } catch (Exception ignored) {
                }
            } else if (hasText(mysqlUrl) && mysqlUrl.startsWith("mysql://")) {
                try {
                    URI uri = URI.create(mysqlUrl);
                    String host = uri.getHost();
                    int port = uri.getPort() > 0 ? uri.getPort() : 3306;
                    String db = uri.getPath() != null && uri.getPath().startsWith("/")
                            ? uri.getPath().substring(1) : "railway";
                    overrides.put("spring.datasource.url",
                            "jdbc:mysql://" + host + ":" + port + "/" + db
                            + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true");
                    if (hasText(uri.getUserInfo())) {
                        String[] parts = uri.getUserInfo().split(":", 2);
                        overrides.put("spring.datasource.username", parts[0]);
                        if (parts.length > 1) {
                            overrides.put("spring.datasource.password", parts[1]);
                        }
                    }
                } catch (Exception ignored) {
                }
            } else if (hasText(env.getProperty("MYSQLHOST"))) {
                String host = env.getProperty("MYSQLHOST");
                String port = hasText(env.getProperty("MYSQLPORT")) ? env.getProperty("MYSQLPORT") : "3306";
                String db = hasText(env.getProperty("MYSQLDATABASE")) ? env.getProperty("MYSQLDATABASE") : "railway";
                overrides.put("spring.datasource.url",
                        "jdbc:mysql://" + host + ":" + port + "/" + db
                        + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true");
                if (hasText(env.getProperty("MYSQLUSER"))) {
                    overrides.put("spring.datasource.username", env.getProperty("MYSQLUSER"));
                }
                if (hasText(env.getProperty("MYSQLPASSWORD"))) {
                    overrides.put("spring.datasource.password", env.getProperty("MYSQLPASSWORD"));
                }
            }

            if (!overrides.isEmpty()) {
                env.getPropertySources().addFirst(new MapPropertySource("cloudMysqlOverrides", overrides));
            }
        }

        private boolean hasText(String value) {
            return value != null && !value.trim().isEmpty();
        }
    }
}
