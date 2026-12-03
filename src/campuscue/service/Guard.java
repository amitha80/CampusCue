package campuscue.service;

import campuscue.exceptions.AuthorizationException;
import campuscue.model.Student;
import campuscue.model.User;

/**
 * Small helper used by every service to enforce role checks server-side
 * (blueprint 13.1: hiding a Swing button is not enough).
 */
final class Guard {

    private Guard() {
    }

    static User requireUser(User actor) throws AuthorizationException {
        if (actor == null) {
            throw new AuthorizationException("You must be logged in to do that.");
        }
        if (!actor.isActive()) {
            throw new AuthorizationException("Your account is inactive.");
        }
        return actor;
    }

    static Student requireStudent(User actor) throws AuthorizationException {
        requireUser(actor);
        if (!(actor instanceof Student)) {
            throw new AuthorizationException("Only students can do that.");
        }
        return (Student) actor;
    }

    static void requireApprover(User actor) throws AuthorizationException {
        requireUser(actor);
        if (!actor.canApproveEvents()) {
            throw new AuthorizationException("Only administrators can approve or reject events.");
        }
    }

    static void requireUserManager(User actor) throws AuthorizationException {
        requireUser(actor);
        if (!actor.canManageUsers()) {
            throw new AuthorizationException("Only administrators can manage users.");
        }
    }
}
