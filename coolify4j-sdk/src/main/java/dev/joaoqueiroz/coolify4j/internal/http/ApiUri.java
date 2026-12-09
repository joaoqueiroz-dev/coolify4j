package dev.joaoqueiroz.coolify4j.internal.http;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Internal URI construction; not a supported public SDK contract.
 */
public final class ApiUri {
    private ApiUri() {
    }

    /**
     * Appends encoded path segments without changing the origin.
     *
     * @param baseUrl  normalized API base URL
     * @param segments unencoded path segments
     * @return URI preserving the base origin and prefix
     */
    public static URI append(URI baseUrl, String... segments) {
        StringBuilder path = new StringBuilder(baseUrl.toASCIIString());
        for (String segment : segments) {
            if (segment == null || segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new IllegalArgumentException("Path segments must be nonempty and cannot be dot segments.");
            }
            path.append('/').append(encode(segment));
        }
        return URI.create(path.toString());
    }

    /**
     * Adds separately encoded query keys and values.
     *
     * @param uri   endpoint without query or fragment
     * @param query unencoded parameters
     * @return URI preserving the origin and encoded path
     */
    public static URI withQuery(URI uri, Map<String, String> query) {
        if (uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("Endpoint URI cannot contain a query or fragment.");
        }
        if (query.isEmpty()) {
            return uri;
        }
        String parameters = query.entrySet().stream()
                .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        return URI.create(uri.toASCIIString() + "?" + parameters);
    }

    private static String encode(String value) {
        if (value == null) {
            throw new IllegalArgumentException("URI component must not be null.");
        }
        StringBuilder encoded = new StringBuilder();
        for (byte octet : value.getBytes(StandardCharsets.UTF_8)) {
            int character = octet & 0xff;
            if (character >= 'a' && character <= 'z' || character >= 'A' && character <= 'Z'
                    || character >= '0' && character <= '9' || character == '-'
                    || character == '_' || character == '.' || character == '~') {
                encoded.append((char) character);
            } else {
                encoded.append('%').append(Character.toUpperCase(Character.forDigit(character >> 4, 16)))
                        .append(Character.toUpperCase(Character.forDigit(character & 15, 16)));
            }
        }
        return encoded.toString();
    }
}
