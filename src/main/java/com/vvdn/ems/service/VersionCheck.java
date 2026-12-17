package com.vvdn.ems.service;

import com.vvdn.ems.model.BaseEntity;
import org.springframework.dao.OptimisticLockingFailureException;

final class VersionCheck {
    private VersionCheck() {}

    static void requireCurrent(BaseEntity entity, Long expected) {
        if (expected == null || !expected.equals(entity.getVersion())) {
            throw new OptimisticLockingFailureException("Stale record version");
        }
    }
}
