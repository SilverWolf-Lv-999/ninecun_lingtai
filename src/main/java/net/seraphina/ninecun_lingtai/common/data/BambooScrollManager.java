package net.seraphina.ninecun_lingtai.common.data;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollDefinition;
import net.seraphina.ninecun_lingtai.api.scroll.BambooScrollEntry;
import net.seraphina.ninecun_lingtai.common.config.CommonConfig;
import net.seraphina.ninecun_lingtai.utility.BambooScrollLayoutUtility;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class BambooScrollManager extends SimpleJsonResourceReloadListener {
    public static final BambooScrollManager INSTANCE = new BambooScrollManager();
    private Map<ResourceLocation, BambooScrollDefinition> scrolls = Map.of();
    private List<BambooScrollEntry> catalog = List.of();

    private BambooScrollManager() {
        super(new Gson(), "bamboo_scrolls");
    }

    public BambooScrollDefinition get(ResourceLocation id) {
        return this.scrolls.get(id);
    }

    public List<BambooScrollEntry> getCatalog() {
        return this.catalog;
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> resources, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, BambooScrollDefinition> loaded = new LinkedHashMap<>();
        List<BambooScrollEntry> entries = new ArrayList<>();
        resources.entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(resource -> {
            try {
                JsonObject json = resource.getValue().getAsJsonObject();
                String title = GsonHelper.getAsString(json, "title");
                String author = GsonHelper.getAsString(json, "author", "");
                int characters = GsonHelper.getAsInt(json, "characters_per_slip", CommonConfig.BAMBOO_SCROLL_CHARACTERS_PER_SLIP.get());
                String content;
                if (json.has("content_file")) {
                    if (json.has("content")) {
                        throw new IllegalArgumentException("Use either content or content_file");
                    }
                    ResourceLocation location = ResourceLocation.parse(GsonHelper.getAsString(json, "content_file"));
                    try (var input = manager.getResourceOrThrow(location).open()) {
                        content = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    }
                } else {
                    content = GsonHelper.getAsString(json, "content");
                }
                List<String> slips = BambooScrollLayoutUtility.split(content, characters);
                List<List<String>> volumes = BambooScrollLayoutUtility.splitVolumes(slips,
                        GsonHelper.getAsInt(json, "slips_per_volume", CommonConfig.BAMBOO_SCROLL_SLIPS_PER_VOLUME.get()));
                for (int index = 0; index < volumes.size(); index++) {
                    ResourceLocation id = volumes.size() == 1 ? resource.getKey() : resource.getKey()
                            .withPath(resource.getKey().getPath() + "/volume_" + (index + 1));
                    List<String> written = BambooScrollLayoutUtility.writtenSlips(title, author, index + 1,
                            volumes.size(), characters, volumes.get(index));
                    var entry = new BambooScrollEntry(id, resource.getKey(), title, author, written.size(),
                            characters, index + 1, volumes.size());
                    var definition = new BambooScrollDefinition(entry, written);
                    loaded.put(id, definition);
                    if (index == 0) {
                        loaded.put(resource.getKey(), definition);
                    }
                    entries.add(entry);
                }
            } catch (Exception exception) {
                LogUtils.getLogger().error("Failed to load bamboo scroll {}", resource.getKey(), exception);
            }
        });
        this.scrolls = Map.copyOf(loaded);
        this.catalog = List.copyOf(entries);
        LogUtils.getLogger().info("Loaded {} bamboo scrolls", this.catalog.size());
    }
}
