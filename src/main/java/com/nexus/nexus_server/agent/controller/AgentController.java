
package com.nexus.nexus_server.agent.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('AGENT')")
    public String getAgentDashboard() {
        return "Welcome to Agent Dashboard";
    }
}
