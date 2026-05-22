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
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

public class InMemoryResourcePack implements ResourcePack {

    private static final Logger LOGGER = LoggerFactory.getLogger("cool-mode");
    public static final String PACK_ID = "cool-mode-ms-painted";

    private final Map<String, byte[]> data;
    private final Set<String> namespaces = new HashSet<>();
    private final AtomicInteger findCallCount = new AtomicInteger(0);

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

    private final AtomicInteger openBlockCount = new AtomicInteger(0);

    @Override
    public @Nullable InputSupplier<InputStream> open(ResourceType type, Identifier id) {
        String path = type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath();
        byte[] bytes = data.get(path);
        if (bytes != null && id.getPath().startsWith("textures/block/")) {
            int n = openBlockCount.incrementAndGet();
            if (n <= 3) LOGGER.info("[cool-mode] open() block texture #{}: {}", n, id);
        }
        return bytes != null ? () -> new ByteArrayInputStream(bytes) : null;
    }

    @Override
    public void findResources(ResourceType type, String namespace, String prefix, ResultConsumer consumer) {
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
        int callNum = findCallCount.incrementAndGet();
        // Log first 20 calls and any block-related calls
        if (callNum <= 20 || prefix.contains("block") || prefix.contains("texture")) {
            LOGGER.info("[cool-mode] findResources call#{} type={} ns={} prefix={} → {} results (fullPrefix={})",
                callNum, type.getDirectory(), namespace, prefix, count, fullPrefix);
        }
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
