package dev.joaoqueiroz.coolify4j.internal.application;

import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.application.tag.ApplicationTag;
import dev.joaoqueiroz.coolify4j.resource.application.tag.ApplicationTags;
import dev.joaoqueiroz.coolify4j.resource.application.tag.RemoveApplicationTagResponse;

/**
 * Internal application tag associations using shared HTTP and JSON handling.
 */
public final class DefaultApplicationTags implements ApplicationTags {
    private final ApiTransport transport;

    /**
     * Reuses the client transport without mutable operation state.
     *
     * @param transport shared transport
     */
    public DefaultApplicationTags(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<ApplicationTag> list(String applicationUuid) {
        validateIdentifier(applicationUuid);
        return transport.getList(ApplicationTag.class, "applications", applicationUuid, "tags");
    }

    @Override
    public List<ApplicationTag> assign(String applicationUuid, String tagName) {
        validateIdentifier(applicationUuid);
        validateName(tagName);
        return transport.postList(ApplicationTag.class, Map.of("tag_name", tagName), 201,
                "applications", applicationUuid, "tags");
    }

    @Override
    public List<ApplicationTag> assignAll(String applicationUuid, List<String> tagNames) {
        validateIdentifier(applicationUuid);
        if (tagNames == null || tagNames.isEmpty()) {
            throw new IllegalArgumentException("A nonempty application tag name list is required.");
        }
        tagNames.forEach(DefaultApplicationTags::validateName);
        List<String> snapshot = List.copyOf(tagNames);
        return transport.postList(ApplicationTag.class, Map.of("tag_names", snapshot), 201,
                "applications", applicationUuid, "tags");
    }

    @Override
    public RemoveApplicationTagResponse remove(String applicationUuid, String tagUuid) {
        validateIdentifier(applicationUuid);
        validateIdentifier(tagUuid);
        return transport.deleteObject(RemoveApplicationTagResponse.class,
                "applications", applicationUuid, "tags", tagUuid);
    }

    private static void validateName(String name) {
        if (name == null || name.isBlank() || name.codePointCount(0, name.length()) < 2
                || name.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Application tag name must contain at least two characters "
                    + "and must be nonblank without controls.");
        }
    }

    private static void validateIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank() || identifier.equals(".") || identifier.equals("..")
                || identifier.codePoints().anyMatch(character -> Character.isWhitespace(character)
                || Character.isSpaceChar(character) || Character.isISOControl(character))) {
            throw new IllegalArgumentException("Application/tag identifier must be nonblank without whitespace, "
                    + "controls or dot segments.");
        }
    }
}
