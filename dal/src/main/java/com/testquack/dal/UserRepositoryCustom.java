package com.testquack.dal;


import com.testquack.beans.User;

import java.util.List;

public interface UserRepositoryCustom {

    public List<User> suggestUsers(String organizationId, String literal);

    /**
     * Users (deleted ones included) in the organization's users collection whose email equals
     * the given one, ignoring case and surrounding whitespace. Reads the same collection as
     * {@link CommonRepository#find}, not Spring Data's default collection for User.
     */
    public List<User> usersWithEmail(String organizationId, String email);
}
