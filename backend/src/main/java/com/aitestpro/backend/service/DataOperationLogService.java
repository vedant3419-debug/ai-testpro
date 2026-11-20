package com.aitestpro.backend.service;

import com.aitestpro.backend.domain.DataOperationLog;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.DataOperationType;
import com.aitestpro.backend.dto.datamanagement.DataOperationLogResponse;
import com.aitestpro.backend.repository.DataOperationLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DataOperationLogService {

    private final DataOperationLogRepository repository;

    public DataOperationLogService(DataOperationLogRepository repository) {
        this.repository = repository;
    }

    public void record(
            String recordType,
            Long recordId,
            String recordName,
            DataOperationType operation,
            User performedBy,
            String details
    ) {
        repository.save(new DataOperationLog(
                recordType,
                recordId,
                recordName,
                operation,
                performedBy,
                details
        ));
    }

    @Transactional(readOnly = true)
    public List<DataOperationLogResponse> listRecent() {
        return repository.findTop100ByOrderByCreatedAtDesc()
                .stream()
                .map(DataOperationLogResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DataOperationLog findLatest() {
        return repository.findFirstByOrderByCreatedAtDesc().orElse(null);
    }
}
