package org.acme.exception;

import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.HashMap;
import java.util.Map;

@Provider
public class ErrorMapper implements ExceptionMapper<Exception> {

    @Override
    public Response toResponse(Exception e) {
        int code = Response.Status.INTERNAL_SERVER_ERROR.getStatusCode();
        if (e instanceof WebApplicationException) {
            code = ((WebApplicationException) e).getResponse().getStatus();
        }

        Map<String, Object> result = new HashMap<>();
        result.put("error", e.getMessage());
        result.put("code", code);

        return Response.status(code)
                .entity(result)
                .build();
    }
}