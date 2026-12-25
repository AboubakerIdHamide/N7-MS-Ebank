package net.sdia.app.ebankbot.controllers;

import net.sdia.app.ebankbot.agents.EbankAIAgent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class EbankChatbotController {
    private final EbankAIAgent ebankAIAgent;

    public EbankChatbotController(EbankAIAgent ebankAIAgent) {
        this.ebankAIAgent = ebankAIAgent;
    }

    @org.springframework.security.access.prepost.PreAuthorize("hasAuthority('ADVISER')")
    @GetMapping("/chat")
    public String chat(@RequestParam(defaultValue = "Bonjour") String query, java.security.Principal principal) {
        return ebankAIAgent.chat(query, "web:" + principal.getName());
    }
}
