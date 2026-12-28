package com.insure.learning.insurance.domain;

import java.util.Optional;

public interface PolicyApplicationStore {
    void save(PolicyApplication application);
    Optional<PolicyApplication> findByApplicationNo(String applicationNo);
}
