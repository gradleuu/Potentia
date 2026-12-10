package io.max.potentia.config;

import static io.max.potentia.Potentia.LOGGER;
import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.WatchEvent;
import java.nio.file.WatchKey;
import java.nio.file.WatchService;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** A JSON file holding one {@code T}, reloaded whenever the file is edited by hand. */
public final class ConfigStore<T> {
  private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
  private final Path file;
  private final Class<T> type;
  private volatile T config;
  private String lastJson = "";

  private ConfigStore(Path file, Class<T> type, Supplier<T> defaults) {
    this.file = file;
    this.type = type;
    this.config = defaults.get();
  }

  public static <T> ConfigStore<T> createAndLoad(Path file, Class<T> type, Supplier<T> defaults) {
    ConfigStore<T> store = new ConfigStore<>(file, type, defaults);
    store.reload();
    Thread watcher = new Thread(store::watch, "potentia-config-watcher");
    watcher.setDaemon(true);
    watcher.start();
    return store;
  }

  public T get() {
    return config;
  }

  public synchronized void edit(Consumer<T> change) {
    change.accept(config);
    write();
  }

  private synchronized void reload() {
    String json;
    try {
      if (Files.notExists(file)) {
        write();
        return;
      }
      json = Files.readString(file);
    } catch (IOException e) {
      LOGGER.warn("Can't read {}", file, e);
      return;
    }
    if (json.equals(lastJson)) {
      return;
    }
    lastJson = json;
    try {
      T loaded = GSON.fromJson(json, type);
      if (loaded == null) {
        throw new JsonParseException("empty file");
      }
      config = loaded;
      LOGGER.info("Reloaded {}", file.getFileName());
    } catch (JsonParseException e) {
      LOGGER.warn(
          "Invalid {}, keeping the previous config: {}", file.getFileName(), e.getMessage());
    }
  }

  private void write() {
    String json = GSON.toJson(config);
    try {
      Path temp = file.resolveSibling(file.getFileName() + ".tmp");
      Files.writeString(temp, json);
      Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      lastJson = json;
    } catch (IOException e) {
      LOGGER.error("Can't save {}", file, e);
    }
  }

  private void watch() {
    try (WatchService service = file.getFileSystem().newWatchService()) {
      file.getParent().register(service, ENTRY_CREATE, ENTRY_MODIFY);
      while (true) {
        WatchKey key = service.take();
        boolean changed = false;
        for (WatchEvent<?> event : key.pollEvents()) {
          changed |= event.kind() == OVERFLOW || file.getFileName().equals(event.context());
        }
        if (!key.reset()) {
          return;
        }
        if (changed) {
          Thread.sleep(100);
          reload();
        }
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (IOException e) {
      LOGGER.error("Config watcher stopped; edits to {} need a restart to apply", file, e);
    }
  }
}
