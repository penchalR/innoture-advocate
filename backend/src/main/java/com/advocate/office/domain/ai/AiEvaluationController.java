package com.advocate.office.domain.ai;

import com.advocate.office.common.AuthContext;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@Profile("!gcp & !prod & !production & !staging")
@RequestMapping("/api/v1/ai")
class AiEvaluationController {
    private final AuthContext auth;
    private final AiGeneration generation;
    AiEvaluationController(AuthContext auth, AiGeneration generation) { this.auth = auth; this.generation = generation; }

    @PostMapping("/evaluations/{task}")
    @PreAuthorize("hasAnyRole('ADMIN','ADVOCATE')")
    AiGeneration.Result evaluate(@PathVariable AiGeneration.Task task) {
        return generation.evaluate(auth.currentUser(), task);
    }
}
