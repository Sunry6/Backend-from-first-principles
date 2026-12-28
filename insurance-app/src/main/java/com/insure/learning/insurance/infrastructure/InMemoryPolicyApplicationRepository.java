package com.insure.learning.insurance.infrastructure;

import com.insure.learning.insurance.domain.*;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

/** 仅 Stage 1：线程安全不等于跨 Map 原子事务，进程重启即丢失数据。 */
@Repository
public class InMemoryPolicyApplicationRepository implements PolicyApplicationStore, IdempotencyStore {
    private final ConcurrentHashMap<String, PolicyApplication> applications = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Entry> idempotency = new ConcurrentHashMap<>();

    @Override public void save(PolicyApplication application) {
        if (applications.putIfAbsent(application.applicationNo(), application) != null) {
            throw new IllegalArgumentException("申请编号已存在");
        }
    }
    @Override public Optional<PolicyApplication> findByApplicationNo(String no) {
        return Optional.ofNullable(applications.get(no));
    }
    @Override public Optional<Entry> find(String key) { return Optional.ofNullable(idempotency.get(key)); }
    @Override public Optional<Entry> putIfAbsent(String key, Entry entry) {
        return Optional.ofNullable(idempotency.putIfAbsent(key, entry));
    }
}
