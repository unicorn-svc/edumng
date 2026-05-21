package com.unicorn.edumng.common.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;

@MappedSuperclass
public abstract class BaseVersionEntity extends BaseTimeEntity {

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    public Long getVersion() {
        return version;
    }

    public void increaseVersion() {
        this.version = this.version + 1;
    }
}
