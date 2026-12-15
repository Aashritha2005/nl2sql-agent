package com.aashritha.nl2sql.model;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Local model through Spring AI's Ollama starter. Active when nl2sql.model=ollama.
 * Spring AI builds the chat model from spring.ai.ollama.* properties.
 */
@Component
@ConditionalOnProperty(name = "nl2sql.model", havingValue = "ollama", matchIfMissing = true)
public class OllamaSqlModelClient implements SqlModelClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaSqlModelClient.class);

    private final ChatClient chatClient;

    public OllamaSqlModelClient(ChatModel chatModel) {
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    @Override
    public String generateSql(String question, String schema) {
        try {
            String content = chatClient.prompt()
                    .system(Prompts.system(schema))
                    .user(question)
                    .call()
                    .content();
            if (content == null || content.isBlank()) {
                throw new ModelUnavailableException("The model returned nothing for this question.");
            }
            return content;
        } catch (ModelUnavailableException e) {
            throw e;
        } catch (RuntimeException e) {
            log.warn("Ollama call failed", e);
            throw new ModelUnavailableException(
                    "Could not reach the local Ollama model. Start Ollama and pull the model first "
                            + "(see the README), or run with --nl2sql.model=stub.", e);
        }
    }

    @Override
    public String name() {
        return "ollama";
    }
}
