package com.miqu3iasg.process_orchestrator_service.infrastructure.configuration;

import org.flywaydb.core.Flyway;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class FlywayConfig {

	@Bean(initMethod = "migrate")
	public Flyway flyway (DataSource dataSource) {
		return Flyway.configure()
			.dataSource(dataSource)
			.baselineOnMigrate(true)
			.baselineVersion("1")
			.validateOnMigrate(true)
			.outOfOrder(false)
			.schemas("public")
			.locations("classpath:db/migration")
			.failOnMissingLocations(true)
			.load();
	}
}
