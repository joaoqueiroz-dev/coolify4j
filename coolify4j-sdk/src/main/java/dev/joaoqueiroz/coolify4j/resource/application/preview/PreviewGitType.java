package dev.joaoqueiroz.coolify4j.resource.application.preview;

/**
 * Git provider values accepted for outgoing preview requests. Responses retain unknown strings.
 */
public enum PreviewGitType {
    /**
     * GitHub pull request refs.
     */
    GITHUB("github"),
    /**
     * GitLab merge request refs.
     */
    GITLAB("gitlab"),
    /**
     * Gitea pull request commits.
     */
    GITEA("gitea"),
    /**
     * Bitbucket previews, requiring an explicit commit.
     */
    BITBUCKET("bitbucket");

    private final String wireValue;

    PreviewGitType(String wireValue) {
        this.wireValue = wireValue;
    }

    /**
     * {@return exact API provider value}
     */
    public String wireValue() {
        return wireValue;
    }
}
