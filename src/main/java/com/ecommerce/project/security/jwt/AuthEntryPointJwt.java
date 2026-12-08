package com.ecommerce.project.security.jwt;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * Returns a JSON 401 for unauthenticated requests.
 *
 * <p>A missing or expired token is a normal client condition, so it is logged
 * as a WARN together with the HTTP method and path. It used to be logged as an
 * ERROR without any endpoint information, which filled the logs with
 * "Unauthorized error" lines that could not be traced back to a request.</p>
 */
@Component
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

    private static final Logger logger = LoggerFactory.getLogger(AuthEntryPointJwt.class);

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException, ServletException {
        String reason = (String) request.getAttribute(AuthTokenFilter.JWT_ERROR_ATTRIBUTE);
        if (reason == null || reason.isBlank()) {
            reason = authException.getMessage();
        }
        logger.warn("Unauthorized {} {} - {}", request.getMethod(), request.getRequestURI(), reason);

        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);

        final Map<String, Object> body = new HashMap<>();
        body.put("status", HttpServletResponse.SC_UNAUTHORIZED);
        body.put("error", "Unauthorized");
        body.put("message", authException.getMessage());
        body.put("path", request.getRequestURI());

        final ObjectMapper mapper = new ObjectMapper();  //ObjectMapper maps this into jason response
        mapper.writeValue(response.getOutputStream(), body);
    }

}


/*Example - When someone trys to access protected API without logging in so, instead of showing blank page op html error page
which is not that user-friendly so this class is going to help us return a clear JASON based response which will have some details
of what the error has having so, how we're doing this with the help of AuthenticationEntryPont interface which is inbuild.

commence method
*/
