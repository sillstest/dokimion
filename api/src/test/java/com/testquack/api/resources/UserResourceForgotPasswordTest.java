package com.testquack.api.resources;

import com.testquack.api.security.DbAuthProvider;
import com.testquack.api.utils.SendEmail;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Response;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;

import static org.hamcrest.CoreMatchers.is;
import static org.junit.Assert.assertThat;

/**
 * Forgot-password with email off: a 503 for every login, before any lookup or temporary password.
 * The user service and the reset store are left null, so reaching either would fail the test.
 */
public class UserResourceForgotPasswordTest {

    @Test
    public void emailOffAnswers503AndIssuesNothing() throws Exception {
        UserResource resource = new UserResource();
        set(resource, UserResource.class, "authProvider", new DbAuthProvider());
        set(resource, UserResource.class, "sendEmail", emailOff());
        set(resource, BaseResource.class, "request", request());

        for (String login : new String[] {"admin", "no-such-login", "", null}) {
            Response response = resource.sendEmail(login);
            assertThat(response.getStatus(), is(503));
            assertThat(response.getEntity(), is((Object) UserResource.EMAIL_OFF));
        }
    }

    /** SendEmail with no settings: its package-private constructor is out of reach from here. */
    private static SendEmail emailOff() {
        return new SendEmail() {
            @Override
            public boolean isEnabled() {
                return false;
            }
        };
    }

    private static HttpServletRequest request() {
        return (HttpServletRequest) Proxy.newProxyInstance(HttpServletRequest.class.getClassLoader(),
                new Class<?>[] {HttpServletRequest.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getRemoteAddr")) return "10.0.0.1";
                    Class<?> type = method.getReturnType();
                    if (type == boolean.class) return false;
                    if (type == int.class || type == long.class) return 0;
                    return null;
                });
    }

    private static void set(Object target, Class<?> owner, String name, Object value) throws Exception {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}
