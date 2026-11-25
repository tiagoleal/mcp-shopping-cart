package com.tleal.mcp_shopping_cart_client.configuration;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
public class ChatConfiguration {
  
  @Bean
  public ChatClient chatClient(ChatClient.Builder chatClientBuilder, SyncMcpToolCallbackProvider mcpTools) {
      return chatClientBuilder
          .defaultSystem("Welcome to the MCP Shopping Cart Client!")
          .defaultTools(mcpTools)
          .defaultAdvisors(new SimpleLoggerAdvisor())
          .build();
  }
}
