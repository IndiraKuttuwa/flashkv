package com.sidhvik.flashkv.cli;

import com.sidhvik.flashkv.core.Entry;
import com.sidhvik.flashkv.engine.LSMEngine;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/** Interactive REPL over the engine. Usage: java ... FlashKV [dataDir] */
public final class FlashKV {

    public static void main(String[] args) throws Exception {
        Path dir = Path.of(args.length > 0 ? args[0] : "flashkv-data");
        try (LSMEngine engine = LSMEngine.open(dir)) {
            System.out.println("FlashKV ready at " + dir.toAbsolutePath());
            System.out.println("Commands: put <k> <v> | get <k> | del <k> | scan <from> <to> | stats | flush | compact | exit");
            Scanner scanner = new Scanner(System.in);
            while (scanner.hasNextLine()) {
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    if (!execute(engine, line)) {
                        break;
                    }
                } catch (Exception e) {
                    System.out.println("error: " + e.getMessage());
                }
            }
        }
    }

    private static boolean execute(LSMEngine engine, String line) throws Exception {
        String[] parts = line.split("\\s+", 2);
        String command = parts[0].toLowerCase();
        switch (command) {
            case "put" -> {
                String[] keyValue = parts[1].split("\\s+", 2);
                engine.put(keyValue[0], keyValue[1].getBytes(StandardCharsets.UTF_8));
                System.out.println("ok");
            }
            case "get" -> {
                byte[] value = engine.get(parts[1].trim());
                System.out.println(value == null ? "(nil)" : new String(value, StandardCharsets.UTF_8));
            }
            case "del" -> {
                engine.delete(parts[1].trim());
                System.out.println("ok");
            }
            case "scan" -> {
                String[] range = parts[1].split("\\s+", 2);
                List<Entry> entries = engine.scan(range[0], range[1]);
                for (Entry entry : entries) {
                    System.out.println(entry.key() + " = " + new String(entry.value(), StandardCharsets.UTF_8));
                }
                System.out.println("(" + entries.size() + " entries)");
            }
            case "stats" -> System.out.println(engine.stats());
            case "flush" -> {
                engine.flush();
                System.out.println("ok");
            }
            case "compact" -> {
                engine.compact();
                System.out.println("ok");
            }
            case "exit", "quit" -> {
                System.out.println("bye");
                return false;
            }
            default -> System.out.println("unknown command: " + command);
        }
        return true;
    }
}
