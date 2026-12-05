package dev.solcraft.mirainikkicraft;

import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import dev.solcraft.mirainikkicraft.diary.DiaryNode;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CSVProcessor {

    private final String dataset;
    private final Path holonDataPath;
    private static CSVProcessor instance = new CSVProcessor();
    public static CSVProcessor getInstance() {
        return instance;
    }


    private Path buildPath() {
        if (FabricLoader.getInstance().isDevelopmentEnvironment())
            return FabricLoader.getInstance().getGameDir().resolve(String.format("../datasets/%s", dataset)).normalize();
        else
            return FabricLoader.getInstance().getGameDir().resolve(String.format("datasets/%s", dataset)).normalize();
    }

    private CSVProcessor() {
        this.dataset = "mnc_branch_predictions.csv";
        this.holonDataPath = buildPath();
    }


    public List<String> getEntries() throws IOException {
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(holonDataPath);
                CSVParser parser = CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(configReader)
        ) {
            for (CSVRecord record : parser) {
                if (Integer.parseInt(record.get("dead_end")) < 2)
                    entries.add(record.get("text"));
            }
        }
        return entries;
    }

    public List<DiaryNode> getEntries(
            DiaryHandling.DiaryArchetypes archetype
    ) throws IOException {

        List<DiaryNode> entries = new ArrayList<>();

        try (
                Reader configReader = Files.newBufferedReader(holonDataPath);
                CSVParser parser = CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(configReader)
        ) {
            for (CSVRecord record : parser) {
                if (!archetype.toString().equals(record.get("archetype")))
                    continue;

                entries.add(new DiaryNode(
                        Integer.parseInt(record.get("day")),
                        record.get("timestamp"),
                        record.get("text"),
                        Integer.parseInt(record.get("distance_from_dead_end")),
                        archetype,
                        Integer.parseInt(record.get("node_index"))
                ));
            }
        }

        return entries;
    }

    public List<DiaryNode> getBranches(
            List<DiaryNode> entries,
            DiaryNode current
    ) {
        return entries.stream()
                .filter(node -> node.day() == current.day())
                .filter(node ->
                        node.nodeIndex() == current.leftChildIndex()
                                || node.nodeIndex() == current.rightChildIndex()
                )
                .toList();
    }

    public List<String> getEntries(int threatLevel) throws IOException {
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(holonDataPath);
                CSVParser parser = CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .get()
                        .parse(configReader)
        ) {
            for (CSVRecord record : parser) {
                if (Integer.parseInt(record.get("dead_end")) == threatLevel) entries.add(record.get("text"));
            }
        }
        return entries;
    }
}

