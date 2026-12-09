package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Supported ServerRole request values.
 */
public enum ServerRole {
    /**
     * Sends deployment.
     */
    DEPLOYMENT,
    /**
     * Sends build.
     */
    BUILD,
    /**
     * Sends both.
     */
    BOTH
}
