package com.miqu3iasg.process_orchestrator_service;

import org.springframework.boot.SpringApplication;

public class TestProcessOrchestratorServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(ProcessOrchestratorServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
