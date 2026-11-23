package dev.solcraft.mirainikkicraft.ai;
import com.google.gson.Gson;
import dev.solcraft.mirainikkicraft.FutureDiary;
import dev.solcraft.mirainikkicraft.diary.DiaryArchetype;
import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.telemetry.TelemetryForPlayer;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

public class OpenRouterQueryCaster {

    private String token = System.getenv("TOKEN");


//    private String buildQuery() {
//        StringBuilder builder = new StringBuilder();
//        builder.append("You are a system that predicts the players actions based on the supplied parameters. Based on this prediction, ");
//        builder.append(/* Prediction type: TODO multiple diary types */ "Predict if the player will run into a desert temple. ");
//        builder.append("One sentence.");
////        builder.append("For debugging purposes, attach player info to your response. " +
////                "Please inform me if the following is empty."
////        );
//        builder.append("The player info you will use is the following: ");
//        builder.append(FutureDiary.instance.compileTelemetry());
//        builder.append("Format your response as if coming from a diary entry from the player.");
//        return builder.toString();
//    }

    private final TelemetryForPlayer telemetryForPlayer;
    private String buildQuery() throws IOException {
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
        - Write exactly ONE diary entry.
        - Use first-person perspective, as if written by the player.
        - Use past tense, describing the predicted future as a memory.
        - Keep the entry short, preferably one sentence.
        - Use the provided Minecraft clock to determine the timestamp.
        - Do not include explanations, reasoning, or AI commentary.

        EXAMPLE ENTRIES:
        """.formatted(telemetryForPlayer.collectTelemetry(), DiaryHandling.map.get(telemetryForPlayer.getPlayer()));
        builder.append(header);
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve("holon_dataset_archetype_discovery.csv"));
                CSVParser parser = CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(configReader)
        ) {
            for (CSVRecord record : parser) {
                entries.add(record.get("text"));
            }
        }
        Collections.shuffle(entries);

        List<String> examples = entries.subList(
                0,
                Math.min(5, entries.size())
        );

        builder.append(String.join("\n", examples));
        var tail = """                
                OUTPUT:
                Return only the diary entry.
                """;
        var output = builder.append(tail).toString();
        System.out.println(output);
        return output;
    }

    public OpenRouterQueryCaster(TelemetryForPlayer telemetryForPlayer) {
        this.telemetryForPlayer = telemetryForPlayer;
    }

    public String castQuery(DiaryHandling.DiaryArchetypes diary) throws IOException {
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
        con.setRequestProperty("Authorization", "Bearer " + token);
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
