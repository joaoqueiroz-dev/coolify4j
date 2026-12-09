package dev.joaoqueiroz.coolify4j.internal.privatekey;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dev.joaoqueiroz.coolify4j.internal.http.ApiTransport;
import dev.joaoqueiroz.coolify4j.resource.privatekey.CreatePrivateKeyRequest;
import dev.joaoqueiroz.coolify4j.resource.privatekey.CreatePrivateKeyResponse;
import dev.joaoqueiroz.coolify4j.resource.privatekey.DeletePrivateKeyResponse;
import dev.joaoqueiroz.coolify4j.resource.privatekey.PrivateKey;
import dev.joaoqueiroz.coolify4j.resource.privatekey.PrivateKeys;
import dev.joaoqueiroz.coolify4j.resource.privatekey.UpdatePrivateKeyRequest;
import dev.joaoqueiroz.coolify4j.resource.privatekey.UpdatePrivateKeyResponse;

/**
 * Internal key implementation; not a supported public SDK contract.
 */
public final class DefaultPrivateKeys implements PrivateKeys {
    private final ApiTransport transport;

    /**
     * Shares the client's existing transport.
     *
     * @param transport shared transport
     */
    public DefaultPrivateKeys(ApiTransport transport) {
        this.transport = transport;
    }

    @Override
    public List<PrivateKey> list() {
        return transport.getList(PrivateKey.class, "security", "keys");
    }

    @Override
    public PrivateKey get(String uuid) {
        validateIdentifier(uuid);
        return transport.getObject(PrivateKey.class, "security", "keys", uuid);
    }

    @Override
    public CreatePrivateKeyResponse create(CreatePrivateKeyRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Create private key request is required.");
        }
        Map<String, String> body = new LinkedHashMap<>();
        body.put("private_key", request.privateKey());
        if (request.name() != null) {
            body.put("name", request.name());
        }
        if (request.description() != null) {
            body.put("description", request.description());
        }
        return transport.postObject(CreatePrivateKeyResponse.class, body, "security", "keys");
    }

    @Override
    public UpdatePrivateKeyResponse update(String uuid, UpdatePrivateKeyRequest request) {
        validateIdentifier(uuid);
        if (request == null) {
            throw new IllegalArgumentException("Update private key request is required.");
        }
        Map<String, String> body = new LinkedHashMap<>();
        if (request.hasName()) {
            body.put("name", request.name());
        }
        if (request.hasDescription()) {
            body.put("description", request.description());
        }
        if (request.hasPrivateKey()) {
            body.put("private_key", request.privateKey());
        }
        return transport.patchObject(UpdatePrivateKeyResponse.class, body, "security", "keys", uuid);
    }

    @Override
    public DeletePrivateKeyResponse delete(String uuid) {
        validateIdentifier(uuid);
        return transport.deleteObject(DeletePrivateKeyResponse.class, "security", "keys", uuid);
    }

    private static void validateIdentifier(String uuid) {
        if (uuid == null || uuid.isBlank() || uuid.equals(".") || uuid.equals("..")
                || uuid.codePoints().anyMatch(c -> Character.isWhitespace(c)
                || Character.isSpaceChar(c) || Character.isISOControl(c))) {
            throw new IllegalArgumentException("Private key identifier must be nonblank without whitespace, controls," +
                    " or dot segments.");
        }
    }
}
