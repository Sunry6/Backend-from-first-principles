package com.insure.learning.insurance.application;

import com.insure.learning.insurance.domain.IdempotencyStore;
import com.insure.learning.insurance.domain.PolicyApplication;
import com.insure.learning.insurance.domain.PolicyApplicationStore;
import java.time.Clock;
import org.springframework.stereotype.Service;

@Service
public class SubmitPolicyApplicationUseCase {
    private final PolicyApplicationStore applications;
    private final IdempotencyStore idempotency;
    private final Clock clock;

    public SubmitPolicyApplicationUseCase(PolicyApplicationStore applications, IdempotencyStore idempotency, Clock clock) {
        this.applications = applications;
        this.idempotency = idempotency;
        this.clock = clock;
    }

    public record Result(PolicyApplication application, boolean replayed) {}

    public synchronized Result submit(String idempotencyKey, SubmitPolicyApplicationCommand cmd) {
        // TODO(student): 1. null / 空白键抛 MissingIdempotencyKeyException（400）。
        // 2. 构造 Money（CNY）；用规范化后的两位小数、日期、险种和申请人编码生成稳定摘要。
        //    可采用长度前缀字段编码 + UTF-8 + SHA-256；不能用 Map.toString 或浮点值。
        // 3. 查 idempotency.find：摘要相同返回已有 application + replayed=true；不同抛冲突异常（409）。
        // 4. 创建不可变 PolicyApplication：教学假设 DRAFT、APP-UUID、clock.instant()。
        // 5. applications.save 和 idempotency.putIfAbsent 登记结果，返回 replayed=false。
        // 此 synchronized 仅覆盖单 JVM 单用例实例；两张内存 Map 不具备持久事务语义。
        // Stage 1 仅机制练习；Stage 2 必须替换为 PolarDB PG UNIQUE + 同事务原子登记 / 落库。
        // 事务内禁止远程 RPC / MQ；本章不实现真实扣款、核保或生产级幂等。
        return null; // 明确的练习占位：Controller 返回 501，使验收测试以断言失败呈现 Red。
    }
}
