package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Supported ProxyType request values.
 */
public enum ProxyType {
    /**
     * Sends traefik.
     */
    TRAEFIK,
    /**
     * Sends caddy.
     */
    CADDY,
    /**
     * Sends none.
     */
    NONE
}
