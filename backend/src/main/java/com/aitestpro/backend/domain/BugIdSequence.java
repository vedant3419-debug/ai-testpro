package com.aitestpro.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "bug_id_sequence")
public class BugIdSequence {

    @Id
    private Integer id;

    @Column(name = "next_value", nullable = false)
    private long nextValue;

    protected BugIdSequence() {
    }

    public Integer getId() {
        return id;
    }

    public long getNextValue() {
        return nextValue;
    }

    public long allocateNext() {
        long allocated = nextValue;
        nextValue = nextValue + 1;
        return allocated;
    }
}
