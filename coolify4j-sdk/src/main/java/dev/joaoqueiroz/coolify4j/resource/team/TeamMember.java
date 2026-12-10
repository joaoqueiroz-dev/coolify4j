package dev.joaoqueiroz.coolify4j.resource.team;

/**
 * Immutable member metadata. Missing fields remain null. Explicit accessors may
 * contain personal information; text representations redact all values. Membership
 * roles are not exposed because the inspected API hides the membership pivot.
 *
 * @param id    numeric user identifier, including zero for the root user
 * @param name  member name
 * @param email member email address; handle as personal information
 */
public record TeamMember(Long id, String name, String email) {
    @Override
    public String toString() {
        return "TeamMember[metadata=redacted]";
    }
}
