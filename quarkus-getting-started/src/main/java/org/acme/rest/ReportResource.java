package org.acme.rest;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javax.imageio.ImageIO;

import org.acme.entity.ReportEntity;
import org.acme.repository.ProductRepository;
import org.acme.repository.ReportRepository;
import org.acme.service.StockService;
import org.acme.service.TransactionService;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.StandardBarPainter;
import org.jfree.chart.title.TextTitle;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

@Path("/api/reports")
@RequestScoped
@jakarta.annotation.security.RolesAllowed("REPORT_GENERATOR")
public class ReportResource {

    private static final Logger LOGGER = Logger.getLogger(ReportResource.class.getName());

    @Inject
    ReportRepository reportRepository;

    @Inject
    TransactionService transactionService;

    @Inject
    ProductRepository productRepository;

    @Inject
    SecurityContext securityContext;

    @Inject
    StockService stockService;

    // Initialize chart theme for consistent styling
    static {
        // Create a custom chart theme
        StandardChartTheme chartTheme = new StandardChartTheme("CustomTheme");
        chartTheme.setExtraLargeFont(new Font("Arial", Font.PLAIN, 16));
        chartTheme.setLargeFont(new Font("Arial", Font.PLAIN, 14));
        chartTheme.setRegularFont(new Font("Arial", Font.PLAIN, 12));
        
        // Customize colors
        chartTheme.setPlotBackgroundPaint(Color.WHITE);
        chartTheme.setChartBackgroundPaint(Color.WHITE);
        chartTheme.setDomainGridlinePaint(Color.LIGHT_GRAY);
        chartTheme.setRangeGridlinePaint(Color.LIGHT_GRAY);
        
        // Bar chart customization
        chartTheme.setBarPainter(new StandardBarPainter());
        chartTheme.setShadowVisible(false);
        
        // Apply the theme
        ChartFactory.setChartTheme(chartTheme);
    }

    // New method to generate stock bar chart
    private Image generateStockBarChart(LocalDate start, LocalDate end) throws Exception {
        var stockStats = stockService.getStockStats();
        if (stockStats == null || stockStats.isEmpty()) {
            LOGGER.warning("No stock data available for bar chart");
            return null;
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        dataset.addValue(stockStats.getOrDefault("totalStock", 0), "Stock", "Total Stock");
        dataset.addValue(stockStats.getOrDefault("lowStock", 0), "Stock", "Low Stock");
        dataset.addValue(stockStats.getOrDefault("outOfStock", 0), "Stock", "Out of Stock");

        JFreeChart chart = ChartFactory.createBarChart(
            "Stock Overview",
            "Category",
            "Count",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, new Color(79, 129, 189));
        renderer.setDrawBarOutline(false);
        renderer.setShadowVisible(false);

        customizeChartAppearance(chart);

        BufferedImage bufferedImage = chart.createBufferedImage(800, 500);
        BufferedImage jpegImage = new BufferedImage(
            bufferedImage.getWidth(),
            bufferedImage.getHeight(),
            BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = jpegImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, jpegImage.getWidth(), jpegImage.getHeight());
        g2d.drawImage(bufferedImage, 0, 0, null);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(jpegImage, "jpeg", baos);
        byte[] imageBytes = baos.toByteArray();

        Image chartImage = Image.getInstance(imageBytes);
        chartImage.scaleToFit(600, 400);
        chartImage.setAlignment(Image.ALIGN_CENTER);

        return chartImage;
    }

    // New method to generate stock line chart (example: stock changes over time)
    private Image generateStockLineChart(LocalDate start, LocalDate end) throws Exception {
        // For simplicity, reuse transactionService to get daily stock transactions count
        var dailyStockTransactions = transactionService.getDailyTransactionStats(start.toString(), end.toString());
        if (dailyStockTransactions == null || dailyStockTransactions.isEmpty()) {
            LOGGER.warning("No stock transaction data available for line chart");
            return null;
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        dailyStockTransactions.forEach((date, stats) -> {
            Number totalQuantity = stats.containsKey("totalQuantity") ? (Number) stats.get("totalQuantity") : 0;
            dataset.addValue(totalQuantity.doubleValue(), "Stock Transactions", date.toString());
        });

        JFreeChart chart = ChartFactory.createLineChart(
            "Stock Transactions Trend",
            "Date",
            "Quantity",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        CategoryPlot plot = chart.getCategoryPlot();
        plot.getRenderer().setSeriesPaint(0, new Color(155, 187, 89));
        plot.getRenderer().setSeriesStroke(0, new BasicStroke(2.5f));

        customizeChartAppearance(chart);

        BufferedImage bufferedImage = chart.createBufferedImage(800, 500);
        BufferedImage jpegImage = new BufferedImage(
            bufferedImage.getWidth(),
            bufferedImage.getHeight(),
            BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = jpegImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, jpegImage.getWidth(), jpegImage.getHeight());
        g2d.drawImage(bufferedImage, 0, 0, null);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(jpegImage, "jpeg", baos);
        byte[] imageBytes = baos.toByteArray();

        Image chartImage = Image.getInstance(imageBytes);
        chartImage.scaleToFit(600, 400);
        chartImage.setAlignment(Image.ALIGN_CENTER);

        return chartImage;
    }

    // New method to generate stock pie chart (example: stock status distribution)
    private Image generateStockPieChart(LocalDate start, LocalDate end) throws Exception {
        var stockStats = stockService.getStockStats();
        if (stockStats == null || stockStats.isEmpty()) {
            LOGGER.warning("No stock data available for pie chart");
            return null;
        }

        DefaultPieDataset dataset = new DefaultPieDataset();
        dataset.setValue("In Stock", stockStats.getOrDefault("totalStock", 0) - stockStats.getOrDefault("lowStock", 0) - stockStats.getOrDefault("outOfStock", 0));
        dataset.setValue("Low Stock", stockStats.getOrDefault("lowStock", 0));
        dataset.setValue("Out of Stock", stockStats.getOrDefault("outOfStock", 0));

        JFreeChart chart = ChartFactory.createPieChart(
            "Stock Status Distribution",
            dataset,
            true,
            true,
            false
        );

        PiePlot plot = (PiePlot) chart.getPlot();
        plot.setSectionPaint("In Stock", new Color(79, 129, 189));
        plot.setSectionPaint("Low Stock", new Color(255, 165, 0)); // Orange
        plot.setSectionPaint("Out of Stock", new Color(192, 80, 77));
        plot.setShadowPaint(null);
        plot.setLabelBackgroundPaint(null);
        plot.setOutlinePaint(null);

        customizeChartAppearance(chart);

        BufferedImage bufferedImage = chart.createBufferedImage(800, 500);
        BufferedImage jpegImage = new BufferedImage(
            bufferedImage.getWidth(),
            bufferedImage.getHeight(),
            BufferedImage.TYPE_INT_RGB
        );

        Graphics2D g2d = jpegImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, jpegImage.getWidth(), jpegImage.getHeight());
        g2d.drawImage(bufferedImage, 0, 0, null);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(jpegImage, "jpeg", baos);
        byte[] imageBytes = baos.toByteArray();

        Image chartImage = Image.getInstance(imageBytes);
        chartImage.scaleToFit(600, 400);
        chartImage.setAlignment(Image.ALIGN_CENTER);

        return chartImage;
    }

    @POST
    @Path("/generate")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces("application/pdf")
    @jakarta.annotation.security.RolesAllowed({"REPORT_GENERATOR", "user"})
    @Transactional
    public Response generateReport(ReportRequest request) {
        try {
            // Log authenticated user info
            if (securityContext != null && securityContext.getUserPrincipal() != null) {
                LOGGER.info("Authenticated user: " + securityContext.getUserPrincipal().getName());
                LOGGER.info("User has role REPORT_GENERATOR: " + securityContext.isUserInRole("REPORT_GENERATOR"));
                LOGGER.info("User has role user: " + securityContext.isUserInRole("user"));
            } else {
                LOGGER.warning("No authenticated user found in security context");
            }

            String transactionTypeFilter = getTransactionTypeFilter(request.getReportType());

            // Validate input
            Response validationResponse = validateRequest(request);
            if (validationResponse != null) {
                return validationResponse;
            }

            LocalDate start = LocalDate.parse(request.getStartDate());
            LocalDate end = LocalDate.parse(request.getEndDate());

            byte[] pdfContent = generatePdf(request, start, end, transactionTypeFilter);

            // Save report to database
            String reportName = generateReportName(request);
            ReportEntity reportEntity = new ReportEntity();
            reportEntity.setName(reportName);
            reportEntity.setContent(pdfContent);
            reportEntity.setCreatedAt(java.time.LocalDateTime.now());
            reportRepository.persist(reportEntity);
            LOGGER.info("Saved report to database with id: " + reportEntity.getId());

            return Response.ok(new ByteArrayInputStream(pdfContent))
                    .header("Content-Disposition", "attachment; filename=\"" + reportName + ".pdf\"")
                    .build();
        } catch (DocumentException e) {
            LOGGER.log(Level.SEVERE, "Error generating PDF report", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Error generating report\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Unexpected error", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Unexpected error occurred\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
    }

    @GET
    @Path("/chart")
    @Produces("application/pdf")
    @jakarta.annotation.security.RolesAllowed({"REPORT_GENERATOR", "user"})
    public Response generateChartOnlyPdf(@jakarta.ws.rs.QueryParam("startDate") String startDateStr,
                                       @jakarta.ws.rs.QueryParam("endDate") String endDateStr,
                                       @jakarta.ws.rs.QueryParam("reportType") String reportType,
                                       @jakarta.ws.rs.QueryParam("chartType") String chartType) {
        try {
            if (startDateStr == null || endDateStr == null) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("{\"error\": \"startDate and endDate query parameters are required\"}")
                        .type(MediaType.APPLICATION_JSON)
                        .build();
            }
            LocalDate start = LocalDate.parse(startDateStr);
            LocalDate end = LocalDate.parse(endDateStr);
            if (end.isBefore(start)) {
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("{\"error\": \"endDate must be after startDate\"}")
                        .type(MediaType.APPLICATION_JSON)
                        .build();
            }

            String transactionTypeFilter = getTransactionTypeFilter(reportType);

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(com.lowagie.text.PageSize.A4, 36, 36, 54, 54);
            PdfWriter.getInstance(document, baos);
            document.open();

            Image chartImage = generateBackendChart(start, end, chartType != null ? chartType : "bar");
            if (chartImage != null) {
                chartImage.scaleToFit(500, 300);
                chartImage.setAlignment(Image.ALIGN_CENTER);
                document.add(chartImage);
            } else {
                document.add(new Paragraph("No chart data available for the given date range."));
            }

            document.close();

            byte[] pdfBytes = baos.toByteArray();
            return Response.ok(new ByteArrayInputStream(pdfBytes))
                    .header("Content-Disposition", "inline; filename=\"chart_only.pdf\"")
                    .build();

        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error generating chart-only PDF", e);
            e.printStackTrace();
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Error generating chart PDF\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
    }

    private String generateReportName(ReportRequest request) {
        String prefix = "rep";
        if ("stock".equalsIgnoreCase(request.getReportType())) {
            prefix += "Stock";
        } else if ("take_out".equalsIgnoreCase(request.getReportType()) || "restock".equalsIgnoreCase(request.getReportType())) {
            prefix += "Transaction";
        } else {
            prefix += "Report";
        }
        return prefix + System.currentTimeMillis();
    }

    @GET
    @Path("/list")
    @Produces(MediaType.APPLICATION_JSON)
    @jakarta.annotation.security.RolesAllowed("REPORT_GENERATOR")
    public Response listReports() {
        try {
            var summaries = reportRepository.listAllSummaries();
            return Response.ok(summaries, MediaType.APPLICATION_JSON).build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error listing reports", e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Error retrieving reports\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
    }

    @GET
    @Path("/{id}")
    @Produces("application/pdf")
    @jakarta.annotation.security.RolesAllowed("REPORT_GENERATOR")
    public Response getReportById(@PathParam("id") Long id) {
        try {
            LOGGER.info("Fetching report with id: " + id);
            ReportEntity report = reportRepository.findById(id);
            if (report == null) {
                LOGGER.warning("Report not found with id: " + id);
                return Response.status(Response.Status.NOT_FOUND)
                        .entity("{\"error\": \"Report not found\"}")
                        .type(MediaType.APPLICATION_JSON)
                        .build();
            }
            LOGGER.info("Report found with id: " + id + ", content length: " + (report.getContent() != null ? report.getContent().length : "null"));
            return Response.ok(new ByteArrayInputStream(report.getContent()))
                    .header("Content-Disposition", "inline; filename=\"" + report.getName() + ".pdf\"")
                    .build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error retrieving report with id: " + id, e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Error retrieving report\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
    }

    @GET
    @Path("/download/{id}")
    @Produces("application/pdf")
    @jakarta.annotation.security.RolesAllowed("REPORT_GENERATOR")
    public Response downloadReportById(@PathParam("id") Long id) {
        try {
            LOGGER.info("Downloading report with id: " + id);
            ReportEntity report = reportRepository.findById(id);
            if (report == null) {
                LOGGER.warning("Report not found with id: " + id);
                return Response.status(Response.Status.NOT_FOUND)
                        .entity("{\"error\": \"Report not found\"}")
                        .type(MediaType.APPLICATION_JSON)
                        .build();
            }
            LOGGER.info("Report found with id: " + id + ", content length: " + (report.getContent() != null ? report.getContent().length : "null"));
            return Response.ok(new ByteArrayInputStream(report.getContent()))
                    .header("Content-Disposition", "attachment; filename=\"" + report.getName() + ".pdf\"")
                    .build();
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error downloading report with id: " + id, e);
            return Response.status(Response.Status.INTERNAL_SERVER_ERROR)
                    .entity("{\"error\": \"Error downloading report\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
    }

    private String getTransactionTypeFilter(String reportType) {
        if ("stock".equalsIgnoreCase(reportType)) {
            return null;
        } else if ("take_out".equalsIgnoreCase(reportType)) {
            return "TAKE_OUT";
        } else if ("restock".equalsIgnoreCase(reportType)) {
            return "RESTOCK";
        }
        return null;
    }

    private Response validateRequest(ReportRequest request) {
        if (request.getReportType() == null || request.getReportType().isEmpty()) {
            LOGGER.warning("Validation failed: reportType is required");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Report type is required\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
        if (request.getReportType().length() > 50) {
            LOGGER.warning("Validation failed: reportType length exceeds 50 characters");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Report type must be less than 50 characters\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
        if (request.getStartDate() == null || request.getEndDate() == null) {
            LOGGER.warning("Validation failed: startDate and endDate are required");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Start date and end date are required\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
        try {
            LocalDate start = LocalDate.parse(request.getStartDate());
            LocalDate end = LocalDate.parse(request.getEndDate());
            if (end.isBefore(start)) {
                LOGGER.warning("Validation failed: endDate is before startDate");
                return Response.status(Response.Status.BAD_REQUEST)
                        .entity("{\"error\": \"End date must be after start date\"}")
                        .type(MediaType.APPLICATION_JSON)
                        .build();
            }
        } catch (DateTimeParseException e) {
            LOGGER.warning("Validation failed: invalid date format");
            return Response.status(Response.Status.BAD_REQUEST)
                    .entity("{\"error\": \"Invalid date format\"}")
                    .type(MediaType.APPLICATION_JSON)
                    .build();
        }
        return null;
    }

    private byte[] generatePdf(ReportRequest request, LocalDate start, LocalDate end, String transactionTypeFilter)
            throws DocumentException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(com.lowagie.text.PageSize.A4, 36, 36, 54, 54);
        PdfWriter.getInstance(document, baos);

        LOGGER.info("generatePdf: Opening document");
        document.open();
        LOGGER.info("generatePdf: Document opened");
        
        addLogoToDocument(document);
        addReportContent(document, request, start, end, transactionTypeFilter);

        // Embed frontend chart images if present
        if (request.getChartImages() != null && !request.getChartImages().isEmpty()) {
            for (String base64Image : request.getChartImages()) {
                try {
                    LOGGER.info("generatePdf: Decoding frontend chart image");
                    byte[] imageBytes;
                    if (base64Image.contains(",")) {
                        imageBytes = Base64.getDecoder().decode(base64Image.split(",")[1]);
                    } else {
                        imageBytes = Base64.getDecoder().decode(base64Image);
                    }
                    Image chartImage = Image.getInstance(imageBytes);
                    chartImage.scaleToFit(400, 300);
                    chartImage.setAlignment(Image.ALIGN_CENTER);
                    document.add(chartImage);
                    LOGGER.info("generatePdf: Added frontend chart image");
                } catch (Exception e) {
                    LOGGER.warning("Failed to decode or add chart image: " + e.getMessage());
                }
            }
        }

        // Generate and embed backend charts if includeCharts is true
        if (request.isIncludeCharts()) {
            try {
                document.newPage();
                document.add(new Paragraph("Backend Generated Charts", 
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 14, com.lowagie.text.Font.BOLD)));
                document.add(new Paragraph("\n\n"));
                
                // Determine which charts to include
                String chartType = request.getChartType() != null ? request.getChartType() : "all";

                if ("stock".equalsIgnoreCase(request.getReportType())) {
                    // Generate stock charts
                    if ("all".equalsIgnoreCase(chartType) || "bar".equalsIgnoreCase(chartType)) {
                        Image barChart = generateStockBarChart(start, end);
                        if (barChart != null) {
                            document.add(new Paragraph("Stock Levels (Bar Chart)", 
                                new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD)));
                            document.add(barChart);
                            document.add(new Paragraph("\n\n"));
                        }
                    }
                    if ("all".equalsIgnoreCase(chartType) || "line".equalsIgnoreCase(chartType)) {
                        document.newPage();
                        Image lineChart = generateStockLineChart(start, end);
                        if (lineChart != null) {
                            document.add(new Paragraph("Stock Trends (Line Chart)", 
                                new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD)));
                            document.add(lineChart);
                            document.add(new Paragraph("\n\n"));
                        }
                    }
                    if ("all".equalsIgnoreCase(chartType) || "pie".equalsIgnoreCase(chartType)) {
                        document.newPage();
                        Image pieChart = generateStockPieChart(start, end);
                        if (pieChart != null) {
                            document.add(new Paragraph("Stock Summary (Pie Chart)", 
                                new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD)));
                            document.add(pieChart);
                        }
                    }
                } else {
                    // Transaction report charts
                    if ("all".equalsIgnoreCase(chartType) || "bar".equalsIgnoreCase(chartType)) {
                        Image barChart = generateBackendChart(start, end, "bar");
                        if (barChart != null) {
                            document.add(new Paragraph("Transaction Quantity (Bar Chart)", 
                                new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD)));
                            document.add(barChart);
                            document.add(new Paragraph("\n\n"));
                        }
                    }
                    if ("all".equalsIgnoreCase(chartType) || "line".equalsIgnoreCase(chartType)) {
                        document.newPage();
                        Image lineChart = generateBackendChart(start, end, "line");
                        if (lineChart != null) {
                            document.add(new Paragraph("Transaction Trend (Line Chart)", 
                                new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD)));
                            document.add(lineChart);
                            document.add(new Paragraph("\n\n"));
                        }
                    }
                    // Skip pie chart for transaction reports (remove Monthly Summary Pie Chart)
                }
            } catch (Exception e) {
                LOGGER.warning("Failed to generate or add backend charts: " + e.getMessage());
                document.add(new Paragraph("Error generating charts: " + e.getMessage()));
            }
        }

        document.close();
        LOGGER.info("generatePdf: Document closed");
        return baos.toByteArray();
    }

    private Image generateBackendChart(LocalDate start, LocalDate end, String chartType) throws Exception {
        // Fetch daily transaction stats from service
        var dailyStats = transactionService.getDailyTransactionStats(start.toString(), end.toString());
        
        if (dailyStats == null || dailyStats.isEmpty()) {
            LOGGER.warning("No data available for chart generation");
            return null;
        }

        // Sort the data by date
        Map<LocalDate, Map<String, Object>> sortedStats = new TreeMap<>(dailyStats);

        // Prepare dataset based on chart type
        JFreeChart chart;
        switch (chartType.toLowerCase()) {
            case "pie":
                chart = createPieChart(sortedStats);
                break;
            case "line":
                chart = createLineChart(sortedStats);
                break;
            case "bar":
            default:
                chart = createBarChart(sortedStats);
                break;
        }

        // Customize chart appearance
        customizeChartAppearance(chart);

        // Generate image
        BufferedImage bufferedImage = chart.createBufferedImage(800, 500);
        
        // Convert to JPEG to avoid transparency issues
        BufferedImage jpegImage = new BufferedImage(
            bufferedImage.getWidth(), 
            bufferedImage.getHeight(), 
            BufferedImage.TYPE_INT_RGB
        );
        
        Graphics2D g2d = jpegImage.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setColor(Color.WHITE);
        g2d.fillRect(0, 0, jpegImage.getWidth(), jpegImage.getHeight());
        g2d.drawImage(bufferedImage, 0, 0, null);
        g2d.dispose();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(jpegImage, "jpeg", baos);
        byte[] imageBytes = baos.toByteArray();
        
        Image chartImage = Image.getInstance(imageBytes);
        chartImage.scaleToFit(600, 400);
        chartImage.setAlignment(Image.ALIGN_CENTER);
        
        return chartImage;
    }

    private JFreeChart createBarChart(Map<LocalDate, Map<String, Object>> data) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Add data points
        data.forEach((date, stats) -> {
            Number totalQuantity = stats.containsKey("totalQuantity") ? 
                (Number) stats.get("totalQuantity") : 0;
            dataset.addValue(totalQuantity.doubleValue(), "Quantity", date.toString());
        });

        // Create chart
        JFreeChart chart = ChartFactory.createBarChart(
            "Transaction Quantity by Date",
            "Date",
            "Quantity",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        // Additional bar chart customization
        CategoryPlot plot = chart.getCategoryPlot();
        BarRenderer renderer = (BarRenderer) plot.getRenderer();
        renderer.setSeriesPaint(0, new Color(79, 129, 189));
        renderer.setDrawBarOutline(false);
        renderer.setShadowVisible(false);
        
        return chart;
    }

    private JFreeChart createLineChart(Map<LocalDate, Map<String, Object>> data) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Add data points
        data.forEach((date, stats) -> {
            Number totalQuantity = stats.containsKey("totalQuantity") ? 
                (Number) stats.get("totalQuantity") : 0;
            dataset.addValue(totalQuantity.doubleValue(), "Quantity", date.toString());
        });

        // Create chart
        JFreeChart chart = ChartFactory.createLineChart(
            "Transaction Trend",
            "Date",
            "Quantity",
            dataset,
            PlotOrientation.VERTICAL,
            true,
            true,
            false
        );

        // Additional line chart customization
        CategoryPlot plot = chart.getCategoryPlot();
        plot.getRenderer().setSeriesPaint(0, new Color(155, 187, 89));
        plot.getRenderer().setSeriesStroke(0, new BasicStroke(2.5f));
        
        return chart;
    }

    private JFreeChart createPieChart(Map<LocalDate, Map<String, Object>> data) {
        DefaultPieDataset dataset = new DefaultPieDataset();

        // Aggregate data by month for pie chart
        SimpleDateFormat sdf = new SimpleDateFormat("MMM yyyy");
        
        Map<String, Double> monthlyTotals = data.entrySet().stream()
            .collect(Collectors.groupingBy(
                e -> sdf.format(java.sql.Date.valueOf(e.getKey())),
                Collectors.summingDouble(e -> 
                    ((Number) e.getValue().getOrDefault("totalQuantity", 0)).doubleValue()
                )
            ));
        
        // Sort by month and add to dataset
        monthlyTotals.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .forEach(e -> dataset.setValue(e.getKey(), e.getValue()));

        // Create chart
        JFreeChart chart = ChartFactory.createPieChart(
            "Transaction Quantity by Month",
            dataset,
            true,
            true,
            false
        );

        // Customize pie chart colors
        PiePlot plot = (PiePlot) chart.getPlot();
        plot.setSectionPaint(0, new Color(79, 129, 189));
        plot.setSectionPaint(1, new Color(155, 187, 89));
        plot.setSectionPaint(2, new Color(192, 80, 77));
        plot.setSectionPaint(3, new Color(128, 100, 162));
        plot.setShadowPaint(null);
        plot.setLabelBackgroundPaint(null);
        plot.setOutlinePaint(null);
        
        return chart;
    }

    private void customizeChartAppearance(JFreeChart chart) {
        // Set a nicer title font
        TextTitle title = chart.getTitle();
        title.setFont(new Font("Arial", Font.BOLD, 18));
        title.setPaint(new Color(51, 51, 51));

        // Customize plot background and gridlines
        if (chart.getPlot() instanceof CategoryPlot) {
            CategoryPlot plot = (CategoryPlot) chart.getPlot();
            plot.setBackgroundPaint(Color.WHITE);
            plot.setDomainGridlinePaint(Color.LIGHT_GRAY);
            plot.setRangeGridlinePaint(Color.LIGHT_GRAY);
        }

        // Remove chart border
        chart.setBorderVisible(false);
    }

    private void addLogoToDocument(Document document) {
        try {
            String logoPath = "C:\\\\data\\\\VERSION\\\\logoL.png";
            Image logo = Image.getInstance(logoPath);
            logo.scaleToFit(100, 50);
            float x = document.leftMargin();
            float y = document.getPageSize().getHeight() - logo.getScaledHeight() - document.topMargin();
            logo.setAbsolutePosition(x, y);
            document.add(logo);
            LOGGER.info("Successfully added logo to PDF from file system path");
        } catch (Exception e) {
            LOGGER.warning("Failed to load logo image from file system path: " + e.getMessage());
        }
    }

    private void addReportContent(Document document, ReportRequest request, LocalDate start, LocalDate end,
                                String transactionTypeFilter) throws DocumentException {
        com.lowagie.text.Font titleFont = new com.lowagie.text.Font(
                com.lowagie.text.Font.HELVETICA, 18, com.lowagie.text.Font.BOLD);
        com.lowagie.text.Font headerFont = new com.lowagie.text.Font(
                com.lowagie.text.Font.HELVETICA, 12, com.lowagie.text.Font.BOLD);

        String reportTypeTitle = request.getReportType();
        if ("training".equalsIgnoreCase(reportTypeTitle)) {
            reportTypeTitle = "transaction";
        }

        Paragraph titleParagraph = new Paragraph("Report: " + reportTypeTitle, titleFont);
        titleParagraph.setAlignment(com.lowagie.text.Element.ALIGN_CENTER);
        document.add(titleParagraph);

        document.add(new Paragraph("Date Range: " + start.toString() + " to " + end.toString(), headerFont));

        if ("stock".equalsIgnoreCase(request.getReportType())) {
            addStockReportContent(document, headerFont, request);
        } else {
            addTransactionReportContent(document, headerFont, transactionTypeFilter, start, end);
        }
    }

    private void addStockReportContent(Document document, com.lowagie.text.Font headerFont, ReportRequest request)
            throws DocumentException {
        int page = 0;
        int size = 1000;
        java.time.LocalDateTime lastUpdatedStart = null;
        java.time.LocalDateTime lastUpdatedEnd = null;
        try {
            lastUpdatedStart = java.time.LocalDate.parse(request.getStartDate()).atStartOfDay();
            lastUpdatedEnd = java.time.LocalDate.parse(request.getEndDate()).atTime(23, 59, 59, 999999999);
        } catch (Exception e) {
            LOGGER.warning("Error parsing dates for stock report: " + e.getMessage());
        }

        LOGGER.info("Filtering stock report with lastUpdatedStart: " + lastUpdatedStart + ", lastUpdatedEnd: " + lastUpdatedEnd);

        var paginatedResponse = stockService.getAllStock(page, size, null, null, null, null, null, lastUpdatedStart, lastUpdatedEnd);
        var products = paginatedResponse.getData();

        LOGGER.info("Stock report products count: " + (products != null ? products.size() : 0));

        if (products == null || products.isEmpty()) {
            document.add(new Paragraph("\nNo products found."));
        } else {
            PdfPTable table = new PdfPTable(7);
            table.setWidthPercentage(100);
            table.setWidths(new int[]{2, 5, 3, 2, 2, 2, 5});

            addTableHeader(table, headerFont, "ID", "Product Name", "Category", "Current Stock", "Min Level", "Unit Price", "Updated In");

            for (var product : products) {
                table.addCell(String.valueOf(product.getId()));
                table.addCell(product.getName());
                table.addCell(product.getCategory());
                table.addCell(String.valueOf(product.getCurrentStock()));
                table.addCell(String.valueOf(product.getMinLevel()));
                table.addCell(String.valueOf(product.getUnitPrice()));
                table.addCell(product.getLastUpdated() != null ? product.getLastUpdated().toString() : "");
            }
            document.add(table);
        }
    }

    private void addTransactionReportContent(Document document, com.lowagie.text.Font headerFont,
                                          String transactionTypeFilter, LocalDate start, LocalDate end)
            throws DocumentException {
        int page = 0;
        int size = 1000;
        var paginatedResponse = transactionService.getAllTransactions(
                page, size, transactionTypeFilter, start.toString(), end.toString());
        var transactions = paginatedResponse.getData();

        if (transactions == null || transactions.isEmpty()) {
            document.add(new Paragraph("\nNo transactions found for the selected criteria."));
        } else {
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            table.setWidths(new int[]{3, 5, 2, 2, 3});

            addTableHeader(table, headerFont, "Date", "Product", "Quantity", "Type", "Taken By");

            for (var transaction : transactions) {
                table.addCell(transaction.getTransactionDate().toLocalDate().toString());
                table.addCell(transaction.getProduct().getName());
                table.addCell(String.valueOf(transaction.getQuantity()));
                table.addCell(transaction.getType().toString());
                table.addCell(transaction.getTakenBy() != null ? transaction.getTakenBy() : "");
            }
            document.add(table);
        }
    }

    private void addTableHeader(PdfPTable table, com.lowagie.text.Font headerFont, String... headers) {
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Paragraph(header, headerFont));
            table.addCell(cell);
        }
        table.setHeaderRows(1);
    }

    public static class ReportRequest {
        private String reportType;
        private String startDate;
        private String endDate;
        private boolean includeSummary;
        private boolean includeCharts;
        private List<String> chartImages;
        private String chartType;

        public String getReportType() {
            return reportType;
        }

        public void setReportType(String reportType) {
            this.reportType = reportType;
        }

        public String getStartDate() {
            return startDate;
        }

        public void setStartDate(String startDate) {
            this.startDate = startDate;
        }

        public String getEndDate() {
            return endDate;
        }

        public void setEndDate(String endDate) {
            this.endDate = endDate;
        }

        public boolean isIncludeSummary() {
            return includeSummary;
        }

        public void setIncludeSummary(boolean includeSummary) {
            this.includeSummary = includeSummary;
        }

        public boolean isIncludeCharts() {
            return includeCharts;
        }

        public void setIncludeCharts(boolean includeCharts) {
            this.includeCharts = includeCharts;
        }

        public List<String> getChartImages() {
            return chartImages;
        }

        public void setChartImages(List<String> chartImages) {
            this.chartImages = chartImages;
        }

        public String getChartType() {
            return chartType;
        }

        public void setChartType(String chartType) {
            this.chartType = chartType;
        }
    }

    public static class ReportSummary {
        public Long id;
        public String name;
        public java.time.LocalDateTime createdAt;

        public ReportSummary(Long id, String name, java.time.LocalDateTime createdAt) {
            this.id = id;
            this.name = name;
            this.createdAt = createdAt;
        }
    }
}
