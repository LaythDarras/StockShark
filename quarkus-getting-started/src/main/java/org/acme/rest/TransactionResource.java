package org.acme.rest;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.acme.dto.PaginatedResponse;
import org.acme.dto.TransactionDTO;
import org.acme.entity.Transaction;
import org.acme.service.TransactionService;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/api/stock/transactions")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class TransactionResource {

    @Inject
    TransactionService transactionService;

    @Context
    Principal principal;

    @GET
    public PaginatedResponse<TransactionDTO> getAllTransactions(
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size,
            @QueryParam("type") String type,
            @QueryParam("fromDate") String fromDate,
            @QueryParam("toDate") String toDate) {
        PaginatedResponse<Transaction> response = transactionService.getAllTransactions(page, size, type, fromDate, toDate);
        List<TransactionDTO> dtos = response.getData().stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
        return new PaginatedResponse<>(
            dtos,
            page,
            size,
            response.getTotal()
        );
    }

    private TransactionDTO convertToDTO(Transaction transaction) {
        TransactionDTO dto = new TransactionDTO();
        dto.setId(transaction.getId());
        dto.setProductName(transaction.getProduct().getName());
        dto.setTransactionDate(transaction.getTransactionDate());
        dto.setType(transaction.getType().toString());
        dto.setQuantity(transaction.getQuantity());
        dto.setTakenBy(transaction.getTakenBy());
        dto.setNotes(transaction.getNotes());
        return dto;
    }

    @POST
    public Response createTransaction(Transaction transaction) {
        try {
            if (principal != null) {
                // Set takenBy to the logged-in user's name, overriding frontend value
                transaction.setTakenBy(principal.getName());
            }
            Transaction created = transactionService.createTransaction(transaction);
            return Response.status(Response.Status.CREATED).entity(created).build();
        } catch (WebApplicationException e) {
            return Response.status(e.getResponse().getStatus())
                    .entity(e.getMessage())
                    .build();
        }
    }

    @GET
    @Path("/product/{productId}")
    public PaginatedResponse<TransactionDTO> getTransactionsByProduct(
            @PathParam("productId") Long productId,
            @QueryParam("page") @DefaultValue("0") int page,
            @QueryParam("size") @DefaultValue("20") int size) {
        PaginatedResponse<Transaction> response = transactionService.getTransactionsByProduct(productId, page, size);
        List<TransactionDTO> dtos = response.getData().stream()
            .map(this::convertToDTO)
            .collect(Collectors.toList());
        return new PaginatedResponse<>(
            dtos,
            page,
            size,
            response.getTotal()
        );
    }

    @GET
    @Path("/stats/daily")
    public Map<LocalDate, Map<String, Object>> getDailyTransactionStats(
            @QueryParam("fromDate") String fromDate,
            @QueryParam("toDate") String toDate) {
        return transactionService.getDailyTransactionStats(fromDate, toDate);
    }

    @GET
    @Path("/stats/monthly")
    public Map<String, Map<String, Object>> getMonthlyTransactionStats(
            @QueryParam("year") int year) {
        return transactionService.getMonthlyTransactionStats(year);
    }
}
