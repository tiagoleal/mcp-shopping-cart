package com.tleal.mcp_shopping_cart;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import java.util.List;
import org.springframework.ai.support.ToolCallbacks;
import org.springframework.ai.tool.ToolCallback;
import com.tleal.mcp_shopping_cart.service.ShoppingCart;

@SpringBootApplication
public class McpShoppingCartApplication {

	public static void main(String[] args) {
		SpringApplication.run(McpShoppingCartApplication.class, args);
	}

	@Bean
	public List<ToolCallback> tools(ShoppingCart shoppingCart) {
		return List.of(ToolCallbacks.from(shoppingCart));
	}

}
