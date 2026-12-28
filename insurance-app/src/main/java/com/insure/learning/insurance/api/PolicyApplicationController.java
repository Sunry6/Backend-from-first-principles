package com.insure.learning.insurance.api;

import com.insure.learning.insurance.application.SubmitPolicyApplicationCommand;
import com.insure.learning.insurance.application.SubmitPolicyApplicationUseCase;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/applications")
public class PolicyApplicationController {
    private final SubmitPolicyApplicationUseCase submit;

    public PolicyApplicationController(SubmitPolicyApplicationUseCase submit) { this.submit = submit; }

    @PostMapping
    ResponseEntity<PolicyApplicationResponse> create(
            @RequestHeader(name = "Idempotency-Key", required = false) String key,
            @Valid @RequestBody PolicyApplicationRequest request) {
        var result = submit.submit(key, new SubmitPolicyApplicationCommand(request.planCode(), request.sumInsured(),
                request.effectiveDate(), request.applicantCode()));
        if (result == null) return ResponseEntity.status(501).build(); // 用例尚未完成，非生产分支。
        var response = PolicyApplicationResponse.from(result.application());
        return result.replayed() ? ResponseEntity.ok(response)
                : ResponseEntity.created(URI.create("/api/v1/applications/" + response.applicationNo())).body(response);
    }
}
