package dev.joaoqueiroz.coolify4j.resource.application;

/**
 * Outgoing ApplicationSource values; response metadata preserves unknown strings separately.
 */
public enum ApplicationSource {
    /**
     * Wire value public.
     */
    PUBLIC_GIT("public"),
    /**
     * Wire value private-github-app.
     */
    GITHUB_APP("private-github-app"),
    /**
     * Wire value private-gitea-app.
     */
    GITEA_APP("private-gitea-app"),
    /**
     * Wire value private-deploy-key.
     */
    DEPLOY_KEY("private-deploy-key"),
    /**
     * Wire value dockerfile.
     */
    DOCKERFILE("dockerfile"),
    /**
     * Wire value dockerimage.
     */
    DOCKER_IMAGE("dockerimage");
    private final String wireValue;

    ApplicationSource(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return the exact API value}
     */
    public String wireValue() {
        return wireValue;
    }
}
