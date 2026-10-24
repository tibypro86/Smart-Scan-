package in.insightforge;

import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;

public final class Agent {
    private static final ObjectMapper JSON = new ObjectMapper();
    private Agent() {}

    public static String toSql(String question) throws Exception {
        String endpoint = System.getenv("OPENAI_BASE_URL");
        String model = System.getenv("OPENAI_MODEL");
        String key = System.getenv("OPENAI_API_KEY");
        if (endpoint != null && !endpoint.isBlank() && model != null && !model.isBlank()
                && key != null && !key.isBlank()) {
            return askModel(question, endpoint, model, key);
        }
        return templateSql(question);
    }

    private static String askModel(String question, String base, String model, String key) throws Exception {
        String url = base.replaceAll("/+$", "") + "/chat/completions";
        ObjectNode body = JSON.createObjectNode();
        body.put("model", model);
        body.put("temperature", 0);
        ArrayNode messages = body.putArray("messages");
        messages.addObject().put("role", "system").put("content",
            "You generate exactly one SQLite SELECT query, no markdown and no explanation. " +
            "Schema: " + Database.schema() + " Rules: only SELECT or WITH; never mutate data; " +
            "do not guess missing values; use NULL checks for missing values; limit output to 100 rows. " +
            "If the question requires unsupported future prediction, return exactly CANNOT_ANSWER.");
        messages.addObject().put("role", "user").put("content", question);
        HttpRequest req = HttpRequest.newBuilder(URI.create(url))
            .timeout(Duration.ofSeconds(45))
            .header("Authorization", "Bearer " + key)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body))).build();
        HttpResponse<String> response = HttpClient.newHttpClient()
            .send(req, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() < 200 || response.statusCode() >= 300)
            throw new IllegalStateException("Model API returned HTTP " + response.statusCode());
        JsonNode root = JSON.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText("").trim();
        content = content.replaceAll("(?s)^```(?:sql)?\\s*", "").replaceAll("(?s)\\s*```$", "").trim();
        if (content.equals("CANNOT_ANSWER")) throw new IllegalArgumentException("This question needs unsupported prediction or extra data.");
        if (content.contains("\n")) content = content.split("\n")[0].trim();
        if (content.endsWith(";")) content = content.substring(0, content.length() - 1).trim();
        if (!(content.toLowerCase(Locale.ROOT).startsWith("select ")
              || content.toLowerCase(Locale.ROOT).startsWith("with ")))
            throw new IllegalArgumentException("Model did not return a safe SELECT query.");
        return content;
    }

    private static String templateSql(String q) {
        String x = q.toLowerCase(Locale.ROOT);
        if (x.contains("missing") || x.contains("null") || x.contains("incomplete"))
            return "SELECT school_id, school_name, year, enrolled, attendance_pct FROM school_enrolment WHERE enrolled IS NULL OR attendance_pct IS NULL LIMIT 100";
        if (x.contains("duplicate") || x.contains("duplicated"))
            return "SELECT school_id, school_name, year, enrolled, attendance_pct, COUNT(*) AS copies FROM school_enrolment GROUP BY school_id, school_name, year, enrolled, attendance_pct HAVING COUNT(*) > 1 LIMIT 100";
        if (x.contains("fall") || x.contains("declin") || x.contains("decreas"))
            return "SELECT school_name, MIN(CASE WHEN year=2022 THEN enrolled END) AS enrolled_2022, MAX(CASE WHEN year=2024 THEN enrolled END) AS enrolled_2024 FROM school_enrolment WHERE enrolled IS NOT NULL GROUP BY school_id, school_name HAVING enrolled_2024 < enrolled_2022 ORDER BY school_name LIMIT 100";
        if (x.contains("average") || x.contains("avg"))
            return "SELECT district, ROUND(AVG(enrolled), 2) AS average_enrolment FROM school_enrolment WHERE enrolled IS NOT NULL GROUP BY district ORDER BY average_enrolment DESC LIMIT 100";
        if (x.contains("all") || x.contains("show") || x.contains("list") || x.contains("records"))
            return "SELECT * FROM school_enrolment LIMIT 100";
        if (x.contains("forecast") || x.contains("predict") || x.contains("future"))
            throw new IllegalArgumentException("This demo has no forecasting model; it won't invent future numbers.");
        throw new IllegalArgumentException("No model API configured and this question doesn't match the demo's supported patterns. Configure an eligible open-weight model endpoint or try: missing values, duplicates, falling enrolment, average enrolment by district, show all records.");
    }

    public static String formatAnswer(String question, List<Map<String, Object>> rows) {
        if (rows.isEmpty()) return "No matching records found.";
        StringBuilder b = new StringBuilder("Found " + rows.size() + " row(s):\n");
        int shown = Math.min(rows.size(), 12);
        for (int i = 0; i < shown; i++) b.append("  ").append(rows.get(i)).append('\n');
        if (rows.size() > shown) b.append("  ... (showing first ").append(shown).append(")\n");
        return b.toString();
    }
}
