package org.acme.rest;

import java.util.List;
import java.util.stream.Collectors;

import org.acme.dto.UserDTO;
import org.acme.entity.User;
import org.acme.service.UserService;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@Path("/users")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class UserResource {

    @Inject
    UserService userService;

    @Inject
    SecurityContext securityContext;

    @GET
    @Path("/pending")
    public Response getPendingUsers() {
        List<User> pendingUsers = userService.getPendingUsers(securityContext);
        List<UserDTO> userDTOs = pendingUsers.stream()
            .map(user -> new UserDTO(user.getId(), user.getEmail(), user.getFullName(), user.getApprovalStatus(), user.getCreatedAt()))
            .collect(Collectors.toList());
        return Response.ok(userDTOs).build();
    }

    @GET
    @Path("/me")
    public Response getCurrentUser() {
        User currentUser = userService.getCurrentUser(securityContext);
        if (currentUser == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        UserDTO userDTO = new UserDTO(currentUser.getId(), currentUser.getEmail(), currentUser.getFullName(), currentUser.getApprovalStatus(), currentUser.getCreatedAt());
        return Response.ok(userDTO).build();
    }

    @POST
    @Path("/{id}/approve")
    public Response approveUser(@PathParam("id") Long id) {
        userService.approveUser(id);
        return Response.ok().build();
    }

    @POST
    @Path("/{id}/reject")
    public Response rejectUser(@PathParam("id") Long id) {
        userService.rejectUser(id);
        return Response.ok().build();
    }
}
