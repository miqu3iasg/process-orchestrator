package com.miqu3iasg.process_orchestrator_service.utils;

import com.miqu3iasg.process_orchestrator_service.domain.process.event.ProcessEvent;

class ProcessEventUtils {

	public static String extractFailureReason (ProcessEvent event) {
		return switch (event) {
			case ProcessEvent.ProcessFailed e -> e.reason();
			case ProcessEvent.ProcessCancelled e -> e.reason();
			case ProcessEvent.RetryScheduled e -> e.reason();
			default -> null;
		};
	}

	public static boolean isFailureEvent (ProcessEvent event) {
		return event instanceof ProcessEvent.ProcessFailed
			|| event instanceof ProcessEvent.ProcessCancelled;
	}

	public static boolean isSuccessEvent (ProcessEvent event) {
		return event instanceof ProcessEvent.ProcessCompleted;
	}

	public static boolean isStepChangeEvent (ProcessEvent event) {
		return event instanceof ProcessEvent.StepAdvanced;
	}

	public static boolean isStateChangeEvent (ProcessEvent event) {
		return event instanceof ProcessEvent.ProcessCompleted
			|| event instanceof ProcessEvent.ProcessFailed
			|| event instanceof ProcessEvent.ProcessCancelled;
	}

	private ProcessEventUtils () {
		throw new UnsupportedOperationException("Utility class");
	}
}