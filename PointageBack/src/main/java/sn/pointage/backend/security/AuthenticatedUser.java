package sn.pointage.backend.security;

import sn.pointage.backend.user.model.Role;

public record AuthenticatedUser(
    Long userId,
    String email,
    Role role
) {}
