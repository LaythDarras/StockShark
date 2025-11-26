package org.acme.resource;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import org.acme.dto.ProductDTO;
import org.acme.entity.Product;
import org.acme.repository.ProductRepository;
import org.acme.service.ProductService;

import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.OPTIONS;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/stock/products")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class ProductResource {

    private static final Logger LOGGER = Logger.getLogger(ProductResource.class.getName());

    @Inject
    ProductRepository productRepository;
    
    @Inject
    ProductService productService;

    @GET
    @Path("/view")
    public List<ProductDTO> getAllProductsFromView(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size) {
        LOGGER.info("Retrieving products view page " + page + " with size " + size);
        List<ProductDTO> products = productService.getAllProductsFromView(page, size);
        LOGGER.info("Retrieved " + products.size() + " products");
        products.forEach(p -> 
            LOGGER.info("Product " + p.getId() + 
                       " - Name: " + p.getName() + 
                       ", Stock: " + p.getCurrentStock() +
                       ", Min: " + p.getMinLevel() +
                       ", Price: " + p.getUnitPrice())
        );
        return products;
    }

    @POST
    public Response createProduct(@Valid Product product) {
        LOGGER.info("Creating new product: " + product.getName());
        try {
            Product created = productRepository.create(product);
            LOGGER.info("Created product with ID: " + created.getId());
            return Response.ok(created).build();
        } catch (RuntimeException e) {
            if (e.getMessage() != null && e.getMessage().contains("already exists")) {
                LOGGER.warning("Duplicate product: " + product.getName());
                return Response.status(Response.Status.CONFLICT)
                    .entity(Map.of(
                        "error", "Duplicate product",
                        "message", e.getMessage(),
                        "timestamp", Instant.now()
                    ))
                    .build();
            }
            LOGGER.severe("Error creating product: " + e.getMessage());
            return handleException(e, "Validation failed");
        }
    }

    @GET
    @Path("/{id}")
    public Response getProductById(@PathParam("id") Long id) {
        LOGGER.info("Retrieving product with ID: " + id);
        Product product = productRepository.findById(id);
        if (product == null) {
            LOGGER.warning("Product not found with ID: " + id);
            return handleNotFound(id);
        }
        LOGGER.info("Retrieved product with ID: " + id);
        return Response.ok(product).build();
    }

    @PUT
    @Path("/{id}")
    public Response updateProduct(@PathParam("id") Long id, Product product) {
        LOGGER.info("Updating product with ID: " + id);
        try {
            product.setId(id);
            Product updated = productRepository.update(product);
            LOGGER.info("Updated product with ID: " + id);
            return Response.ok(updated).build();
        } catch (Exception e) {
            LOGGER.severe("Error updating product: " + e.getMessage());
            return handleException(e, "Update failed");
        }
    }

    @DELETE
    @Path("/{id}")
    public Response deleteProduct(@PathParam("id") Long id) {
        LOGGER.info("Deleting product with ID: " + id);
        try {
            productRepository.delete(id);
            LOGGER.info("Deleted product with ID: " + id);
            return Response.noContent().build();
        } catch (Exception e) {
            LOGGER.warning("Error deleting product: " + e.getMessage());
            return handleNotFound(id);
        }
    }

    @OPTIONS
    public Response options() {
        LOGGER.info("Handling CORS options request");
        return Response.ok()
            .header("Access-Control-Allow-Origin", "http://localhost:3000")
            .header("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS")
            .header("Access-Control-Allow-Headers", "Content-Type, Accept, Origin, Authorization")
            .header("Access-Control-Allow-Credentials", "true")
            .header("Access-Control-Max-Age", "86400")
            .build();
    }

    private Response handleException(Exception e, String error) {
        return Response.status(Response.Status.BAD_REQUEST)
            .entity(Map.of(
                "error", error,
                "message", e.getMessage(),
                "timestamp", Instant.now()
            ))
            .build();
    }

    private Response handleNotFound(Long id) {
        return Response.status(Response.Status.NOT_FOUND)
            .entity(Map.of(
                "error", "Product not found",
                "message", "No product found with id: " + id,
                "timestamp", Instant.now()
            ))
            .build();
    }
}
