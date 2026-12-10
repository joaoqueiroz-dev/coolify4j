package dev.joaoqueiroz.coolify4j.internal.database;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.internal.log.RuntimeLogQueries;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseRequest;
import dev.joaoqueiroz.coolify4j.resource.database.CreateDatabaseResponse;
import dev.joaoqueiroz.coolify4j.resource.database.Database;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseOperationResponse;
import dev.joaoqueiroz.coolify4j.resource.database.Databases;
import dev.joaoqueiroz.coolify4j.resource.database.DeleteDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.StopDatabaseOptions;
import dev.joaoqueiroz.coolify4j.resource.database.backup.DatabaseBackups;
import dev.joaoqueiroz.coolify4j.resource.log.RuntimeLogs;

/**
 * Internal database implementation, outside the supported public API.
 */
public final class DefaultDatabases implements Databases {
    private final ApiTransport transport;
    private final DatabaseBackups backups;

    /**
     * Creates stateless operations sharing one transport.
     *
     * @param transport shared client transport
     */
    public DefaultDatabases(ApiTransport transport) {
        this.transport = transport;
        this.backups = new DefaultDatabaseBackups(transport);
    }

    @Override
    public List<Database> list() {
        return transport.getList(Database.class, "databases");
    }

    @Override
    public Database get(String uuid) {
        DatabaseValidation.identifier(uuid);
        return transport.getObject(Database.class, "databases", uuid);
    }

    @Override
    public RuntimeLogs logs(String uuid) {
        return logs(uuid, DatabaseLogOptions.defaults());
    }

    @Override
    public RuntimeLogs logs(String uuid, DatabaseLogOptions options) {
        DatabaseValidation.identifier(uuid);
        return transport.getObject(RuntimeLogs.class, RuntimeLogQueries.database(options), "databases", uuid, "logs");
    }

    @Override
    public CreateDatabaseResponse create(CreateDatabaseRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create database request is required.");
        }
        return transport.postObject(CreateDatabaseResponse.class, DatabasePayloads.create(request), 201,
                "databases", request.configuration().engine().apiValue());
    }

    @Override
    public DatabaseOperationResponse start(String uuid) {
        DatabaseValidation.identifier(uuid);
        return transport.postObject(DatabaseOperationResponse.class, null, 200, "databases", uuid, "start");
    }

    @Override
    public DatabaseOperationResponse stop(String uuid) {
        return stop(uuid, StopDatabaseOptions.defaults());
    }

    @Override
    public DatabaseOperationResponse stop(String uuid, StopDatabaseOptions options) {
        DatabaseValidation.identifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Stop database options are required.");
        }
        return transport.postWithQuery(DatabaseOperationResponse.class,
                Map.of("docker_cleanup", Boolean.toString(options.dockerCleanup())), "databases", uuid, "stop");
    }

    @Override
    public DatabaseOperationResponse restart(String uuid) {
        DatabaseValidation.identifier(uuid);
        return transport.postObject(DatabaseOperationResponse.class, null, 200, "databases", uuid, "restart");
    }

    @Override
    public DatabaseOperationResponse delete(String uuid, DeleteDatabaseOptions options) {
        DatabaseValidation.identifier(uuid);
        if (options == null) {
            throw new IllegalArgumentException("Delete database options are required.");
        }
        Map<String, String> query = Map.of(
                "delete_configurations", Boolean.toString(options.deleteConfigurations()),
                "delete_volumes", Boolean.toString(options.deleteVolumes()),
                "docker_cleanup", Boolean.toString(options.dockerCleanup()),
                "delete_connected_networks", Boolean.toString(options.deleteConnectedNetworks()),
                "delete_backups", Boolean.toString(options.deleteBackups()));
        return transport.deleteObject(DatabaseOperationResponse.class, query, "databases", uuid);
    }

    @Override
    public DatabaseBackups backups() {
        return backups;
    }
}
