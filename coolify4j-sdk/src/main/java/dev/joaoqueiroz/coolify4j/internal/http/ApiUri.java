package dev.joaoqueiroz.coolify4j.internal.http;

import java.net.URI;
import java.nio.charset.StandardCharsets;

/** Internal path construction; not a supported public SDK contract. */
public final class ApiUri {
    private ApiUri() {
    }

    /**
     * Appends separately encoded path segments without changing the origin.
     *
     * @param baseUrl normalized API base URL
     * @param segments unencoded path segments
     * @return a URI preserving the base origin and prefix
     */
    public static URI append(URI baseUrl, String... segments) {
        StringBuilder path = new StringBuilder(baseUrl.toASCIIString());
        for (String segment : segments) {
            if (segment == null || segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new IllegalArgumentException("Path segments must be nonempty and cannot be dot segments.");
            }
            path.append('/');
            for (byte value : segment.getBytes(StandardCharsets.UTF_8)) {
                int character = value & 0xff;
                if (character >= 'a' && character <= 'z' || character >= 'A' && character <= 'Z'
                        || character >= '0' && character <= '9' || character == '-'
                        || character == '_' || character == '.' || character == '~') {
                    path.append((char) character);
                } else {
                    path.append('%').append(Character.toUpperCase(Character.forDigit(character >> 4, 16)))
                            .append(Character.toUpperCase(Character.forDigit(character & 15, 16)));
                }
            }
        }
        return URI.create(path.toString());
    }
}
