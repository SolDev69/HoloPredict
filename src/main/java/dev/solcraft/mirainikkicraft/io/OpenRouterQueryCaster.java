package dev.solcraft.mirainikkicraft.io;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import dev.solcraft.mirainikkicraft.CSVProcessor;
import dev.solcraft.mirainikkicraft.FutureDiaryMod;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.diary.DiaryNode;
import dev.solcraft.mirainikkicraft.telemetry.TelemetryForPlayer;
import dev.solcraft.mirainikkicraft.telemetry.TelemetryManager;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

public class OpenRouterQueryCaster {

    private final DiaryArchetype archetype;
    public DiaryArchetype getArchetype() {
        return archetype;
    }
    private static OpenRouterQueryCaster instance;
    public static OpenRouterQueryCaster getInstance(TelemetryForPlayer telemetryForPlayer) {
        return Objects.requireNonNullElseGet(instance, () -> new OpenRouterQueryCaster(telemetryForPlayer));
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
    private final TelemetryForPlayer telemetryForPlayer;

    public String buildQuery() {
        StringBuilder builder = new StringBuilder();
        var header = """
        You are HOLON, an AI-powered Future Diary from Mirai Nikki.

        Analyze the following player telemetry:
        %s

        PREDICTION RULES:
        - Predictions must concern future events, not past events.
        - A prediction is not guaranteed to happen.
        - Predict an event within the next 10 Minecraft minutes.
        
        Here is your diary type and what you will be predicting:
        
        %s
        
        DIARY FORMAT:
        - Use first-person perspective, as if written by the player.
        - Use past tense, describing the predicted future as a memory.
        - Keep the entry short, preferably one sentence.
        - Use the provided Minecraft clock to determine the timestamp.
        - Do not include explanations, reasoning, or AI commentary.

        EXAMPLE ENTRIES:
        """.formatted(telemetryForPlayer.collectTelemetry(), DiaryHandling.map.get(telemetryForPlayer.getPlayer()));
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

        for (var tree : examples.subList(
                0, Math.min(5, examples.size()))) {

            builder.append("\nPREDICTION TREE:\n");

            tree.stream()
                    .sorted(Comparator.comparingInt(DiaryNode::nodeIndex))
                    .forEach(node -> {
                        builder.append(String.format(
                                "Node %d | Parent %d | Distance from DEAD END: %d | [%s] %s%n",
                                node.nodeIndex(),
                                node.parentIndex(),
                                node.distanceFromDeadEnd(),
                                node.timestamp(),
                                node.text()
                        ));
                    });
        }
        var tail = String.format(
                """   
                FORMAT: 
                Format the diary entries like             
                '[AB:CD] ENTRY'
                Where AB:CD represents the time.
                
                DEAD ENDS: 
                If the player's predicted future includes their death,
                append the exact marker DEAD_END to the fatal entry.
                
                Do not generate a DEAD_END unless the available telemetry
                indicates a credible risk of death.
                
                A DEAD_END represents the most likely future if the
                player continues their current course of action.
                
                If a DEAD_END is predicted, do not generate any further diary entries.
                
                Predictions may change when the player's circumstances change.
                
                DEAD END VALIDATION:
                - Only append DEAD_END if the entry explicitly describes
                  the player's death.
                - Encountering hostile entities is NOT a DEAD END.
                - Taking damage is NOT a DEAD END.
                - Being in a dangerous environment is NOT a DEAD END.
                - A possible fatal branch does not mean that death is
                  the most likely outcome.
                - Prefer nonfatal outcomes when there is insufficient
                  evidence to predict death.
                - A DEAD END must be supported by current telemetry,
                  not merely by the provided example trees.
                
                OUTPUT:
                Return %s diary entries seperated by the word "SEPERATOR"
                """,
                archetype.getDiaryEntryCount());
        var output = builder.append(tail).toString();
        System.out.println(output);
        return output;
    }

    public OpenRouterQueryCaster(TelemetryForPlayer telemetryForPlayer) {
        this.telemetryForPlayer = telemetryForPlayer;
        this.archetype = telemetryForPlayer.getArchetype();
        instance = this;
    }

    public String wrapFormatQuery() {
        try {
            var result = query();
//            if (result == null) {
//                return ;
//            }
            return formatPrediction(result);
        } catch (IOException e) {
            return e.getMessage();
        }
    }

    public String query() throws IOException {
        if (!FutureDiaryMod.instance.isAIAvailable()) {
            return null;
        } else {
            HashMap<String, Object> map = new HashMap<>();
            String query = buildQuery();
            map.put("model", "openai/gpt-4o-mini");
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

                String response = new String(
                        input.readAllBytes(),
                        StandardCharsets.UTF_8
                );

                return response;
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
}
