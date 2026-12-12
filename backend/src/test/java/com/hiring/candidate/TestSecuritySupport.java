package com.hiring.candidate;

import com.hiring.candidate.components.security.UserPrincipal;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

public final class TestSecuritySupport {

    private TestSecuritySupport() {
    }

    public static UserPrincipal adminPrincipal() {
        return new UserPrincipal(1L, "admin@acme.io", 10L, "ADMIN");
    }

    public static UserPrincipal memberPrincipal() {
        return new UserPrincipal(2L, "member@acme.io", 10L, "MEMBER");
    }

    public static HandlerMethodArgumentResolver principalResolver(UserPrincipal principal) {
        return new HandlerMethodArgumentResolver() {
            @Override
            public boolean supportsParameter(MethodParameter parameter) {
                return UserPrincipal.class.isAssignableFrom(parameter.getParameterType());
            }

            @Override
            public Object resolveArgument(
                    MethodParameter parameter,
                    ModelAndViewContainer mavContainer,
                    NativeWebRequest webRequest,
                    WebDataBinderFactory binderFactory) {
                return principal;
            }
        };
    }
}
