package io.github.kizio806.spectraevents.application.model.animation.compiler;

import io.github.kizio806.spectraevents.application.config.validation.ValidationDiagnostic;
import java.util.ArrayList;
import java.util.List;

/** Exception thrown when animation compilation fails diagnostic checks. */
public class AnimationCompilerException extends RuntimeException {
  private static final long serialVersionUID = 1L;

  private final ArrayList<ValidationDiagnostic> diagnostics;

  public AnimationCompilerException(String message, List<ValidationDiagnostic> diagnostics) {
    super(message + " (" + (diagnostics != null ? diagnostics.size() : 0) + " diagnostics)");
    this.diagnostics =
        diagnostics != null ? new ArrayList<>(List.copyOf(diagnostics)) : new ArrayList<>();
  }

  public List<ValidationDiagnostic> diagnostics() {
    return List.copyOf(diagnostics);
  }
}
