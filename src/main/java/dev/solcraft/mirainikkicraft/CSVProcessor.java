package dev.solcraft.mirainikkicraft;

import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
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
        this.dataset = "holon_dataset.csv";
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

    public List<String> getEntries(DiaryHandling.DiaryArchetypes archetype) throws IOException {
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
                if (archetype.toString().equals(record.get("archetype")))
                    if (Integer.parseInt(record.get("dead_end")) < 2)
                        entries.add(record.get("text"));
            }
        }
        return entries;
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

