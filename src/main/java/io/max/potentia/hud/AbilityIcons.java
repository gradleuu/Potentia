package io.max.potentia.hud;

import io.max.potentia.Potentia;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.resource.IdentifiableResourceReloadListener;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasHolder;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;
import org.jetbrains.annotations.Nullable;

public final class AbilityIcons {
  private static final String PACK = "unofficial-monumenta-mod";
  private static final Pattern ILLEGAL = Pattern.compile("[^a-zA-Z0-9/._-]");
  private static final Map<String, Identifier> IDS = new ConcurrentHashMap<>();
  private static volatile Atlas atlas;

  private static final class Atlas extends SpriteAtlasHolder {
    Atlas(TextureManager textures) {
      super(
          textures,
          new Identifier(Potentia.MOD_ID, "textures/atlas/abilities.png"),
          new Identifier(Potentia.MOD_ID, "abilities"));
    }

    Sprite sprite(Identifier id) {
      return getSprite(id);
    }
  }

  private AbilityIcons() {}

  public static void register() {
    ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES)
        .registerReloadListener(
            new IdentifiableResourceReloadListener() {
              @Override
              public Identifier getFabricId() {
                return new Identifier(Potentia.MOD_ID, "ability_icons");
              }

              @Override
              public CompletableFuture<Void> reload(
                  Synchronizer synchronizer,
                  ResourceManager manager,
                  Profiler prepareProfiler,
                  Profiler applyProfiler,
                  Executor prepareExecutor,
                  Executor applyExecutor) {
                if (atlas == null) {
                  atlas = new Atlas(MinecraftClient.getInstance().getTextureManager());
                }
                return atlas.reload(
                    synchronizer,
                    manager,
                    prepareProfiler,
                    applyProfiler,
                    prepareExecutor,
                    applyExecutor);
              }
            });
  }

  public static boolean ready() {
    return atlas != null;
  }

  public static Sprite icon(String className, String ability, Optional<String> mode, boolean full) {
    String path = className + "/" + ability + mode.map(m -> "_" + m).orElse("");
    Sprite sprite = full ? find(path + "_max") : null;
    if (sprite == null) {
      sprite = find(path);
    }
    return sprite != null ? sprite : shared("unknown_ability");
  }

  public static Sprite border(String className, boolean silenced) {
    String suffix = silenced ? "_silenced" : "";
    Sprite sprite = find(className + "/border" + suffix);
    return sprite != null ? sprite : shared("unknown_border" + suffix);
  }

  public static @Nullable Sprite durationBar(String className, String part) {
    Sprite sprite = find(className + "/" + className + "_bar_" + part);
    return sprite != null ? sprite : find("shaman/shaman_bar_" + part);
  }

  public static Sprite shared(String name) {
    Sprite sprite = find(name);
    return sprite != null ? sprite : atlas.sprite(id(Potentia.MOD_ID, name));
  }

  private static @Nullable Sprite find(String path) {
    Sprite sprite = present(atlas.sprite(id(PACK, path)));
    return sprite != null ? sprite : present(atlas.sprite(id(Potentia.MOD_ID, path)));
  }

  private static @Nullable Sprite present(Sprite sprite) {
    return sprite.getContents().getId().equals(MissingSprite.getMissingSpriteId()) ? null : sprite;
  }

  private static Identifier id(String namespace, String path) {
    return IDS.computeIfAbsent(
        namespace + ":" + path,
        key ->
            new Identifier(
                namespace, ILLEGAL.matcher(path).replaceAll("_").toLowerCase(Locale.ROOT)));
  }
}
