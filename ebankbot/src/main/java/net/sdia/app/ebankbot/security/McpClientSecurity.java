package net.sdia.app.ebankbot.security;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.client.*;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;

@Configuration
public class McpClientSecurity {
    @Bean
    OAuth2AuthorizedClientManager mcpAuthorizedClientManager(ClientRegistrationRepository registrations,
                                                            OAuth2AuthorizedClientService service) {
        var manager = new AuthorizedClientServiceOAuth2AuthorizedClientManager(registrations, service);
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder().clientCredentials().build());
        return manager;
    }

    @Bean
    McpSyncHttpClientRequestCustomizer mcpBearerToken(OAuth2AuthorizedClientManager manager) {
        return (request, method, uri, body, context) -> {
            var client = manager.authorize(OAuth2AuthorizeRequest.withClientRegistrationId("mcp")
                    .principal("ebankbot").build());
            if (client == null) throw new IllegalStateException("MCP service authentication failed");
            request.setHeader("Authorization", "Bearer " + client.getAccessToken().getTokenValue());
        };
    }
}
