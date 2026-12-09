package dev.joaoqueiroz.coolify4j.internal.server;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.CreateServerResponse;
import dev.joaoqueiroz.coolify4j.resource.server.DeleteServerOptions;
import dev.joaoqueiroz.coolify4j.resource.server.DeleteServerResponse;
import dev.joaoqueiroz.coolify4j.resource.server.Server;
import dev.joaoqueiroz.coolify4j.resource.server.Servers;
import dev.joaoqueiroz.coolify4j.resource.server.UpdateServerRequest;
import dev.joaoqueiroz.coolify4j.resource.server.UpdateServerResponse;

/**
 * Internal core server operations; not a supported public SDK contract.
 */
public final class DefaultServers implements Servers {
    private final ApiTransport transport;

    /**
     * Creates operations sharing a transport.
     *
     * @param transport shared transport
     */
    public DefaultServers(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<Server> list() {
        return transport.getList(Server.class, "servers");
    }

    @Override
    public Server get(String uuid) {
        validateIdentifier(uuid);
        return transport.getObject(Server.class, "servers", uuid);
    }

    @Override
    public CreateServerResponse create(CreateServerRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create server request is required.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        if (request.name() != null) {
            body.put("name", request.name());
        }
        if (request.description() != null) {
            body.put("description", request.description());
        }
        if (request.ip() != null) {
            body.put("ip", request.ip());
        }
        if (request.port() != null) {
            body.put("port", request.port());
        }
        if (request.user() != null) {
            body.put("user", request.user());
        }
        if (request.privateKeyUuid() != null) {
            body.put("private_key_uuid", request.privateKeyUuid());
        }
        if (request.serverRole() != null) {
            body.put("server_role", request.serverRole().name().toLowerCase(Locale.ROOT));
        }
        if (request.instantValidate() != null) {
            body.put("instant_validate", request.instantValidate());
        }
        if (request.proxyType() != null) {
            body.put("proxy_type", request.proxyType().name().toLowerCase(Locale.ROOT));
        }
        if (request.sshHostKey() != null) {
            body.put("ssh_host_key", request.sshHostKey());
        }
        return transport.postObject(CreateServerResponse.class, body, "servers");
    }

    @Override
    public UpdateServerResponse update(String uuid, UpdateServerRequest request) {
        validateIdentifier(uuid);
        if (request == null) {
            throw new IllegalArgumentException("Update server request is required.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        if (request.hasName()) {
            body.put("name", request.name());
        }
        if (request.hasDescription()) {
            body.put("description", request.description());
        }
        if (request.hasIp()) {
            body.put("ip", request.ip());
        }
        if (request.hasPort()) {
            body.put("port", request.port());
        }
        if (request.hasUser()) {
            body.put("user", request.user());
        }
        if (request.hasPrivateKeyUuid()) {
            body.put("private_key_uuid", request.privateKeyUuid());
        }
        if (request.hasServerRole()) {
            body.put("server_role", request.serverRole() == null ? null :
                    request.serverRole().name().toLowerCase(Locale.ROOT));
        }
        if (request.hasInstantValidate()) {
            body.put("instant_validate", request.instantValidate());
        }
        if (request.hasProxyType()) {
            body.put("proxy_type", request.proxyType() == null ? null :
                    request.proxyType().name().toLowerCase(Locale.ROOT));
        }
        if (request.hasConcurrentBuilds()) {
            body.put("concurrent_builds", request.concurrentBuilds());
        }
        if (request.hasDynamicTimeoutSeconds()) {
            body.put("dynamic_timeout", request.dynamicTimeoutSeconds());
        }
        if (request.hasDeploymentQueueLimit()) {
            body.put("deployment_queue_limit", request.deploymentQueueLimit());
        }
        if (request.hasDiskUsageNotificationThreshold()) {
            body.put("server_disk_usage_notification_threshold", request.diskUsageNotificationThreshold());
        }
        if (request.hasDiskUsageCheckFrequency()) {
            body.put("server_disk_usage_check_frequency", request.diskUsageCheckFrequency());
        }
        if (request.hasDiskUsageNotificationIntervalHours()) {
            body.put("server_disk_usage_notification_interval_hours", request.diskUsageNotificationIntervalHours());
        }
        if (request.hasConnectionTimeoutSeconds()) {
            body.put("connection_timeout", request.connectionTimeoutSeconds());
        }
        if (request.hasTerminalEnabled()) {
            body.put("is_terminal_enabled", request.terminalEnabled());
        }
        if (request.hasWildcardDomain()) {
            body.put("wildcard_domain", request.wildcardDomain());
        }
        if (request.hasPublicIpv4()) {
            body.put("public_ipv4", request.publicIpv4());
        }
        if (request.hasPublicIpv6()) {
            body.put("public_ipv6", request.publicIpv6());
        }
        if (request.hasServerTimezone()) {
            body.put("server_timezone", request.serverTimezone());
        }
        if (request.hasBackupCompressionCpuPercentage()) {
            body.put("backup_compression_cpu_percentage", request.backupCompressionCpuPercentage());
        }
        return transport.patchObject(UpdateServerResponse.class, body, "servers", uuid);
    }

    @Override
    public DeleteServerResponse delete(String uuid) {
        return delete(uuid, DeleteServerOptions.defaults());
    }

    @Override
    public DeleteServerResponse delete(String uuid, DeleteServerOptions options) {
        validateIdentifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Server delete options are required.");
        }
        Map<String, String> query = new LinkedHashMap<>();
        query.put("force", Boolean.toString(options.force()));
        query.put("delete_from_provider", Boolean.toString(options.deleteFromProvider()));
        query.put("remove_ssh_key", Boolean.toString(options.removeSshKey()));
        query.put("remove_resources_from_server", Boolean.toString(options.removeResourcesFromServer()));
        return transport.deleteObject(DeleteServerResponse.class, query, "servers", uuid);
    }

    private static void validateIdentifier(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Server identifier must be nonblank without whitespace, controls, or " +
                    "dot segments.");
        }
    }
}
