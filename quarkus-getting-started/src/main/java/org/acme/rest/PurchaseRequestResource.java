package org.acme.rest;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.acme.entity.PurchaseRequest;
import org.acme.repository.ProductRepository;
import org.acme.repository.PurchaseRequestRepository;
import org.acme.service.PurchaseRequestService;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Context;

@Path("/api/purchase-requests")
@Produces(MediaType.APPLICATION_JSON)
@Consumes({MediaType.APPLICATION_JSON, MediaType.MULTIPART_FORM_DATA})
public class PurchaseRequestResource {

    @Inject
    PurchaseRequestService service;

    @Inject
    PurchaseRequestRepository repository;

    @Inject
    ProductRepository productRepository;

    @Context
    SecurityContext securityContext;

    @GET
    public List<PurchaseRequest> listAll() {
        return service.listAll();
    }

    @POST
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    public Response create(
            @org.jboss.resteasy.reactive.PartType(MediaType.TEXT_PLAIN) @FormParam("productId") Long productId,
            @org.jboss.resteasy.reactive.PartType(MediaType.TEXT_PLAIN) @FormParam("quantity") Integer quantity,
            @org.jboss.resteasy.reactive.PartType(MediaType.TEXT_PLAIN) @FormParam("urgency") String urgency,
            @org.jboss.resteasy.reactive.PartType(MediaType.TEXT_PLAIN) @FormParam("justification") String justification,
            @org.jboss.resteasy.reactive.RestForm FileUpload document) {
        
        PurchaseRequest request = new PurchaseRequest();
        request.setProduct(productRepository.findById(productId));
        request.setQuantity(quantity);
        request.setUrgency(urgency);
        request.setJustification(justification);
        
        if (document != null) {
            try {
                String fileName = "purchase_" + System.currentTimeMillis() + "_" + document.fileName();
                String filePath = "docs/" + fileName;
                File uploadDir = new File("docs");
                if (!uploadDir.exists()) {
                    uploadDir.mkdirs();
                }
                // Use InputStream to save the file
                java.nio.file.Files.copy(
                    document.uploadedFile(),
                    new File(filePath).toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING
                );
                request.setDocumentPath(filePath);
            } catch (Exception e) {
                return Response
                    .status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of(
                        "error", "Failed to process document upload",
                        "message", e.getMessage()
                    ))
                    .build();
            }
        }
        
        PurchaseRequest created = service.create(request);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    @PUT
    @Path("/{id}/status")
    public Response updateStatus(@PathParam("id") Long id, @QueryParam("status") String status, @QueryParam("justification") String justification) {
        if (securityContext == null || securityContext.getUserPrincipal() == null) {
            return Response.status(Response.Status.FORBIDDEN)
                .entity(Map.of("error", "Unauthorized", "message", "User not authenticated"))
                .build();
        }
        String email = securityContext.getUserPrincipal().getName();
        if (!"admin@linsoft.com".equals(email)) {
            return Response.status(Response.Status.FORBIDDEN)
                .entity(Map.of("error", "Forbidden", "message", "Only admin@linsoft.com can change purchase status"))
                .build();
        }
        try {
            PurchaseRequest updated = service.updateStatus(id, status, justification);
            return Response.ok(updated).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity(Map.of(
                        "error", "Invalid request",
                        "message", e.getMessage(),
                        "validStatuses", List.of("Pending Approval", "Approved", "Completed", "Rejected")
                    ))
                    .build();
        } catch (IllegalStateException e) {
            return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of(
                        "error", "Invalid state transition",
                        "message", e.getMessage(),
                        "requiredFields", status.equals("Rejected") ? 
                            List.of("justification") : List.of()
                    ))
                    .build();
        } catch (Exception e) {
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity(Map.of(
                        "error", "Failed to update status",
                        "message", e.getMessage(),
                        "cause", e.getCause() != null ? e.getCause().getMessage() : "Unknown"
                    ))
                    .build();
        }
    }

    @GET
    @Path("/{id}")
    public Response getById(@PathParam("id") Long id) {
        PurchaseRequest request = service.findById(id);
        if (request == null) {
            return Response.status(Response.Status.NOT_FOUND).build();
        }
        return Response.ok(request).build();
    }

    @GET
    @Path("/stats")
    public Response getStats() {
        long totalRequests = repository.count();
        long pendingApprovals = repository.count("status = ?1", "Pending Approval");
        long lowStockItems = productRepository.count("p.currentStock < p.minLevel");
        
        Map<String, Long> stats = new HashMap<>();
        stats.put("totalRequests", totalRequests);
        stats.put("pendingApprovals", pendingApprovals);
        stats.put("lowStockItems", lowStockItems);
        
        return Response.ok(stats).build();
    }
}
