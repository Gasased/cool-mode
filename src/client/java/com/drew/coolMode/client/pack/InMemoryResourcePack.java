package com.drew.coolMode.client.pack;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.resource.InputSupplier;
import net.minecraft.resource.ResourcePack;
import net.minecraft.resource.ResourcePackInfo;
import net.minecraft.resource.ResourcePackSource;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.metadata.ResourceMetadataSerializer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.ByteArrayInputStream;
import java.util.concurrent.atomic.AtomicBoolean;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class InMemoryResourcePack implements ResourcePack {

    private static final Logger LOGGER = LoggerFactory.getLogger("cool-mode");
    public static final String PACK_ID = "cool-mode-ms-painted";

    private final Map<String, byte[]> data;
    private final Set<String> namespaces = new HashSet<>();
    private final AtomicBoolean loggedBlockOpen = new AtomicBoolean(false);
    private final AtomicBoolean loggedAtlasBlock = new AtomicBoolean(false);
    private final AtomicBoolean loggedBlockFind = new AtomicBoolean(false);

    public InMemoryResourcePack(Map<String, byte[]> data) {
        this.data = data;
        for (String key : data.keySet()) {
            if (key.startsWith("assets/")) {
                String[] parts = key.split("/", 3);
                if (parts.length >= 2) namespaces.add(parts[1]);
            }
        }
    }

    @Override
    public @Nullable InputSupplier<InputStream> openRoot(String... segments) {
        String path = String.join("/", segments);
        byte[] bytes = data.get(path);
        return bytes != null ? () -> new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public @Nullable InputSupplier<InputStream> open(ResourceType type, Identifier id) {
        if (id.getPath().startsWith("atlases/")) {
            if (loggedAtlasBlock.compareAndSet(false, true))
                LOGGER.info("[cool-mode] open() BLOCKED atlas config: {}", id);
            return null;
        }
        String path = type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath();
        byte[] bytes = data.get(path);
        if (bytes != null && id.getPath().startsWith("textures/block/") && loggedBlockOpen.compareAndSet(false, true))
            LOGGER.info("[cool-mode] open() HIT first block texture: {}", id);
        return bytes != null ? () -> new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public void findResources(ResourceType type, String namespace, String prefix, ResultConsumer consumer) {
        if (prefix.equals("atlases") || prefix.startsWith("atlases/")) return;
        String dirPrefix = type.getDirectory() + "/" + namespace + "/";
        String fullPrefix = dirPrefix + prefix + "/";
        int count = 0;
        for (Map.Entry<String, byte[]> entry : data.entrySet()) {
            String key = entry.getKey();
            if (key.startsWith(fullPrefix)) {
                String relativePath = key.substring(dirPrefix.length());
                Identifier id = Identifier.tryParse(namespace + ":" + relativePath);
                if (id != null) {
                    byte[] bytes = entry.getValue();
                    consumer.accept(id, () -> new ByteArrayInputStream(bytes));
                    count++;
                }
            }
        }
        if (prefix.equals("textures/block") && loggedBlockFind.compareAndSet(false, true))
            LOGGER.info("[cool-mode] findResources textures/block → {} results for ns={}", count, namespace);
    }

    @Override
    public <T> T parseMetadata(ResourceMetadataSerializer<T> serializer) throws IOException {
        InputSupplier<InputStream> supplier = openRoot("pack.mcmeta");
        if (supplier == null) return null;
        try (InputStream stream = supplier.get();
             InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var root = JsonParser.parseReader(reader).getAsJsonObject();
            if (!root.has(serializer.name())) return null;
            return serializer.codec().parse(JsonOps.INSTANCE, root.get(serializer.name())).result().orElse(null);
        }
    }

    @Override
    public Set<String> getNamespaces(ResourceType type) {
        return type == ResourceType.CLIENT_RESOURCES ? namespaces : Collections.emptySet();
    }

    @Override
    public ResourcePackInfo getInfo() {
        return new ResourcePackInfo(PACK_ID, Text.literal("MS Painted"), ResourcePackSource.BUILTIN, Optional.empty());
    }

    @Override
    public void close() {}
}
