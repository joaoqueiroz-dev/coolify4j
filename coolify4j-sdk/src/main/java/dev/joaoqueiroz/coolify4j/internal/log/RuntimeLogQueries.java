package dev.joaoqueiroz.coolify4j.internal.log;

import java.util.LinkedHashMap;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.resource.application.ApplicationLogOptions;
import dev.joaoqueiroz.coolify4j.resource.database.DatabaseLogOptions;
import dev.joaoqueiroz.coolify4j.resource.log.LogLines;

/**
 * Internal fixed query mapping, outside the supported public API.
 */
public final class RuntimeLogQueries {
    private RuntimeLogQueries() {
    }

    /**
     * Maps only the supported application parameters.
     *
     * @param options required immutable options
     * @return fixed values encoded later by the shared transport
     */
    public static Map<String, String> application(ApplicationLogOptions options) {
        if (options == null) {
            throw new IllegalArgumentException("Application log options are required.");
        }
        Map<String, String> query = common(options.lines(), options.showTimestamps());
        if (options.serviceName() != null) {
            query.put("service_name", options.serviceName());
        }
        return query;
    }

    /**
     * Maps only the supported database parameters.
     *
     * @param options required immutable options
     * @return fixed values encoded later by the shared transport
     */
    public static Map<String, String> database(DatabaseLogOptions options) {
        if (options == null) {
            throw new IllegalArgumentException("Database log options are required.");
        }
        return common(options.lines(), options.showTimestamps());
    }

    private static Map<String, String> common(LogLines lines, boolean showTimestamps) {
        Map<String, String> query = new LinkedHashMap<>();
        query.put("lines", lines.isAll() ? "all" : Integer.toString(lines.count()));
        query.put("show_timestamps", Boolean.toString(showTimestamps));
        return query;
    }
}
