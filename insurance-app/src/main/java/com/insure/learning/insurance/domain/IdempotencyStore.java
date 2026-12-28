package com.insure.learning.insurance.domain;

import java.util.Optional;

public interface IdempotencyStore {
    record Entry(String fingerprint, PolicyApplication application) {}
    Optional<Entry> find(String key);
    /** 返回已有记录；成功登记则返回 Optional.empty()。 */
    Optional<Entry> putIfAbsent(String key, Entry entry);
}
