package dev.solcraft.mirainikkicraft;

import dev.solcraft.mirainikkicraft.diary.DiaryHandling;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class CSVProcessor {

    private final String dataset;
    private static final String holon_dataset = new CSVProcessor().dataset;
    private CSVProcessor() {
        this.dataset = "holon_dataset.csv";
    }


    public static List<String> getEntries() throws IOException {
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve(holon_dataset));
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

    public static List<String> getEntries(DiaryHandling.DiaryArchetypes archetype) throws IOException {
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve(holon_dataset));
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

    public static List<String> getEntries(int threatLevel) throws IOException {
        List<String> entries = new ArrayList<>();
        try (
                Reader configReader = Files.newBufferedReader(FabricLoader.getInstance().getConfigDir().resolve(holon_dataset));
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

