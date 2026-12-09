package dev.joaoqueiroz.coolify4j.internal.serialization;

import java.util.List;

import dev.joaoqueiroz.coolify4j.exception.CoolifySerializationException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.type.LogicalType;

/**
 * Shared immutable JSON decoder; not a supported public SDK contract.
 */
public final class JsonCodec {
    private final JsonMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .withCoercionConfig(LogicalType.Textual, config -> config
                    .setCoercion(CoercionInputShape.Integer, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Float, CoercionAction.Fail)
                    .setCoercion(CoercionInputShape.Boolean, CoercionAction.Fail))
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    /**
     * Creates an immutable decoder with strict known-field types and additive-field tolerance.
     */
    public JsonCodec() {
    }

    /**
     * Encodes an internal payload without exposing values in parser diagnostics.
     *
     * @param value internal request payload
     * @return UTF-8 JSON bytes
     */
    public byte[] write(Object value) {
        try {
            return mapper.writeValueAsBytes(value);
        } catch (JacksonException | IllegalArgumentException exception) {
            throw new CoolifySerializationException();
        }
    }

    /**
     * Decodes one JSON object, rejecting null, scalar, and array roots.
     *
     * @param body response bytes
     * @param type SDK model class
     * @param <T>  model type
     * @return decoded object
     * @throws CoolifySerializationException if the response is malformed or incompatible
     */
    public <T> T readObject(byte[] body, Class<T> type) {
        try {
            var tree = mapper.readTree(body);
            if (tree == null || !tree.isObject()) {
                throw new CoolifySerializationException();
            }
            return mapper.convertValue(tree, type);
        } catch (JacksonException | IllegalArgumentException exception) {
            // Do not retain parser causes that can contain response values.
            throw new CoolifySerializationException();
        }
    }

    /**
     * Decodes a JSON array of objects without exposing parser input in diagnostics.
     *
     * @param body        response bytes
     * @param elementType SDK model type
     * @param <T>         model type
     * @return an immutable list
     * @throws CoolifySerializationException if the response is malformed or has an unexpected shape
     */
    public <T> List<T> readList(byte[] body, Class<T> elementType) {
        try {
            var tree = mapper.readTree(body);
            if (tree == null || !tree.isArray()) {
                throw new CoolifySerializationException();
            }
            for (var element : tree) {
                if (!element.isObject()) {
                    throw new CoolifySerializationException();
                }
            }
            List<T> result = mapper.convertValue(tree,
                    mapper.getTypeFactory().constructCollectionType(List.class, elementType));
            return List.copyOf(result);
        } catch (JacksonException | IllegalArgumentException exception) {
            // Jackson messages and causes can echo body content, including remote secrets.
            throw new CoolifySerializationException();
        }
    }
}
