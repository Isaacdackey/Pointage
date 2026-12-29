package sn.pointage.backend.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

/**
 * Migration Flyway pilotee par app.flyway.enabled=true (FLYWAY_ENABLED=true).
 * baselineOnMigrate(true) permet une adoption sure sur une base Neon deja peuplee.
 */
@Configuration
@ConditionalOnProperty(name = "app.flyway.enabled", havingValue = "true")
public class FlywayConfig {

    @Bean(initMethod = "migrate")
    public Flyway flyway(
        DataSource dataSource,
        @Value("${app.flyway.baseline-version:0}") String baselineVersion
    ) {
        return Flyway.configure()
            .dataSource(dataSource)
            .locations("classpath:db/migration")
            .baselineOnMigrate(true)
            .baselineVersion(baselineVersion)
            .load();
    }
}
