package com.facturadian.infrastructure.config;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Locale;
import java.util.Optional;

/** Busca la IP de este computador en la red local (para el QR del celular). */
public final class LanAddress {

    private LanAddress() {}

    public static Optional<String> find() {
        try {
            String fallback = null;
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!ni.isUp() || ni.isLoopback() || ni.isVirtual()) {
                    continue;
                }
                String label = (ni.getName() + " " + ni.getDisplayName()).toLowerCase(Locale.ROOT);
                if (label.matches(".*(virtual|vmware|vbox|hyper-v|vethernet|bluetooth|wsl|docker|tap-|tunnel).*")) {
                    continue;
                }
                for (InetAddress a : Collections.list(ni.getInetAddresses())) {
                    if (a instanceof Inet4Address && a.isSiteLocalAddress()) {
                        String ip = a.getHostAddress();
                        if (ip.startsWith("192.168.")) {
                            return Optional.of(ip);
                        }
                        if (fallback == null) {
                            fallback = ip;
                        }
                    }
                }
            }
            return Optional.ofNullable(fallback);
        } catch (SocketException e) {
            return Optional.empty();
        }
    }
}