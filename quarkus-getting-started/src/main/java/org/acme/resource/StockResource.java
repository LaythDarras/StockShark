package org.acme.resource;

import java.util.Map;

import org.acme.dto.PaginatedResponse;
import org.acme.entity.Product;
import org.acme.service.StockService;

import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/stock")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed("user")
public class StockResource {

    @Inject
    StockService stockService;

@GET
@Path("/count")
public Response getTotalProductCount() {
    int totalCount = stockService.getTotalProductCount();
    return Response.ok(totalCount).build();
}

@GET
    public Response getAllStock(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size,
            @QueryParam("productName") String productName,
            @QueryParam("category") String category,
            @QueryParam("status") String status,
            @QueryParam("minPrice") Double minPrice,
            @QueryParam("maxPrice") Double maxPrice) {
        PaginatedResponse<Product> response = stockService.getAllStock(
            page, size, productName, category, status, minPrice, maxPrice, null, null);
        return Response.ok(response).build();
    }

    @GET
    @Path("/{id}")
    public Response getStock(@PathParam("id") Long id) {
        Product product = stockService.getStock(id);
        if (product == null) {
            return Response.status(404).build();
        }
        return Response.ok(product).build();
    }

    @GET
    @Path("/low")
    public Response getLowStock(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size) {
        PaginatedResponse<Product> response = stockService.getLowStock(page, size);
        return Response.ok(response).build();
    }

    @PUT
    @Path("/{id}")
    public Response updateStock(@PathParam("id") Long id, Product product) {
        Product updated = stockService.updateStock(id, product);
        if (updated == null) {
            return Response.status(404).build();
        }
        return Response.ok(updated).build();
    }

    @DELETE
    @Path("/{id}")
    public Response deleteStock(@PathParam("id") Long id) {
        boolean deleted = stockService.deleteStock(id);
        if (!deleted) {
            return Response.status(404).build();
        }
        return Response.ok().build();
    }

    @GET
    @Path("/stats")
    public Response getStockStats() {
        Map<String, Integer> stats = stockService.getStockStats();
        return Response.ok(stats).build();
    }
}
