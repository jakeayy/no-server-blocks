package io.github.jakeayy.noserverblocks;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLStreamHandler;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

/**
 * Exercises a blocklist library in its own JVM and prints what it did. HTTPS is stubbed, so nothing
 * reaches the network.
 */
public final class Probe {
    private static final String HOST = "blocked.test";
    private static final String HOST_SHA1 = "0aa05ae9115387d9e530efa289afec1ab7e4d01e";

    public static void main(String[] args) throws Exception {
        AtomicInteger downloads = new AtomicInteger();
        URL.setURLStreamHandlerFactory(protocol -> protocol.equals("https") ? stubHandler(downloads) : null);

        boolean blocked = isLegacy() ? checkLegacy() : checkModern();
        System.out.println("downloads=" + downloads + " blocked=" + blocked);
    }

    private static boolean isLegacy() {
        return Probe.class.getResource("/com/mojang/patchy/MojangBlockListSupplier.class") == null;
    }

    @SuppressWarnings("unchecked")
    private static boolean checkLegacy() throws Exception {
        Class<?> servers = Class.forName("com.mojang.patchy.BlockedServers");
        // Filled in by hand so the check is tested even when the download is disabled.
        Field list = servers.getDeclaredField("BLOCKED_SERVERS");
        list.setAccessible(true);
        ((Set<String>) list.get(null)).add(HOST_SHA1);
        return (boolean) servers.getMethod("isBlockedServer", String.class).invoke(null, HOST);
    }

    @SuppressWarnings("unchecked")
    private static boolean checkModern() throws Exception {
        Class<?> supplier = Class.forName("com.mojang.patchy.MojangBlockListSupplier");
        supplier.getMethod("createBlockList").invoke(supplier.getConstructor().newInstance());

        Class<?> servers = Class.forName("com.mojang.patchy.BlockedServers");
        Object list = servers.getConstructor(Collection.class)
                .newInstance(Collections.singletonList(HOST_SHA1));
        return ((Predicate<String>) list).test(HOST);
    }

    private static URLStreamHandler stubHandler(AtomicInteger downloads) {
        return new URLStreamHandler() {
            @Override
            protected URLConnection openConnection(URL url) {
                return new URLConnection(url) {
                    @Override
                    public void connect() {
                    }

                    @Override
                    public InputStream getInputStream() {
                        downloads.incrementAndGet();
                        return new ByteArrayInputStream(new byte[0]);
                    }
                };
            }
        };
    }
}
