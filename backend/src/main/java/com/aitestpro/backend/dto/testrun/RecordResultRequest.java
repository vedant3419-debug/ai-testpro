package com.aitestpro.backend.dto.testrun;

import com.aitestpro.backend.domain.enums.ResultStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class RecordResultRequest {

    @NotNull
    private ResultStatus status;

    @Size(max = 20000)
    private String actualResult;

    public ResultStatus getStatus() {
        return status;
    }

    public void setStatus(ResultStatus status) {
        this.status = status;
    }

    public String getActualResult() {
        return actualResult;
    }

    public void setActualResult(String actualResult) {
        this.actualResult = actualResult;
    }
}
