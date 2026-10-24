package in.insightforge;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

public final class ApiServer {
    private static final ObjectMapper JSON = new ObjectMapper();

    private ApiServer() {}

    public static void start() throws Exception {
        Database.init();

        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 8080), 0
        );

        server.createContext("/api/ask", ApiServer::handleAsk);
        server.start();

        System.out.println("\n=== InsightForge API ===");
        System.out.println("API running at http://localhost:8080");
        System.out.println("Endpoint: POST http://localhost:8080/api/ask");
        System.out.println("Keep this terminal open while using the UI.");
    }

    private static void handleAsk(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, error("Use POST for this endpoint."));
            return;
        }

        try {
            byte[] body = exchange.getRequestBody().readNBytes(100_001);
            if (body.length > 100_000) {
                sendJson(exchange, 413, error("Request is too large."));
                return;
            }

            JsonNode input = JSON.readTree(new String(body, StandardCharsets.UTF_8));
            String question = input == null ? "" : input.path("question").asText("").trim();

            if (question.isBlank()) {
                sendJson(exchange, 400, error("Please enter a question."));
                return;
            }

            if (question.length() > 2000) {
                sendJson(exchange, 400, error("Question must be 2000 characters or fewer."));
                return;
            }

            String sql = Agent.toSql(question);
            List<Map<String, Object>> rows = Database.queryReadOnly(sql);

            ObjectNode result = JSON.createObjectNode();
            result.put("success", true);
            result.put("question", question);
            result.put("sql", sql);
            result.put("answer", Agent.formatAnswer(question, rows));
            result.put("rowCount", rows.size());
            result.set("rows", JSON.valueToTree(rows));

            sendJson(exchange, 200, result);

        } catch (Exception e) {
            sendJson(exchange, 400, error(
                e.getMessage() == null ? "Could not process this question." : e.getMessage()
            ));
        }
    }

    private static ObjectNode error(String message) {
        ObjectNode result = JSON.createObjectNode();
        result.put("success", false);
        result.put("error", message);
        return result;
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
    }

    private static void sendJson(
        HttpExchange exchange, int status, ObjectNode result
    ) throws IOException {
        byte[] response = JSON.writeValueAsBytes(result);
        exchange.sendResponseHeaders(status, response.length);
        try (var output = exchange.getResponseBody()) {
            output.write(response);
        }
    }
}