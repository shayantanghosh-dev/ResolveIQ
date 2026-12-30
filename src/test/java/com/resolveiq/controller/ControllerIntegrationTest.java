package com.resolveiq.controller;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        webEnvironment =
                SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "resolveiq.guard.login-per-minute=120" // all integration clients share localhost
)
class ControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final java.net.CookieManager cookies = new java.net.CookieManager(null, java.net.CookiePolicy.ACCEPT_ALL);
    @Autowired private org.springframework.security.crypto.password.PasswordEncoder encoder;
    private String testUsername;
    @org.junit.jupiter.api.BeforeEach void login() throws Exception {
        testUsername="test-admin-"+UUID.randomUUID();
        jdbcTemplate.update("INSERT INTO users(username,password_hash,role) VALUES(?,?,'ADMIN')",testUsername,encoder.encode("Integration-test-password"));
        var token=csrf();
        var response=httpClient.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString("username="+testUsername+"&password=Integration-test-password&_csrf="+java.net.URLEncoder.encode(token.get("token"),java.nio.charset.StandardCharsets.UTF_8))).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(302,response.statusCode());
    }
    private Map<String,String> csrf() throws Exception {var r=httpClient.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/csrf")).GET().build(),HttpResponse.BodyHandlers.ofString());return JsonPath.read(r.body(),"$");}
    @Test void anonymousPageRedirectsAndApiRejects() throws Exception {
        var anonymous=HttpClient.newHttpClient();
        var page=anonymous.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/")).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(302,page.statusCode());
        assertTrue(page.headers().firstValue("location").orElse("").endsWith("/login.html"));
        var api=anonymous.send(HttpRequest.newBuilder(URI.create("http://localhost:"+port+"/api/tickets")).GET().build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(401,api.statusCode());
    }

    @Test void guestWorkspaceIsIsolated() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue("true".equals(System.getenv("RESOLVEIQ_PUBLIC_DEMO")));
        var guest=HttpClient.newBuilder().cookieHandler(new java.net.CookieManager(null,java.net.CookiePolicy.ACCEPT_ALL)).build();
        String base="http://localhost:"+port;
        var tok=guest.send(HttpRequest.newBuilder(URI.create(base+"/api/csrf")).GET().build(),HttpResponse.BodyHandlers.ofString());
        Map<String,String> csrfData=JsonPath.read(tok.body(),"$");
        var created=guest.send(HttpRequest.newBuilder(URI.create(base+"/api/demo")).header(csrfData.get("headerName"),csrfData.get("token")).POST(HttpRequest.BodyPublishers.noBody()).build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,created.statusCode());
        Map<String,String> creds=JsonPath.read(created.body(),"$");
        Integer employee=jdbcTemplate.queryForObject("SELECT employee_id FROM users WHERE username=?",Integer.class,creds.get("username"));
        try {
            String body="username="+creds.get("username")+"&password="+creds.get("password")+"&_csrf="+java.net.URLEncoder.encode(csrfData.get("token"),java.nio.charset.StandardCharsets.UTF_8);
            var signedIn=guest.send(HttpRequest.newBuilder(URI.create(base+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(302,signedIn.statusCode());
            var tickets=guest.send(HttpRequest.newBuilder(URI.create(base+"/api/tickets")).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,tickets.statusCode());
            List<Map<String,Object>> visible=JsonPath.read(tickets.body(),"$");
            assertEquals(1,visible.size());
            assertEquals("Unable to connect to Wi-Fi",visible.get(0).get("title"));
            var dashboard=guest.send(HttpRequest.newBuilder(URI.create(base+"/api/dashboard")).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(403,dashboard.statusCode());
        } finally {
            jdbcTemplate.update("DELETE FROM ticket_history WHERE ticket_id IN (SELECT ticket_id FROM tickets WHERE employee_id=?)",employee);
            jdbcTemplate.update("DELETE FROM tickets WHERE employee_id=?",employee);
            jdbcTemplate.update("DELETE FROM users WHERE employee_id=?",employee);
            jdbcTemplate.update("DELETE FROM employees WHERE employee_id=?",employee);
        }
    }
    @Test void hostedRegistrationCreatesOnlySyntheticEmployee() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeTrue("true".equals(System.getenv("RESOLVEIQ_PUBLIC_DEMO")));
        var client=HttpClient.newBuilder().cookieHandler(new java.net.CookieManager(null,java.net.CookiePolicy.ACCEPT_ALL)).build();
        String base="http://localhost:"+port;
        var token=client.send(HttpRequest.newBuilder(URI.create(base+"/api/csrf")).GET().build(),HttpResponse.BodyHandlers.ofString());
        Map<String,String> csrfData=JsonPath.read(token.body(),"$");
        String name="qa_"+UUID.randomUUID().toString().replace("-","").substring(0,12);
        String password="disposable-test-password";
        String json="{\"username\":\""+name+"\",\"password\":\""+password+"\",\"name\":\"Not saved\",\"email\":\"not-saved@example.test\"}";
        var request=HttpRequest.newBuilder(URI.create(base+"/api/signup")).header("Content-Type","application/json").header(csrfData.get("headerName"),csrfData.get("token")).POST(HttpRequest.BodyPublishers.ofString(json)).build();
        var created=client.send(request,HttpResponse.BodyHandlers.ofString());
        assertEquals(200,created.statusCode(),created.body());
        String username=JsonPath.read(created.body(),"$.username");
        assertEquals("demo_"+name,username);
        Integer employee=jdbcTemplate.queryForObject("SELECT employee_id FROM users WHERE username=? AND role='EMPLOYEE'",Integer.class,username);
        try {
            assertEquals(username+"@example.test",jdbcTemplate.queryForObject("SELECT email FROM employees WHERE employee_id=?",String.class,employee));
            assertEquals(409,client.send(request,HttpResponse.BodyHandlers.ofString()).statusCode());
            String body="username="+username+"&password="+password+"&_csrf="+java.net.URLEncoder.encode(csrfData.get("token"),java.nio.charset.StandardCharsets.UTF_8);
            assertEquals(302,client.send(HttpRequest.newBuilder(URI.create(base+"/login")).header("Content-Type","application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(body)).build(),HttpResponse.BodyHandlers.ofString()).statusCode());
            var tickets=client.send(HttpRequest.newBuilder(URI.create(base+"/api/tickets")).GET().build(),HttpResponse.BodyHandlers.ofString());
            assertEquals(200,tickets.statusCode());
            assertTrue(((List<?>)JsonPath.read(tickets.body(),"$")).isEmpty());
            assertEquals(403,client.send(HttpRequest.newBuilder(URI.create(base+"/api/dashboard")).GET().build(),HttpResponse.BodyHandlers.ofString()).statusCode());
        } finally {
            jdbcTemplate.update("DELETE FROM users WHERE employee_id=?",employee);
            jdbcTemplate.update("DELETE FROM employees WHERE employee_id=?",employee);
        }
    }
    @AfterEach void removeAccount(){if(testUsername!=null){jdbcTemplate.update("UPDATE ticket_history SET changed_by_user_id=NULL WHERE changed_by_user_id IN (SELECT user_id FROM users WHERE username=?)",testUsername);jdbcTemplate.update("DELETE FROM users WHERE username=?",testUsername);}}
    private final HttpClient httpClient =
            HttpClient.newBuilder()
                    .cookieHandler(cookies)
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    private final List<String> testTicketTitles =
            new ArrayList<>();


    // ==========================================
    // HELPER 1: SEND HTTP REQUEST
    // ==========================================

    private HttpResponse<String> sendRequest(

            String method,

            String path,

            String body) throws Exception {

        HttpRequest.Builder builder =
                HttpRequest.newBuilder()

                        .uri(
                                URI.create(
                                        "http://localhost:"
                                        + port
                                        + path
                                )
                        )

                        .timeout(Duration.ofSeconds(15))

                        .header(
                                "Accept",
                                "application/json"
                        );

        if (!method.equals("GET")) {var token=csrf();builder.header(token.get("headerName"),token.get("token"));}
        if (body != null) {

            builder.header(
                    "Content-Type",
                    "application/json"
            );

            builder.method(
                    method,
                    HttpRequest.BodyPublishers.ofString(body)
            );

        } else {

            builder.method(
                    method,
                    HttpRequest.BodyPublishers.noBody()
            );
        }

        return httpClient.send(
                builder.build(),
                HttpResponse.BodyHandlers.ofString()
        );
    }


    // ==========================================
    // HELPER 2: SEND GET REQUEST
    // ==========================================

    private HttpResponse<String> get(
            String path) throws Exception {

        return sendRequest(
                "GET",
                path,
                null
        );
    }


    // ==========================================
    // HELPER 3: READ JSON VALUE
    // ==========================================

    private <T> T readJson(
            HttpResponse<String> response,
            String path) {

        return JsonPath.read(
                response.body(),
                path
        );
    }


    // ==========================================
    // HELPER 4: CREATE TEMPORARY TICKET
    // ==========================================

    private long createTestTicket() throws Exception {

        String title =
                "Controller integration test "
                + UUID.randomUUID();

        testTicketTitles.add(title);

        String body = """
                {
                    "title": "%s",
                    "description": "Temporary API test ticket",
                    "employeeId": 1,
                    "categoryId": 1,
                    "priority": "HIGH"
                }
                """.formatted(title);

        HttpResponse<String> response =
                sendRequest(
                        "POST",
                        "/api/tickets",
                        body
                );

        assertEquals(
                201,
                response.statusCode(),
                response.body()
        );

        Number ticketId =
                readJson(response, "$.ticketId");

        return ticketId.longValue();
    }


    // ==========================================
    // HELPER 5: ACTIVE TECHNICIAN ID
    // ==========================================

    private int getActiveTechnicianId() {

        Integer technicianId =
                jdbcTemplate.queryForObject(
                        """
                        SELECT technician_id
                        FROM technicians
                        WHERE is_active = TRUE
                        ORDER BY technician_id
                        LIMIT 1
                        """,
                        Integer.class
                );

        assertNotNull(technicianId);

        return technicianId;
    }


    // ==========================================
    // HELPER 6: ASSIGN TECHNICIAN
    // ==========================================

    private HttpResponse<String> assignTechnician(
            long ticketId,
            int technicianId) throws Exception {

        String body = """
                {
                    "technicianId": %d
                }
                """.formatted(technicianId);

        return sendRequest(
                "PATCH",
                "/api/tickets/" + ticketId + "/assign",
                body
        );
    }


    // ==========================================
    // HELPER 7: UPDATE TICKET STATUS
    // ==========================================

    private HttpResponse<String> updateStatus(

            long ticketId,

            String status) throws Exception {

        String body = """
                {
                    "status": "%s",
                    "remarks": "Controller integration test"
                }
                """.formatted(status);

        return sendRequest(
                "PATCH",
                "/api/tickets/" + ticketId + "/status",
                body
        );
    }


    // ==========================================
    // CLEANUP TEMPORARY TEST DATA
    // ==========================================

    @AfterEach
    void cleanupTestData() {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(
                        transactionManager
                );

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

                    for (String title : testTicketTitles) {

                        jdbcTemplate.update(
                                """
                                DELETE FROM ticket_history
                                WHERE ticket_id IN (
                                    SELECT ticket_id
                                    FROM tickets
                                    WHERE title = ?
                                )
                                """,
                                title
                        );

                        jdbcTemplate.update(
                                """
                                DELETE FROM tickets
                                WHERE title = ?
                                """,
                                title
                        );
                    }
                }
        );

        testTicketTitles.clear();
    }


    // ==========================================
    // TEST 1: GET EMPLOYEES
    // ==========================================

    @Test
    void testGetEmployees() throws Exception {

        HttpResponse<String> response =
                get("/api/employees");

        assertEquals(200, response.statusCode());

        List<?> employees =
                readJson(response, "$");

        assertFalse(employees.isEmpty());
    }


    // ==========================================
    // TEST 2: GET TECHNICIANS
    // ==========================================

    @Test
    void testGetTechnicians() throws Exception {

        HttpResponse<String> response =
                get("/api/technicians");

        assertEquals(200, response.statusCode());

        List<?> technicians =
                readJson(response, "$");

        assertFalse(technicians.isEmpty());
    }


    // ==========================================
    // TEST 3: GET ACTIVE TECHNICIANS
    // ==========================================

    @Test
    void testGetActiveTechnicians() throws Exception {

        HttpResponse<String> response =
                get("/api/technicians/active");

        assertEquals(200, response.statusCode());

        List<?> technicians =
                readJson(response, "$");

        Integer expectedCount =
                jdbcTemplate.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM technicians
                        WHERE is_active = TRUE
                        """,
                        Integer.class
                );

        assertEquals(
                expectedCount.intValue(),
                technicians.size()
        );
    }


    // ==========================================
    // TEST 4: GET CATEGORIES
    // ==========================================

    @Test
    void testGetCategories() throws Exception {

        HttpResponse<String> response =
                get("/api/categories");

        assertEquals(200, response.statusCode());

        List<?> categories =
                readJson(response, "$");

        assertFalse(categories.isEmpty());
    }


    // ==========================================
    // TEST 5: GET SLA POLICIES
    // ==========================================

    @Test
    void testGetSlaPolicies() throws Exception {

        HttpResponse<String> response =
                get("/api/sla-policies");

        assertEquals(200, response.statusCode());

        List<?> policies =
                readJson(response, "$");

        assertEquals(4, policies.size());
    }


    // ==========================================
    // TEST 6: GET ALL TICKETS
    // ==========================================

    @Test
    void testGetAllTickets() throws Exception {

        HttpResponse<String> response =
                get("/api/tickets");

        assertEquals(200, response.statusCode());

        List<?> tickets =
                readJson(response, "$");

        Integer expectedCount =
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM tickets",
                        Integer.class
                );

        assertEquals(
                expectedCount.intValue(),
                tickets.size()
        );
    }


    // ==========================================
    // TEST 7: GET SPECIFIC TICKET
    // ==========================================

    @Test
    void testGetTicketById() throws Exception {

        long ticketId = createTestTicket();

        HttpResponse<String> response =
                get("/api/tickets/" + ticketId);

        assertEquals(200, response.statusCode());

        Number returnedId =
                readJson(response, "$.ticketId");

        assertEquals(
                ticketId,
                returnedId.longValue()
        );
    }


    // ==========================================
    // TEST 8: NONEXISTENT TICKET
    // ==========================================

    @Test
    void testTicketNotFound() throws Exception {

        HttpResponse<String> response =
                get(
                        "/api/tickets/"
                        + Long.MAX_VALUE
                );

        assertEquals(404, response.statusCode());

        Number status =
                readJson(response, "$.status");

        assertEquals(404, status.intValue());
    }


    // ==========================================
    // TEST 9: CREATE TICKET
    // ==========================================

    @Test
    void testCreateTicket() throws Exception {

        String title =
                "Controller integration test "
                + UUID.randomUUID();

        testTicketTitles.add(title);

        String body = """
                {
                    "title": "%s",
                    "description": "Testing HTTP ticket creation",
                    "employeeId": 1,
                    "categoryId": 1,
                    "priority": "HIGH"
                }
                """.formatted(title);

        HttpResponse<String> response =
                sendRequest(
                        "POST",
                        "/api/tickets",
                        body
                );

        assertEquals(
                201,
                response.statusCode(),
                response.body()
        );

        assertEquals(
                "OPEN",
                readJson(response, "$.status")
        );

        assertEquals(
                "HIGH",
                readJson(response, "$.priority")
        );

        assertNotNull(
                readJson(response, "$.slaDeadline")
        );

        Number ticketId =
                readJson(response, "$.ticketId");

        assertEquals(
                "/api/tickets/" + ticketId.longValue(),
                response.headers()
                        .firstValue("Location")
                        .orElseThrow()
        );

        System.out.println(
                "HTTP ticket creation successful"
        );
    }


    // ==========================================
    // TEST 10: BLANK TITLE VALIDATION
    // ==========================================

    @Test
    void testInvalidTicketRequest() throws Exception {

        String body = """
                {
                    "title": "",
                    "description": "Invalid request test",
                    "employeeId": 1,
                    "categoryId": 1,
                    "priority": "HIGH"
                }
                """;

        HttpResponse<String> response =
                sendRequest(
                        "POST",
                        "/api/tickets",
                        body
                );

        assertEquals(
                400,
                response.statusCode(),
                response.body()
        );

        Map<?, ?> errors =
                readJson(
                        response,
                        "$.validationErrors"
                );

        assertTrue(errors.containsKey("title"));
    }


    // ==========================================
    // TEST 11: INVALID EMPLOYEE
    // ==========================================

    @Test
    void testInvalidEmployee() throws Exception {

        String title =
                "Controller integration test "
                + UUID.randomUUID();

        testTicketTitles.add(title);

        String body = """
                {
                    "title": "%s",
                    "description": "Testing invalid employee",
                    "employeeId": 2147483647,
                    "categoryId": 1,
                    "priority": "HIGH"
                }
                """.formatted(title);

        HttpResponse<String> response =
                sendRequest(
                        "POST",
                        "/api/tickets",
                        body
                );

        assertEquals(404, response.statusCode());
    }


    // ==========================================
    // TEST 12: ASSIGN TECHNICIAN
    // ==========================================

    @Test
    void testAssignTechnician() throws Exception {

        long ticketId = createTestTicket();

        int technicianId =
                getActiveTechnicianId();

        HttpResponse<String> response =
                assignTechnician(
                        ticketId,
                        technicianId
                );

        assertEquals(
                200,
                response.statusCode(),
                response.body()
        );

        assertEquals(
                "ASSIGNED",
                readJson(response, "$.status")
        );

        Number returnedTechnicianId =
                readJson(response, "$.technicianId");

        assertEquals(
                technicianId,
                returnedTechnicianId.intValue()
        );
    }


    // ==========================================
    // TEST 13: INVALID STATUS TRANSITION
    // ==========================================

    @Test
    void testInvalidStatusTransition() throws Exception {

        long ticketId = createTestTicket();

        HttpResponse<String> response =
                updateStatus(
                        ticketId,
                        "CLOSED"
                );

        assertEquals(
                409,
                response.statusCode(),
                response.body()
        );

        HttpResponse<String> ticket =
                get("/api/tickets/" + ticketId);

        assertEquals(
                "OPEN",
                readJson(ticket, "$.status")
        );
    }


    // ==========================================
    // TEST 14: COMPLETE TICKET LIFECYCLE
    // ==========================================

    @Test
    void testCompleteTicketLifecycle() throws Exception {

        long ticketId = createTestTicket();

        HttpResponse<String> assigned =
                assignTechnician(
                        ticketId,
                        getActiveTechnicianId()
                );

        assertEquals(200, assigned.statusCode());

        assertEquals(
                "ASSIGNED",
                readJson(assigned, "$.status")
        );


        HttpResponse<String> inProgress =
                updateStatus(
                        ticketId,
                        "IN_PROGRESS"
                );

        assertEquals(200, inProgress.statusCode());

        assertEquals(
                "IN_PROGRESS",
                readJson(inProgress, "$.status")
        );


        HttpResponse<String> resolved =
                updateStatus(
                        ticketId,
                        "RESOLVED"
                );

        assertEquals(200, resolved.statusCode());

        assertNotNull(
                readJson(resolved, "$.resolvedAt")
        );


        HttpResponse<String> closed =
                updateStatus(
                        ticketId,
                        "CLOSED"
                );

        assertEquals(200, closed.statusCode());

        assertEquals(
                "CLOSED",
                readJson(closed, "$.status")
        );

        assertNotNull(
                readJson(closed, "$.closedAt")
        );

        assertEquals(
            (String) readJson(resolved, "$.resolvedAt"),
            (String) readJson(closed, "$.resolvedAt")
        );

        HttpResponse<String> historyResponse =
                get(
                        "/api/tickets/"
                        + ticketId
                        + "/history"
                );

        assertEquals(
                200,
                historyResponse.statusCode()
        );

        List<String> statuses =
                readJson(
                        historyResponse,
                        "$[*].newStatus"
                );

        assertEquals(
                List.of(
                        "OPEN",
                        "ASSIGNED",
                        "IN_PROGRESS",
                        "RESOLVED",
                        "CLOSED"
                ),
                statuses
        );

        System.out.println(
                "Complete HTTP ticket lifecycle successful"
        );
    }


    // ==========================================
    // TEST 15: GET TICKET HISTORY
    // ==========================================

    @Test
    void testGetTicketHistory() throws Exception {

        long ticketId = createTestTicket();

        HttpResponse<String> response =
                get(
                        "/api/tickets/"
                        + ticketId
                        + "/history"
                );

        assertEquals(200, response.statusCode());

        List<?> history =
                readJson(response, "$");

        assertEquals(1, history.size());

        assertEquals(
                "OPEN",
                readJson(response, "$[0].newStatus")
        );
    }


    // ==========================================
    // TEST 16: SEARCH AND FILTER
    // ==========================================

    @Test
    void testSearchAndFilter() throws Exception {

        long ticketId = createTestTicket();

        HttpResponse<String> response =
                get(
                        "/api/tickets"
                        + "?status=OPEN"
                        + "&priority=HIGH"
                        + "&categoryId=1"
                );

        assertEquals(200, response.statusCode());

        List<Number> ticketIds =
                readJson(
                        response,
                        "$[*].ticketId"
                );

        assertTrue(
                ticketIds.stream()
                        .anyMatch(
                                id -> id.longValue() == ticketId
                        )
        );

        List<String> statuses =
                readJson(response, "$[*].status");

        assertTrue(
                statuses.stream()
                        .allMatch("OPEN"::equals)
        );

        List<String> priorities =
                readJson(response, "$[*].priority");

        assertTrue(
                priorities.stream()
                        .allMatch("HIGH"::equals)
        );
    }


    // ==========================================
    // TEST 17: INVALID FILTER VALUE
    // ==========================================

    @Test
    void testInvalidFilter() throws Exception {

        HttpResponse<String> response =
                get(
                        "/api/tickets"
                        + "?status=INVALID_STATUS"
                );

        assertEquals(400, response.statusCode());
    }


    // ==========================================
    // TEST 18: MALFORMED JSON
    // ==========================================

    @Test
    void testMalformedJson() throws Exception {

        HttpResponse<String> response =
                sendRequest(
                        "POST",
                        "/api/tickets",
                        "{ invalid json"
                );

        assertEquals(400, response.statusCode());
    }


    // ==========================================
    // TEST 19: DASHBOARD SUMMARY
    // ==========================================

    @Test
    void testDashboardSummary() throws Exception {

        HttpResponse<String> response =
                get("/api/dashboard/summary");

        assertEquals(200, response.statusCode());

        Number total =
                readJson(response, "$.totalTickets");

        Number active =
                readJson(response, "$.activeTickets");

        Number completed =
                readJson(response, "$.completedTickets");

        assertEquals(
                total.longValue(),
                active.longValue()
                        + completed.longValue()
        );

        assertNotNull(
                readJson(
                        response,
                        "$.slaComplianceRate"
                )
        );
    }


    // ==========================================
    // TEST 20: COMPLETE DASHBOARD
    // ==========================================

    @Test
    void testCompleteDashboard() throws Exception {

        HttpResponse<String> response =
                get("/api/dashboard");

        assertEquals(200, response.statusCode());

        Map<?, ?> dashboard =
                readJson(response, "$");

        assertEquals(8, dashboard.size());

        assertTrue(
                dashboard.containsKey("summary")
        );

        assertTrue(
                dashboard.containsKey("statusDistribution")
        );

        assertTrue(
                dashboard.containsKey("categoryDistribution")
        );

        assertTrue(
                dashboard.containsKey("priorityDistribution")
        );

        assertTrue(
                dashboard.containsKey("departmentDistribution")
        );

        assertTrue(
                dashboard.containsKey("monthlyTrends")
        );

        assertTrue(
                dashboard.containsKey("technicianWorkload")
        );

        assertTrue(
                dashboard.containsKey("slaDistribution")
        );


        // Verify individual chart endpoints

        List<String> chartEndpoints = List.of(
                "/status-distribution",
                "/category-distribution",
                "/priority-distribution",
                "/department-distribution",
                "/monthly-trends",
                "/technician-workload",
                "/sla-distribution"
        );

        for (String endpoint : chartEndpoints) {

            HttpResponse<String> chartResponse =
                    get("/api/dashboard" + endpoint);

            assertEquals(
                    200,
                    chartResponse.statusCode(),
                    endpoint
            );

            List<?> chartData =
                    readJson(chartResponse, "$");

            assertNotNull(chartData);
        }

        System.out.println(
                "Dashboard HTTP endpoints successful"
        );
    }
}