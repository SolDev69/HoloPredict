package dev.solcraft.mirainikkicraft.io;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import dev.solcraft.mirainikkicraft.CSVProcessor;
import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryNode;
import dev.solcraft.mirainikkicraft.telemetry.PlayerTelemetry;
import dev.solcraft.mirainikkicraft.utilities.Helper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public class OpenRouterQueryCaster {
    public static final String Caster = "Blaster";

    private final DiaryArchetype archetype;
    public DiaryArchetype getArchetype() {
        return archetype;
    }
    private static String formatPrediction(String response) {
        var root = JsonParser.parseString(response).getAsJsonObject();

        return root
                .getAsJsonArray("choices")
                .get(0)
                .getAsJsonObject()
                .getAsJsonObject("message")
                .get("content")
                .getAsString();
    }

//    private final TelemetryManager telemetryManager = FutureDiaryMod.telemetryManager;
    private final PlayerTelemetry playerTelemetry;

    public String buildPrompt() {
        StringBuilder builder = new StringBuilder();

        var header = """
            You are HOLON, an AI-powered Future Diary from Mirai Nikki.
            PLAYER TELEMETRY:
            %s
            DIARY ARCHETYPE:
            %s
            PREDICTION RULES:
            - Predict plausible future events within the next 30 Minecraft seconds.
            - Predictions are not guaranteed and may change with circumstances.
            - Write in first-person, past tense, as if recalling the predicted future.
            - Keep each entry concise, preferably one sentence.
            - Determine timestamps using the provided Minecraft clock.
            - Do not include explanations, reasoning, or AI commentary.
            EXAMPLE PREDICTION TREES:
            """.formatted(
                playerTelemetry.collectTelemetry(),
                archetype.getInstruction()
        );

        builder.append(header);

        List<DiaryNode> entries;

        try {
            entries = CSVProcessor.getInstance()
                    .getEntries(archetype.getArchetype());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        var trees = entries.stream()
                .collect(Collectors.groupingBy(DiaryNode::day));

        var examples = new ArrayList<>(trees.values());

        Collections.shuffle(examples);

        builder.append("Node | Parent | Distance from DEAD END | Entry\n");

        for (var tree : examples.subList(
                0, Math.min(3, examples.size()))) {

            builder.append("TREE:\n");

            tree.stream()
                    .sorted(Comparator.comparingInt(DiaryNode::nodeIndex))
                    .forEach(node -> {
                        builder.append(String.format(
                                "%d | %d | %d | [%s] %s%n",
                                node.nodeIndex(),
                                node.parentIndex(),
                                node.distanceFromDeadEnd(),
                                node.timestamp(),
                                node.text()
                        ));
                    });
        }

        var tail = """
            DEAD END RULES:
            - DEAD_END represents a predicted event where the diary owner dies.
            - Only append DEAD_END if the entry explicitly describes death.
            - Death must be a credible outcome supported by current telemetry.
            - Hostile encounters, damage, and dangerous environments alone are not DEAD_END events.
            - A possible fatal branch does not imply a likely fatal outcome.
            - Prefer nonfatal outcomes when evidence is insufficient.
            - Never predict death solely because an example contains a fatal branch.
            - Stop generating entries after a DEAD_END.
            PLAYER VALIDATION:
            - Mention at least one nearby player if any are detected.
            - Never invent player names or copy names from examples.
            - Proximity alone does not imply hostility.
            OUTPUT:
            - Return %d entries unless a DEAD_END terminates the sequence earlier.
            - Format each entry as [HH:MM] followed by the prediction.
            - Separate entries using the exact delimiter %s.
            - Output only the diary entries.
            """.formatted(archetype.getDiaryEntryCount(), Helper.SEPERATION_STRING);

        var output = builder.append(tail).toString();

        System.out.println(output);
        return output;
    }

    public OpenRouterQueryCaster(PlayerTelemetry playerTelemetry) {
        this.playerTelemetry = playerTelemetry;
        this.archetype = playerTelemetry.getArchetype();
    }

    public String query(String query) throws IOException {
        if (!FutureDiaryMod.instance.isAIAvailable()) {
            return null;
        } else {
            HashMap<String, Object> map = new HashMap<>();
            map.put("model", "openai/gpt-6-luna");
            map.put("max_tokens", 256);
            HashMap<String, String> messages = new HashMap<>();
            messages.put("role", "user");
            messages.put("content", query);
            map.put("messages", List.of(messages));
            String json = new Gson().toJson(map);
            URL url;
            try {
                url = new URL("https://openrouter.ai/api/v1/chat/completions");
            } catch (MalformedURLException malformedURLException) {
                return malformedURLException.getLocalizedMessage();
            }
            HttpURLConnection con = (HttpURLConnection) url.openConnection();
            con.setConnectTimeout(10_000);
            con.setReadTimeout(60_000);
//            con.setRequestProperty("Body", "{\"max_tokens\":256}");
            con.setRequestProperty("Authorization", "Bearer " + FutureDiaryMod.instance.getToken());
            con.setRequestProperty("Content-Type", "application/json");
            con.setRequestMethod("POST");
            con.setDoOutput(true);

            try (var output = con.getOutputStream()) {
                output.write(json.getBytes(StandardCharsets.UTF_8));
            }

            int status = con.getResponseCode();

            try (var input = status >= 400
                    ? con.getErrorStream()
                    : con.getInputStream()) {

                String response = input == null
                        ? ""
                        : new String(
                        input.readAllBytes(),
                        StandardCharsets.UTF_8
                );

                if (status >= 400) {
                    throw new IOException(
                            "OpenRouter HTTP " + status + ": " + response
                    );
                }

                return response;
            } finally {
                con.disconnect();
            }
        }
    }

//    public static String castQuery() {
//        var tel = instance.telemetryManager.telemetry.get(instance.telemetryForPlayer.getPlayer());
//
//        FutureDiaryMod.instance.logger.info(
//                "Player: {}, Telemetry exists: {}, Level: {}",
//                instance.telemetryForPlayer.getPlayer().getName().getString(),
//                tel != null,
//                instance.telemetryForPlayer.getPlayer().level().dimension()
//        );
//
//        String response = "FAIL ";
//        try {
//            response = instance.query();
//        } catch (IOException | NullPointerException e) {
//            response += e.getMessage();
//        }
//        if (response == null) {
//            return "AI disabled";
//        }
//        return formatPrediction(response);
//    }

    public String query() throws IOException {
        return query(buildPrompt());
    }

    public String wrapFormatQuery() {
        return wrapFormatQuery(buildPrompt());
    }

    public String wrapFormatQuery(String prompt) {
        try {
            return formatPrediction(query(prompt));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
