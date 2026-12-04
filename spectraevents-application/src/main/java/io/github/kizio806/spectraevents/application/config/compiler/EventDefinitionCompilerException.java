package io.github.kizio806.spectraevents.application.config.compiler;

import io.github.kizio806.spectraevents.application.config.validation.ValidationDiagnostic;
import java.util.ArrayList;
import java.util.List;

/** Thrown when an event definition fails to compile due to validation errors. */
public class EventDefinitionCompilerException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final ArrayList<ValidationDiagnostic> diagnostics;

  public EventDefinitionCompilerException(String message, List<ValidationDiagnostic> diagnostics) {
    super(message);
    this.diagnostics = new ArrayList<>(List.copyOf(diagnostics));
  }

  public List<ValidationDiagnostic> getDiagnostics() {
    return List.copyOf(diagnostics);
  }
}
