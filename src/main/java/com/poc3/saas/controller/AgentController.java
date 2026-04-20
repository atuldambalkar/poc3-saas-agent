package com.poc3.saas.controller;

import com.poc3.saas.model.AgentRequest;
import com.poc3.saas.model.AgentResponse;
import com.poc3.saas.service.AgentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AgentController {

    private final AgentService agentService;

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/query")
    public AgentResponse query(@RequestBody AgentRequest request) {
        return agentService.process(request);
    }
}
