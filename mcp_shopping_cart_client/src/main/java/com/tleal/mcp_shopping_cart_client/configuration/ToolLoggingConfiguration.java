package com.tleal.mcp_shopping_cart_client.configuration;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;

@Configuration
public class ToolLoggingConfiguration {

  @Bean
  public ApplicationRunner logDiscoveredTools(SyncMcpToolCallbackProvider toolCallbackprovider) {
      return args -> {
          System.out.println("Discovered MCP tools: ");

          for (var tool : toolCallbackprovider.getToolCallbacks()) {
              var definition = tool.getToolDefinition();

              System.out.println(" - " + definition.name() + ": " + definition.description());
          }
      };
  }
}
