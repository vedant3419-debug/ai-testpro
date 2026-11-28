package com.aitestpro.backend.repository;

import com.aitestpro.backend.domain.BugIdSequence;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface BugIdSequenceRepository extends JpaRepository<BugIdSequence, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from BugIdSequence s where s.id = 1")
    Optional<BugIdSequence> lockSequence();
}
