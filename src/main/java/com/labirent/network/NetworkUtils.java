package com.labirent.network;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aynı yerel ağdaki (LAN) IPv4 adreslerini tespit eder.
 */
public final class NetworkUtils {

    private NetworkUtils() {
    }

    public static List<String> getLocalIpv4Addresses() {
        List<String> addresses = new ArrayList<>();
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                String name = ni.getName().toLowerCase();
                if (name.startsWith("docker") || name.startsWith("br-") || name.startsWith("veth")
                        || name.startsWith("virbr") || name.startsWith("vmnet") || name.startsWith("vboxnet")
                        || name.startsWith("tailscale") || name.startsWith("tun") || name.startsWith("wg")) {
                    continue;
                }
                for (InetAddress addr : Collections.list(ni.getInetAddresses())) {
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        addresses.add(addr.getHostAddress());
                    }
                }
            }
        } catch (Exception ignored) {
            // Ağ arayüzü sorgulanamazsa varsayılan olarak 127.0.0.1 döner
        }
        if (addresses.isEmpty()) {
            addresses.add("127.0.0.1");
        }
        return addresses;
    }

    public static String getPrimaryLocalIp() {
        return getLocalIpv4Addresses().get(0);
    }
}
