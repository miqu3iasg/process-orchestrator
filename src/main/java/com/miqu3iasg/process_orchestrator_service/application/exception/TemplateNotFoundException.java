package com.miqu3iasg.process_orchestrator_service.application.exception;

public class TemplateNotFoundException extends RuntimeException {
	private final String templateName;

	public TemplateNotFoundException (String templateName) {
		super("Template not found: " + templateName);

		this.templateName = templateName;
	}

	public String getTemplateName () {
		return templateName;
	}
}