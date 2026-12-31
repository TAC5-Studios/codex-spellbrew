package com.tac5studios.codexspellbrew.config;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.tac5studios.codexspellbrew.CodexSpellbrew;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Reads a TOML file straight into memory, writing the default text first when the file is missing. */
public final class TomlFile {
    private final CommentedConfig config;

    private TomlFile(CommentedConfig config) {
        this.config = config;
    }

    /** Returns null (and logs why) when the file can't be read. */
    public static TomlFile load(Path file, String defaults) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, defaults, StandardCharsets.UTF_8);
            }
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                return new TomlFile(new TomlParser().parse(reader));
            }
        } catch (IOException | RuntimeException e) {
            CodexSpellbrew.LOGGER.error("Could not read {}: {}", file, e.getMessage());
            return null;
        }
    }

    public static TomlFile of(String text) {
        return new TomlFile(new TomlParser().parse(text));
    }

    public boolean getBool(String path, boolean fallback) {
        Object v = config.get(path);
        return v instanceof Boolean b ? b : fallback;
    }

    public int getInt(String path, int fallback, int min, int max) {
        Object v = config.get(path);
        if (v instanceof Number n) {
            return Math.max(min, Math.min(max, n.intValue()));
        }
        return fallback;
    }

    public String getString(String path, String fallback) {
        return config.get(path) instanceof String text ? text : fallback;
    }

    public List<String> getStrings(String path, List<String> fallback) {
        Object v = config.get(path);
        if (v instanceof List<?> list) {
            List<String> out = new ArrayList<>();
            for (Object o : list) {
                if (o instanceof String str) {
                    out.add(str);
                }
            }
            return out;
        }
        return fallback;
    }

    public double getNumber(String path, double fallback, double min, double max) {
        Object v = config.get(path);
        return v instanceof Number n ? Math.max(min, Math.min(max, n.doubleValue())) : fallback;
    }

    /** One number per level. */
    public double[] getNumbers(String path, double[] fallback, double min, double max) {
        Object v = config.get(path);
        if (!(v instanceof List<?> list) || list.isEmpty() || !list.stream().allMatch(Number.class::isInstance)) {
            return fallback;
        }
        return list.stream().mapToDouble(o -> Math.max(min, Math.min(max, ((Number) o).doubleValue()))).toArray();
    }

    /** A two-number range like [40, 50]; returns {min, max} clamped to lo..hi. */
    public int[] getRange(String path, int fallbackMin, int fallbackMax, int lo, int hi) {
        Object v = config.get(path);
        if (v instanceof List<?> list && list.size() == 2 && list.get(0) instanceof Number a && list.get(1) instanceof Number b) {
            int x = Math.max(lo, Math.min(hi, a.intValue()));
            int y = Math.max(lo, Math.min(hi, b.intValue()));
            return new int[]{Math.min(x, y), Math.max(x, y)};
        }
        return new int[]{fallbackMin, fallbackMax};
    }

    /** Every number, list of numbers and switch (1 or 0) in the file, by path. Nothing goes below zero. */
    public Map<String, double[]> numbers() {
        Map<String, double[]> out = new HashMap<>();
        collect(config, "", out);
        return out;
    }

    private static void collect(UnmodifiableConfig config, String base, Map<String, double[]> out) {
        for (UnmodifiableConfig.Entry entry : config.entrySet()) {
            Object value = entry.getValue();
            String path = base + entry.getKey();
            if (value instanceof UnmodifiableConfig inner) {
                collect(inner, path + ".", out);
            } else if (value instanceof Boolean on) {
                out.put(path, new double[]{on ? 1 : 0});
            } else if (value instanceof Number n) {
                out.put(path, new double[]{Math.max(0, n.doubleValue())});
            } else if (value instanceof List<?> list && list.stream().allMatch(Number.class::isInstance)) {
                out.put(path, list.stream().mapToDouble(o -> Math.max(0, ((Number) o).doubleValue())).toArray());
            }
        }
    }

    /** Adds the sections a newer version brought along to the end of a file written by an older one. */
    public void addMissing(Path file, String defaults) {
        StringBuilder missing = new StringBuilder();
        for (String block : defaults.split("(?m)^(?=\\[)")) {
            int end = block.indexOf(']');
            if (block.startsWith("[") && !(config.get(block.substring(1, end)) instanceof UnmodifiableConfig)) {
                // A heading in front of the next section isn't part of this one.
                missing.append('\n').append(block.replaceFirst("\\n\\n#[^\\n]*\\s*\\z", "").stripTrailing()).append('\n');
            }
        }
        if (!missing.isEmpty()) {
            try {
                Files.writeString(file, missing, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
            } catch (IOException e) {
                CodexSpellbrew.LOGGER.error("Could not add the new settings to {}: {}", file, e.getMessage());
            }
        }
    }

    /** Adds single settings a newer version brought along to the end of their section, with their comments. */
    public void addMissingKeys(Path file, String defaults) {
        try {
            List<String> lines = new ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            boolean changed = false;
            String section = "";
            List<String> entry = new ArrayList<>();
            for (String line : defaults.lines().toList()) {
                if (line.isBlank()) {
                    entry.clear();
                } else if (line.startsWith("[")) {
                    section = line.substring(1, line.indexOf(']'));
                    entry.clear();
                } else {
                    entry.add(line);
                    if (!line.startsWith("#")) {
                        String key = line.substring(0, line.indexOf('=')).strip();
                        if (config.get(section) instanceof UnmodifiableConfig there && !there.contains(key)) {
                            changed |= insert(lines, "[" + section + "]", entry);
                        }
                        entry.clear();
                    }
                }
            }
            if (changed) {
                Files.write(file, lines, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            CodexSpellbrew.LOGGER.error("Could not add the new settings to {}: {}", file, e.getMessage());
        }
    }

    private static boolean insert(List<String> lines, String heading, List<String> entry) {
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).strip().startsWith(heading)) {
                continue;
            }
            int last = i;
            for (int j = i + 1; j < lines.size() && !lines.get(j).startsWith("["); j++) {
                if (!lines.get(j).isBlank() && !lines.get(j).strip().startsWith("#")) {
                    last = j;
                }
            }
            lines.addAll(last + 1, entry);
            return true;
        }
        return false;
    }
}
