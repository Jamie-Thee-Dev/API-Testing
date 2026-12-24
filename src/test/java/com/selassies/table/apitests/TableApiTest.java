package com.selassies.table.apitests;

import com.selassies.table.apitests.support.Api;
import com.selassies.table.apitests.support.Fixtures;
import com.selassies.table.apitests.support.TestData;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.selassies.table.apitests.support.ApiErrors.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

@Epic("Selassie's Table API")
@Feature("Tables")
class TableApiTest {

    private static final long UNKNOWN_ID = 999_999L;

    @Test
    @DisplayName("T1 GET /api/tables lists the seeded tables with every contract field")
    void listsTables() {
        given()
                .spec(Api.spec())
        .when()
                .get("/api/tables")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("label", hasItem("T1"))
                .body("$", everyItem(hasKey("id")))
                .body("$", everyItem(hasKey("label")))
                .body("$", everyItem(hasKey("seats")))
                .body("$", everyItem(hasKey("area")));
    }

    @Test
    @DisplayName("T2 GET /api/tables/{id} returns the table that was created")
    void getsATable() {
        long tableId = Fixtures.createTable(4);

        given()
                .spec(Api.spec())
        .when()
                .get("/api/tables/{id}", tableId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) tableId))
                .body("seats", equalTo(4))
                .body("area", equalTo("Test area"));
    }

    @Test
    @DisplayName("T3 POST /api/tables returns 201, a Location header and the stored table")
    void createsATable() {
        Map<String, Object> table = TestData.table(6);

        given()
                .spec(Api.spec())
                .body(table)
        .when()
                .post("/api/tables")
        .then()
                .statusCode(201)
                .header("Location", response -> endsWith("/api/tables/" + response.path("id")))
                .body("id", notNullValue())
                .body("label", equalTo(table.get("label")))
                .body("seats", equalTo(6))
                .body("area", equalTo("Test area"));
    }

    @Test
    @DisplayName("T4 PUT /api/tables/{id} changes the table and keeps its id")
    void updatesATable() {
        long tableId = Fixtures.createTable(2);

        given()
                .spec(Api.spec())
                .body(Map.of("label", "QA-renamed", "seats", 8, "area", "Terrace"))
        .when()
                .put("/api/tables/{id}", tableId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) tableId))
                .body("label", equalTo("QA-renamed"))
                .body("seats", equalTo(8))
                .body("area", equalTo("Terrace"));
    }

    @Test
    @DisplayName("T5 DELETE /api/tables/{id} returns 204 and the table is gone")
    void deletesATable() {
        long tableId = Fixtures.createTable(2);

        given()
                .spec(Api.spec())
        .when()
                .delete("/api/tables/{id}", tableId)
        .then()
                .statusCode(204)
                .body(emptyString());

        given().spec(Api.spec())
                .when().get("/api/tables/{id}", tableId)
                .then().spec(apiError(404));
    }

    @Test
    @DisplayName("T6 POST /api/tables with a blank label and zero seats returns 400 with field detail")
    void rejectsAnInvalidTable() {
        given()
                .spec(Api.spec())
                .body(Map.of("label", "", "seats", 0, "area", "Window"))
        .when()
                .post("/api/tables")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("label"))
                .body("fields", hasKey("seats"));
    }

    @Test
    @DisplayName("T7 GET /api/tables/{id} for an unknown id returns 404")
    void returns404ForAnUnknownTable() {
        given()
                .spec(Api.spec())
        .when()
                .get("/api/tables/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("T8 PUT /api/tables/{id} for an unknown id returns 404")
    void returns404WhenUpdatingAnUnknownTable() {
        given()
                .spec(Api.spec())
                .body(TestData.table(4))
        .when()
                .put("/api/tables/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("T9 DELETE /api/tables/{id} for an unknown id returns 404")
    void returns404WhenDeletingAnUnknownTable() {
        given()
                .spec(Api.spec())
        .when()
                .delete("/api/tables/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("T10 GET /api/tables/abc returns 400 naming the id")
    void rejectsANonNumericTableId() {
        given()
                .spec(Api.spec())
        .when()
                .get("/api/tables/abc")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("id"));
    }

    @Test
    @DisplayName("T11 POST /api/tables with broken JSON returns 400")
    void rejectsMalformedJson() {
        given()
                .spec(Api.spec())
                .body("{\"label\":")
        .when()
                .post("/api/tables")
        .then()
                .spec(apiError(400));
    }
}
