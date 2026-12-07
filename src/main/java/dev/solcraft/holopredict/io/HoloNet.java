package dev.solcraft.holopredict.io;
import com.google.gson.Gson;
import com.google.gson.JsonParser;
import dev.solcraft.holopredict.CSVProcessor;
import dev.solcraft.holopredict.HoloPredictEntrypoint;
import dev.solcraft.holopredict.diary.BaseDiary;
import dev.solcraft.holopredict.diary.DiaryNode;
import dev.solcraft.holopredict.items.ModComponents;
import dev.solcraft.holopredict.utilities.telemetry.PlayerTelemetry;
import dev.solcraft.holopredict.utilities.Helper;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

import static dev.solcraft.holopredict.HoloPredictEntrypoint.archetypeRegistry;
import static dev.solcraft.holopredict.diary.DiaryArchetypes.ADMIN_ARCHETYPE;
import static dev.solcraft.holopredict.diary.DiaryArchetypes.ADVENTURE_ARCHETYPE;

public class HoloNet {
    public static final String Caster = "Blaster";
    public static final String MODEL = "stealth/tinsel-alpha"; // TODO: Make this configurable
    private final BaseDiary archetype;
    public BaseDiary getArchetype() {
        return archetype;
    }
    private static String formatPrediction(String response)
            throws IOException {

        var root = JsonParser.parseString(response).getAsJsonObject();
        var choices = root.getAsJsonArray("choices");

        if (choices == null || choices.isEmpty()) {
            throw new IOException(
                    "OpenRouter returned no choices: " + root
            );
        }

        var choice = choices.get(0).getAsJsonObject();
        var message = choice.getAsJsonObject("message");
        var content = message == null ? null : message.get("content");

        if (content == null || content.isJsonNull()) {
            throw new IOException(
                    "OpenRouter returned null content: " + root
            );
        }

        String prediction = content.getAsString();

        if (prediction.isBlank()) {
            throw new IOException("OpenRouter returned empty content");
        }

        return prediction;
    }

//    private final TelemetryManager telemetryManager = FutureDiaryMod.telemetryManager;
    private final PlayerTelemetry playerTelemetry;

    public String buildPrompt() {
        StringBuilder builder = new StringBuilder();

        if (playerTelemetry == null) {
            throw new RuntimeException("Player telemetry uninitialized");
        }

        var header = """
            You are HOLON, an AI-powered Future Diary from Mirai Nikki.
            PLAYER TELEMETRY:
            %s
            DIARY ARCHETYPE:
            %s
            PREDICTION RULES:
            - Predict plausible future events within the next 60 Minecraft seconds.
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

        if (archetype.getArchetype() != ADMIN_ARCHETYPE) {
            try {
                entries = CSVProcessor.getInstance()
                        .getEntries(archetype.getArchetype());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        } else {
            try {
                entries = CSVProcessor.getInstance().getAllEntries();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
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
            - DEAD_END represents a predicted future in which the diary owner dies.
            - Predict a DEAD_END when continuing the player's current course of
              action could realistically result in imminent death.
            - Consider health, armor, weapons, recent damage, hostile mobs,
              enemy proximity, and opportunities for escape.
            - Multiple simultaneous threats significantly increase fatality risk.
            - Low health combined with an active threat strongly favors a DEAD_END.
            - Do not require death to be inevitable.
            - Do not assume the player will successfully evade every threat.
            - Mere proximity to a hostile mob does not justify a DEAD_END.
            - Only append DEAD_END to an entry explicitly describing death.
            - Stop generating entries after a DEAD_END.
            - A DEAD_END may be prevented by the player changing their actions.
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

    /**
     * @author Mike
     * @param playerTelemetry
     * @param stack
     */
    public HoloNet(PlayerTelemetry playerTelemetry, ItemStack stack) {
        this.playerTelemetry = playerTelemetry;
        this.archetype = archetypeRegistry.get(
                stack.getOrDefault(ModComponents.DIARY_ARCHETYPE, ADVENTURE_ARCHETYPE)
        );
    }

    public HoloNet(PlayerTelemetry playerTelemetry) {
        this.playerTelemetry = playerTelemetry;
        this.archetype = archetypeRegistry.get(ADVENTURE_ARCHETYPE);
    }

    public String query(String query) throws IOException {
        if (!HoloPredictEntrypoint.instance.isAIAvailable()) {
            return null;
        } else {
            HashMap<String, Object> map = new HashMap<>();
            map.put("model", MODEL);
//            map.put("max_tokens", 1024);
//            map.put("reasoning", Map.of("effort", "none"));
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
            con.setRequestProperty("Authorization", "Bearer " + HoloPredictEntrypoint.instance.getToken());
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
