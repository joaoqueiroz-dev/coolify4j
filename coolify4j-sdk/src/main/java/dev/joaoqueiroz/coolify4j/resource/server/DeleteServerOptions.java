package dev.joaoqueiroz.coolify4j.resource.server;

/**
 * Explicit deletion choices. All SDK defaults are false, including physical
 * resource removal (the upstream default is true). This does not make deletion
 * non-destructive: server records, links, and remote jobs may still be affected.
 *
 * @param force                     sends force
 * @param deleteFromProvider        sends delete_from_provider
 * @param removeSshKey              sends remove_ssh_key
 * @param removeResourcesFromServer sends remove_resources_from_server
 */
public record DeleteServerOptions(boolean force, boolean deleteFromProvider, boolean removeSshKey,
                                  boolean removeResourcesFromServer) {
    /**
     * {@return conservative SDK defaults with all flags false}
     */
    public static DeleteServerOptions defaults() {
        return new DeleteServerOptions(false, false, false, false);
    }

    /**
     * {@return a builder with every flag false}
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Mutable deletion-option builder; builds immutable snapshots.
     */
    public static final class Builder {
        private boolean force;
        private boolean deleteFromProvider;
        private boolean removeSshKey;
        private boolean removeResourcesFromServer;

        private Builder() {
        }

        /**
         * Sets force. May delete primary resources and requires deploy permission.
         *
         * @param value explicit choice
         * @return this builder
         */
        public Builder force(boolean value) {
            this.force = value;
            return this;
        }

        /**
         * Sets delete_from_provider. May permanently delete a linked cloud instance; requires deploy permission.
         *
         * @param value explicit choice
         * @return this builder
         */
        public Builder deleteFromProvider(boolean value) {
            this.deleteFromProvider = value;
            return this;
        }

        /**
         * Sets remove_ssh_key. May remove the SSH key from authorized_keys on an empty server.
         *
         * @param value explicit choice
         * @return this builder
         */
        public Builder removeSshKey(boolean value) {
            this.removeSshKey = value;
            return this;
        }

        /**
         * Sets remove_resources_from_server. Controls physical resource cleanup; relevant even for additional
         * destinations.
         *
         * @param value explicit choice
         * @return this builder
         */
        public Builder removeResourcesFromServer(boolean value) {
            this.removeResourcesFromServer = value;
            return this;
        }

        /**
         * {@return an immutable snapshot}
         */
        public DeleteServerOptions build() {
            return new DeleteServerOptions(force, deleteFromProvider, removeSshKey, removeResourcesFromServer);
        }
    }
}
