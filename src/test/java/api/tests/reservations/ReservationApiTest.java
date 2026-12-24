package api.tests.reservations;

import api.base.BaseTest;
import api.models.Reservation;
import api.specs.RequestSpecs;
import api.utils.Fixtures;
import api.utils.TestData;
import api.utils.TestDataReader;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static api.specs.ResponseSpecs.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.notNullValue;

@Epic("Selassie's Table API")
@Feature("Reservations")
class ReservationApiTest extends BaseTest {

    private static final long UNKNOWN_ID = 999_999L;
    private static final String FILTER_DATE = "2098-03-14";

    @Test
    @DisplayName("R1 GET /api/reservations lists reservations with every contract field")
    void listsReservations() {
        given()
                .spec(RequestSpecs.json())
        .when()
                .get("/api/reservations")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", everyItem(hasKey("id")))
                .body("$", everyItem(hasKey("tableId")))
                .body("$", everyItem(hasKey("date")))
                .body("$", everyItem(hasKey("time")))
                .body("$", everyItem(hasKey("partySize")))
                .body("$", everyItem(hasKey("guestName")))
                .body("$", everyItem(hasKey("phone")));
    }

    @Test
    @DisplayName("R2 GET /api/reservations?date= returns only reservations on that date")
    void filtersReservationsByDate() {
        long reservationId = Fixtures.createReservation(Fixtures.createTable(4), FILTER_DATE);

        given()
                .spec(RequestSpecs.json())
                .queryParam("date", FILTER_DATE)
        .when()
                .get("/api/reservations")
        .then()
                .statusCode(200)
                .body("date", everyItem(equalTo(FILTER_DATE)))
                .body("id", hasItem((int) reservationId));
    }

    @Test
    @DisplayName("R3 POST /api/reservations returns 201, a Location header and the reservation")
    void createsAReservation() {
        long tableId = Fixtures.createTable(4);
        Reservation reservation = TestData.reservation(tableId, TestData.FUTURE_DATE);

        given()
                .spec(RequestSpecs.json())
                .body(reservation)
        .when()
                .post("/api/reservations")
        .then()
                .statusCode(201)
                .header("Location",
                        response -> endsWith("/api/reservations/" + response.path("id")))
                .body("id", notNullValue())
                .body("tableId", equalTo((int) tableId))
                .body("date", equalTo(reservation.date()))
                .body("time", equalTo(reservation.time() + ":00"))
                .body("partySize", equalTo(reservation.partySize()))
                .body("guestName", equalTo(reservation.guestName()))
                .body("phone", equalTo(reservation.phone()));
    }

    @Test
    @DisplayName("R4 GET /api/reservations/{id} returns the reservation that was created")
    void getsAReservation() {
        long tableId = Fixtures.createTable(4);
        long reservationId = Fixtures.createReservation(tableId, TestData.FUTURE_DATE);

        given()
                .spec(RequestSpecs.json())
        .when()
                .get("/api/reservations/{id}", reservationId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) reservationId))
                .body("tableId", equalTo((int) tableId))
                .body("guestName", equalTo(TestData.GUEST_NAME));
    }

    @Test
    @DisplayName("R5 PUT /api/reservations/{id} changes the reservation and keeps its id")
    void updatesAReservation() {
        long tableId = Fixtures.createTable(4);
        long reservationId = Fixtures.createReservation(tableId, TestData.FUTURE_DATE);
        Reservation changed = TestData.reservation(tableId, TestData.FUTURE_DATE).withPartySize(4);

        given()
                .spec(RequestSpecs.json())
                .body(changed)
        .when()
                .put("/api/reservations/{id}", reservationId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) reservationId))
                .body("partySize", equalTo(4));
    }

    @Test
    @DisplayName("R6 DELETE /api/reservations/{id} returns 204 and the reservation is gone")
    void deletesAReservation() {
        long tableId = Fixtures.createTable(4);
        long reservationId = Fixtures.createReservation(tableId, TestData.FUTURE_DATE);

        given()
                .spec(RequestSpecs.json())
        .when()
                .delete("/api/reservations/{id}", reservationId)
        .then()
                .statusCode(204)
                .body(emptyString());

        given().spec(RequestSpecs.json())
                .when().get("/api/reservations/{id}", reservationId)
                .then().spec(apiError(404));
    }

    @Test
    @DisplayName("R7 POST /api/reservations with no date and party size 0 returns 400 per field")
    void rejectsAnInvalidReservation() {
        given()
                .spec(RequestSpecs.json())
                .body(TestDataReader.read("invalid-reservation.json"))
        .when()
                .post("/api/reservations")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("date"))
                .body("fields", hasKey("partySize"));
    }

    @Test
    @DisplayName("R8 POST /api/reservations for an unknown table returns 404")
    void returns404WhenReservingAnUnknownTable() {
        given()
                .spec(RequestSpecs.json())
                .body(TestData.reservation(UNKNOWN_ID, TestData.FUTURE_DATE))
        .when()
                .post("/api/reservations")
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("R9 GET /api/reservations/{id} for an unknown id returns 404")
    void returns404ForAnUnknownReservation() {
        given()
                .spec(RequestSpecs.json())
        .when()
                .get("/api/reservations/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("R10 PUT /api/reservations/{id} for an unknown id returns 404")
    void returns404WhenUpdatingAnUnknownReservation() {
        long tableId = Fixtures.createTable(4);

        given()
                .spec(RequestSpecs.json())
                .body(TestData.reservation(tableId, TestData.FUTURE_DATE))
        .when()
                .put("/api/reservations/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("R11 DELETE /api/reservations/{id} for an unknown id returns 404")
    void returns404WhenDeletingAnUnknownReservation() {
        given()
                .spec(RequestSpecs.json())
        .when()
                .delete("/api/reservations/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @DisplayName("R12 GET /api/reservations?date=not-a-date returns 400 naming the date")
    void rejectsAnInvalidDateFilter() {
        given()
                .spec(RequestSpecs.json())
                .queryParam("date", "not-a-date")
        .when()
                .get("/api/reservations")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("date"));
    }
}
