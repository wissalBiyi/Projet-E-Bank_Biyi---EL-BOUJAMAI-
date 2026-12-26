package net.biyi.ebankbot.telegram;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

/** Client MCP (Streamable HTTP, JSON-RPC) minimal, authentifié par OAuth 2.0 client credentials. */
@Component
public class CreditMcpClient {
    public static class ToolException extends RuntimeException {
        ToolException(String message) { super(message); }
    }

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ObjectMapper json = new ObjectMapper();
    @Value("${credit.mcp.url}") private String url;
    @Value("${credit.oauth.token-url}") private String tokenUrl;
    @Value("${credit.oauth.client-id}") private String clientId;
    @Value("${credit.oauth.client-secret}") private String clientSecret;

    public String call(String tool, Map<String, Object> arguments) throws Exception {
        String token = token();
        HttpResponse<String> init = post(token, null, Map.of("jsonrpc", "2.0", "id", 1, "method", "initialize",
                "params", Map.of("protocolVersion", "2025-03-26", "capabilities", Map.of(),
                        "clientInfo", Map.of("name", "ebank-bot", "version", "1.0"))));
        String session = init.headers().firstValue("Mcp-Session-Id").orElse(null);
        post(token, session, Map.of("jsonrpc", "2.0", "method", "notifications/initialized"));
        JsonNode reply = read(post(token, session, Map.of("jsonrpc", "2.0", "id", 2, "method", "tools/call",
                "params", Map.of("name", tool, "arguments", arguments))).body());
        if (reply.has("error")) throw new IllegalStateException(reply.path("error").toString());
        JsonNode result = reply.path("result");
        String text = result.path("content").path(0).path("text").asText();
        if (result.path("isError").asBoolean()) throw new ToolException(text);
        return text;
    }

    private String token() throws Exception {
        String form = "grant_type=client_credentials&client_id=" + enc(clientId) + "&client_secret=" + enc(clientSecret);
        HttpResponse<String> r = http.send(HttpRequest.newBuilder(URI.create(tokenUrl))
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() != 200) throw new IllegalStateException("Keycloak : " + r.statusCode());
        return json.readTree(r.body()).path("access_token").asText();
    }

    private HttpResponse<String> post(String token, String session, Object body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        if (session != null) b.header("Mcp-Session-Id", session);
        HttpResponse<String> r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        if (r.statusCode() >= 300) throw new IllegalStateException("MCP : " + r.statusCode());
        return r;
    }

    /** La réponse est soit du JSON, soit un flux SSE (lignes « data: »). */
    private JsonNode read(String body) throws Exception {
        if (body.stripLeading().startsWith("{")) return json.readTree(body);
        for (String line : body.split("\\R")) {
            if (line.startsWith("data:")) {
                JsonNode node = json.readTree(line.substring(5));
                if (node.has("result") || node.has("error")) return node;
            }
        }
        throw new IllegalStateException("Réponse MCP illisible");
    }

    private static String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
