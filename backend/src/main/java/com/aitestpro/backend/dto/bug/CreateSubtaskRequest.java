package com.aitestpro.backend.dto.bug;

import com.aitestpro.backend.domain.enums.BugPriority;
import com.aitestpro.backend.domain.enums.BugSeverity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateSubtaskRequest {

    @NotBlank
    @Size(max = 250)
    private String title;

    @Size(max = 20000)
    private String description;

    @NotNull
    private BugSeverity severity;

    @NotNull
    private BugPriority priority;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BugSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(BugSeverity severity) {
        this.severity = severity;
    }

    public BugPriority getPriority() {
        return priority;
    }

    public void setPriority(BugPriority priority) {
        this.priority = priority;
    }
}
