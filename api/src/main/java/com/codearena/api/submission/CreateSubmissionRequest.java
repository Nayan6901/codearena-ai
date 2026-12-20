package com.codearena.api.submission;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateSubmissionRequest(
        @NotBlank String problemSlug,
        @NotBlank @Pattern(regexp = "cpp|java|python", message = "must be cpp, java or python") String language,
        @NotBlank @Size(max = 65536, message = "must be at most 64 KB") String sourceCode
) {
}
