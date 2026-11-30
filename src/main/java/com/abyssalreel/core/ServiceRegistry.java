package com.abyssalreel.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe typed service container for modular plugin services.
 */
public final class ServiceRegistry {

    private final Map<Class<?>, Object> services = new ConcurrentHashMap<>();
    private final List<AutoCloseable> closeables = new ArrayList<>();

    public synchronized <T> void register(Class<T> type, T instance) {
        services.put(type, instance);
        if (instance instanceof AutoCloseable closeable && !closeables.contains(closeable)) {
            closeables.add(closeable);
        }
    }

    public <T> T get(Class<T> type) {
        Object service = services.get(type);
        if (service == null) {
            throw new IllegalStateException("Service not registered: " + type.getName());
        }
        return type.cast(service);
    }

    public <T> Optional<T> find(Class<T> type) {
        return Optional.ofNullable(type.cast(services.get(type)));
    }

    public synchronized void shutdownAll() {
        for (int i = closeables.size() - 1; i >= 0; i--) {
            try {
                closeables.get(i).close();
            } catch (Exception ignored) {
                // Individual service close failures should not block remaining cleanups
            }
        }
        closeables.clear();
        services.clear();
    }
}
