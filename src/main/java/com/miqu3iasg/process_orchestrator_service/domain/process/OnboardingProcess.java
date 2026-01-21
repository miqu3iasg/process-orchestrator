package com.miqu3iasg.process_orchestrator_service.domain.process;

import com.miqu3iasg.process_orchestrator_service.domain.process.event.ProcessEvent;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OnboardingProcess {
	private UUID uuid;
	private ProcessType processType;
	private ProcessState processState;
	private ProcessStep currentStep;
	private List<ProcessEvent> historyOfEvents = new ArrayList<>();
	private LocalDateTime createdAt;
	private LocalDateTime updatedAt;

}