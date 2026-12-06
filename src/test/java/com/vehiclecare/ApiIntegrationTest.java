package com.vehiclecare;

import com.jayway.jsonpath.JsonPath;
import com.vehiclecare.exception.StorageException;
import com.vehiclecare.service.R2StorageService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@vehiclecare.test";
    private static final String ADMIN_PASSWORD = "AdminPass123!";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private R2StorageService r2StorageService;

    @Test
    void pingIsPublicAndCorsAllowsThePagesFrontend() throws Exception {
        mockMvc.perform(get("/api/ping"))
                .andExpect(status().isOk())
                .andExpect(content().string("alive"));

        mockMvc.perform(options("/api/ping")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mockMvc.perform(options("/api/ping")
                        .header("Origin", "https://vehicle-care.pages.dev")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://vehicle-care.pages.dev"));
    }

    @Test
    void imageUploadRequiresAuthenticationAndReturnsPublicUrl() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "vehicle.png", "image/png", new byte[]{(byte) 0x89, 'P', 'N', 'G'});

        mockMvc.perform(multipart("/api/upload").file(file))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required. Please log in."));

        Account account = register("Upload Owner", uniqueEmail());
        String publicUrl = "https://pub-95947dc96fb947c49f7009ef07c24d4f.r2.dev/vehicle-care/test.png";
        when(r2StorageService.uploadImage(any(MultipartFile.class))).thenReturn(publicUrl);

        mockMvc.perform(multipart("/api/upload").file(file)
                        .header("Authorization", bearer(account.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(publicUrl));

        verify(r2StorageService).uploadImage(any(MultipartFile.class));

        when(r2StorageService.uploadImage(any(MultipartFile.class)))
                .thenThrow(new StorageException("Image upload to Cloudflare R2 failed. Please try again."));
        mockMvc.perform(multipart("/api/upload").file(file)
                        .header("Authorization", bearer(account.token())))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.message").value(
                        "Image upload to Cloudflare R2 failed. Please try again."))
                .andExpect(jsonPath("$.url").doesNotExist());
    }

    @Test
    void registrationAndLoginReturnJwtWithoutPassword() throws Exception {
        String email = uniqueEmail();
        Account account = register("John Doe", email);

        assertThat(account.token()).isNotBlank();
        assertThat(account.id()).isNotBlank();

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson("Jane Doe", email)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("An account with this email already exists."));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"Password123"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        mockMvc.perform(get("/api/vehicles"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/vehicles").header("Authorization", bearer(account.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void vehicleCrudAndDuplicateRegistrationNumber() throws Exception {
        Account account = register("Vehicle Owner", uniqueEmail());
        String registration = uniqueRegistration();

        String createResponse = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(account.id(), registration, 45000)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerId").value(account.id()))
                .andExpect(jsonPath("$.registrationNumber").value(registration))
                .andExpect(jsonPath("$.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.retrievalLocation").value(nullValue()))
                .andReturn().getResponse().getContentAsString();

        String vehicleId = JsonPath.read(createResponse, "$.id");

        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", bearer(account.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "year":2021,
                                  "color":"Silver",
                                  "fuelType":"Hybrid",
                                  "mileage":46000,
                                  "imageUrl":null,
                                  "retrievalLocation":"Garage A"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2021))
                .andExpect(jsonPath("$.mileage").value(46000))
                .andExpect(jsonPath("$.color").value("Silver"))
                .andExpect(jsonPath("$.fuelType").value("Hybrid"))
                .andExpect(jsonPath("$.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.retrievalLocation").value("Garage A"));

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(account.id(), registration, 1000)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "A vehicle with this registration number already exists."));

        mockMvc.perform(delete("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token())))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/vehicles")
                        .header("Authorization", bearer(account.token())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void vehicleRetrievalLocationAndOptionalImageAreValidated() throws Exception {
        Account account = register("Photo Owner", uniqueEmail());
        String onePixelPng = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk"
                + "+A8AAQUBAScY42YAAAAASUVORK5CYII=";
        String imageDataUrl = "data:image/png;base64," + onePixelPng;

        String response = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(account.id(), uniqueRegistration(), 12000,
                                imageDataUrl, "12 Main Street, Nairobi")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.retrievalLocation").value("12 Main Street, Nairobi"))
                .andExpect(jsonPath("$.imageUrl").value(imageDataUrl))
                .andReturn().getResponse().getContentAsString();

        String vehicleId = JsonPath.read(response, "$.id");

        // Optional fields can be cleared by sending null (or blank text).
        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"retrievalLocation\":null,\"imageUrl\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.retrievalLocation").value(nullValue()))
                .andExpect(jsonPath("$.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.make").value("Toyota"))
                .andExpect(jsonPath("$.year").value(2020));

        // A data URL whose contents are not a supported image is rejected.
        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(account.id(), uniqueRegistration(), 1000,
                                "data:image/png;base64,bm90LWFuLWltYWdl", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Vehicle image must be a PNG, JPEG, WebP or GIF image."));

        // The declared MIME type must match the actual file signature.
        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(account.id(), uniqueRegistration(), 1000,
                                "data:image/jpeg;base64," + onePixelPng, "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Vehicle image type does not match its contents."));
    }

    @Test
    void vehicleCreateWithOnlyRequiredFieldsStoresNullOptionals() throws Exception {
        Account account = register("Minimal Owner", uniqueEmail());
        String registration = uniqueRegistration();

        String response = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId":"%s",
                                  "registrationNumber":"%s",
                                  "make":"Ford",
                                  "model":"Focus",
                                  "year":null,
                                  "color":null,
                                  "fuelType":null,
                                  "mileage":null,
                                  "imageUrl":null,
                                  "retrievalLocation":null
                                }
                                """.formatted(account.id(), registration)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.year").value(nullValue()))
                .andExpect(jsonPath("$.color").value(nullValue()))
                .andExpect(jsonPath("$.fuelType").value(nullValue()))
                .andExpect(jsonPath("$.mileage").value(nullValue()))
                .andExpect(jsonPath("$.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.retrievalLocation").value(nullValue()))
                .andReturn().getResponse().getContentAsString();

        String vehicleId = JsonPath.read(response, "$.id");

        // Optional values can be filled in later, then cleared again with null.
        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "year":2021,
                                  "color":"Red",
                                  "fuelType":"Hybrid",
                                  "mileage":1500,
                                  "imageUrl":null,
                                  "retrievalLocation":"Gate 4"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(2021))
                .andExpect(jsonPath("$.color").value("Red"))
                .andExpect(jsonPath("$.fuelType").value("Hybrid"))
                .andExpect(jsonPath("$.mileage").value(1500))
                .andExpect(jsonPath("$.retrievalLocation").value("Gate 4"));

        // Omitting an optional field keeps its stored value; only explicit null clears.
        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"color\":\"Blue\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.color").value("Blue"))
                .andExpect(jsonPath("$.year").value(2021))
                .andExpect(jsonPath("$.fuelType").value("Hybrid"))
                .andExpect(jsonPath("$.mileage").value(1500))
                .andExpect(jsonPath("$.retrievalLocation").value("Gate 4"));

        mockMvc.perform(put("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "year":null,
                                  "color":null,
                                  "fuelType":null,
                                  "mileage":null,
                                  "imageUrl":null,
                                  "retrievalLocation":null
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(nullValue()))
                .andExpect(jsonPath("$.color").value(nullValue()))
                .andExpect(jsonPath("$.fuelType").value(nullValue()))
                .andExpect(jsonPath("$.mileage").value(nullValue()))
                .andExpect(jsonPath("$.imageUrl").value(nullValue()))
                .andExpect(jsonPath("$.retrievalLocation").value(nullValue()))
                .andExpect(jsonPath("$.registrationNumber").value(registration))
                .andExpect(jsonPath("$.make").value("Ford"))
                .andExpect(jsonPath("$.model").value("Focus"));
    }

    @Test
    void vehicleRequiredFieldsAreEnforced() throws Exception {
        Account account = register("Validation Owner", uniqueEmail());

        mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(account.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId":"%s",
                                  "registrationNumber":"%s",
                                  "make":null,
                                  "model":"Focus"
                                }
                                """.formatted(account.id(), uniqueRegistration())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Make is required."));
    }

    @Test
    void customersCannotAccessAnotherCustomersData() throws Exception {
        Account owner = register("Owner One", uniqueEmail());
        Account other = register("Owner Two", uniqueEmail());

        String vehicleId = createVehicle(owner.token(), owner.id());
        createService(adminToken());

        mockMvc.perform(delete("/api/vehicles/{id}", vehicleId)
                        .header("Authorization", bearer(other.token())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").isNotEmpty());

        mockMvc.perform(get("/api/vehicles")
                        .param("customerId", owner.id())
                        .header("Authorization", bearer(other.token())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/appointments")
                        .param("customerId", owner.id())
                        .header("Authorization", bearer(other.token())))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", bearer(other.token())))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminApprovalRepairCompletionAndMaintenanceRecordFlow() throws Exception {
        Account customer = register("Service Customer", uniqueEmail());
        String adminToken = adminToken();
        String vehicleId = createVehicle(customer.token(), customer.id());
        String serviceId = createService(adminToken);

        String appointmentResponse = createAppointment(
                customer.token(), customer.id(), vehicleId, serviceId);
        String appointmentId = JsonPath.read(appointmentResponse, "$.id");
        String reference = JsonPath.read(appointmentResponse, "$.reference");

        assertThat(reference).startsWith("VC-");

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\",\"note\":\"Approved for workshop intake.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        String repairResponse = mockMvc.perform(get("/api/repairs")
                        .param("appointmentIds", appointmentId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].stage").value("APPOINTMENT_CONFIRMED"))
                .andReturn().getResponse().getContentAsString();

        String repairId = JsonPath.read(repairResponse, "$[0].id");

        mockMvc.perform(put("/api/repairs/{id}", repairId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "stage":"COMPLETED",
                                  "mechanic":"Marcus Webb",
                                  "notes":"Full service completed and road tested.",
                                  "estimatedCompletion":"%s"
                                }
                                """.formatted(LocalDate.now())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("COMPLETED"));

        mockMvc.perform(get("/api/appointments")
                        .param("customerId", customer.id())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));

        mockMvc.perform(get("/api/maintenance-records")
                        .param("customerId", customer.id())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].appointmentRef").value(reference))
                .andExpect(jsonPath("$[0].vehicleId").value(vehicleId));

        // Completing the same repair again must not create a duplicate history record.
        mockMvc.perform(put("/api/repairs/{id}", repairId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"stage\":\"COMPLETED\",\"mechanic\":\"Marcus Webb\","
                                + "\"notes\":\"Final checks repeated.\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/maintenance-records")
                        .param("customerId", customer.id())
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        String activities = mockMvc.perform(get("/api/activities")
                        .header("Authorization", bearer(customer.token())))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(activities).contains("Repair completed");
    }

    @Test
    void customerCannotChangeStatusAndAdminCanReject() throws Exception {
        Account customer = register("Rejected Customer", uniqueEmail());
        String adminToken = adminToken();
        String vehicleId = createVehicle(customer.token(), customer.id());
        String serviceId = createService(adminToken);
        String appointmentId = JsonPath.read(
                createAppointment(customer.token(), customer.id(), vehicleId, serviceId), "$.id");

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .header("Authorization", bearer(customer.token()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"APPROVED\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/appointments/{id}/status", appointmentId)
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"REJECTED\",\"note\":\"No suitable slot available.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.statusNote").value("No suitable slot available."));

        mockMvc.perform(get("/api/repairs")
                        .param("appointmentIds", appointmentId)
                        .header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private Account register(String fullName, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(fullName, email)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.user.avatarColor").isNotEmpty())
                .andExpect(jsonPath("$.user.address").value(""))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        return new Account(JsonPath.read(body, "$.token"), JsonPath.read(body, "$.user.id"), email);
    }

    private String adminToken() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(ADMIN_EMAIL, ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }

    private String createVehicle(String token, String customerId) throws Exception {
        String response = mockMvc.perform(post("/api/vehicles")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(vehicleJson(customerId, uniqueRegistration(), 30000)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private String createService(String adminToken) throws Exception {
        String response = mockMvc.perform(post("/api/services")
                        .header("Authorization", bearer(adminToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name":"Oil Change",
                                  "description":"Full synthetic oil and filter change",
                                  "price":45000,
                                  "durationMinutes":60,
                                  "icon":"Droplets",
                                  "active":true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private String createAppointment(String token, String customerId, String vehicleId, String serviceId)
            throws Exception {
        String response = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "customerId":"%s",
                                  "vehicleId":"%s",
                                  "serviceId":"%s",
                                  "date":"%s",
                                  "time":"09:30",
                                  "problem":"Engine oil needs replacing and a general inspection."
                                }
                                """.formatted(customerId, vehicleId, serviceId,
                                LocalDate.now().plusDays(3))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.reference").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        return response;
    }

    private String registerJson(String fullName, String email) {
        return """
                {
                  "fullName":"%s",
                  "email":"%s",
                  "phone":"0712345678",
                  "password":"Password123"
                }
                """.formatted(fullName, email);
    }

    private String vehicleJson(String customerId, String registrationNumber, int mileage) {
        return vehicleJson(customerId, registrationNumber, 2020, "White", "Petrol", mileage, null, null);
    }

    private String vehicleJson(String customerId, String registrationNumber, int mileage,
                               String imageUrl, String retrievalLocation) {
        return vehicleJson(customerId, registrationNumber, 2020, "White", "Petrol", mileage,
                imageUrl, retrievalLocation);
    }

    private String vehicleJson(String customerId, String registrationNumber, Integer year,
                               String color, String fuelType, Integer mileage,
                               String imageUrl, String retrievalLocation) {
        return """
                {
                  "customerId": %s,
                  "registrationNumber": %s,
                  "make": "Toyota",
                  "model": "Corolla",
                  "year": %s,
                  "color": %s,
                  "fuelType": %s,
                  "mileage": %s,
                  "imageUrl": %s,
                  "retrievalLocation": %s
                }
                """.formatted(
                jsonValue(customerId), jsonValue(registrationNumber),
                year == null ? "null" : year.toString(),
                jsonValue(color), jsonValue(fuelType),
                mileage == null ? "null" : mileage.toString(),
                jsonValue(imageUrl), jsonValue(retrievalLocation));
    }

    private String jsonValue(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }

    private String uniqueEmail() {
        return "customer-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private String uniqueRegistration() {
        return "T " + UUID.randomUUID().toString().substring(0, 6).toUpperCase() + " ABC";
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    private record Account(String token, String id, String email) {
    }
}
