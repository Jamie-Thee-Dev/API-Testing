package com.selassies.table.apitests;

import com.selassies.table.apitests.support.Api;
import com.selassies.table.apitests.support.Fixtures;
import com.selassies.table.apitests.support.TestData;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Story;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static com.selassies.table.apitests.support.ApiErrors.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;

@Epic("Selassie's Table API")
@Feature("Bookings")
class BookingApiTest {

    private static final String IDEMPOTENCY_KEY = "Idempotency-Key";
    private static final long UNKNOWN_ID = 999_999L;

    @Test
    @Story("Create")
    @DisplayName("B1 POST /api/bookings returns 201, a Location header and a CONFIRMED booking")
    void createsABooking() {
        long tableId = Fixtures.createTable(4);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .statusCode(201)
                .header("Location", response -> endsWith("/api/bookings/" + response.path("id")))
                .body("id", notNullValue())
                .body("tableId", equalTo((int) tableId))
                .body("date", equalTo(TestData.FUTURE_DATE))
                .body("time", equalTo(TestData.EVENING + ":00"))
                .body("partySize", equalTo(2))
                .body("guestName", equalTo(TestData.GUEST_NAME))
                .body("phone", equalTo(TestData.PHONE))
                .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @Story("Retry safety")
    @DisplayName("B2 A retry with the same key returns the original booking as a 200 replay")
    void retryWithTheSameKeyReturnsTheOriginalBooking() {
        Map<String, Object> booking = TestData.booking(Fixtures.createTable(4), TestData.EVENING);
        String key = TestData.newIdempotencyKey();
        int firstId = book(key, booking).then().statusCode(201).extract().path("id");

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, key)
                .body(booking)
        .when()
                .post("/api/bookings")
        .then()
                .statusCode(200)
                .header("Idempotent-Replayed", "true")
                .header("Location", endsWith("/api/bookings/" + firstId))
                .body("id", equalTo(firstId))
                .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @Story("Retry safety")
    @DisplayName("B3 A retry with the same key stores no second booking")
    void retryWithTheSameKeyCreatesNoSecondBooking() {
        Map<String, Object> booking = TestData.booking(Fixtures.createTable(4), TestData.EVENING);
        String key = TestData.newIdempotencyKey();
        int firstId = book(key, booking).then().statusCode(201).extract().path("id");

        book(key, booking).then().statusCode(200);

        given().spec(Api.spec())
                .when().get("/api/bookings/{id}/history", firstId)
                .then().statusCode(200).body("$", hasSize(1));
        // Tests run one at a time, so a duplicate stored by the retry would have the next id.
        given().spec(Api.spec())
                .when().get("/api/bookings/{id}", firstId + 1)
                .then().spec(apiError(404));
    }

    @Test
    @Story("Retry safety")
    @DisplayName("B4 Reusing a key with a different body returns 422")
    void rejectsTheSameKeyWithADifferentBody() {
        long tableId = Fixtures.createTable(4);
        String key = TestData.newIdempotencyKey();
        book(key, TestData.booking(tableId, TestData.EVENING)).then().statusCode(201);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, key)
                .body(TestData.booking(tableId, "21:30"))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(422));
    }

    @Test
    @Story("Table conflicts")
    @DisplayName("B5 A second party booking the same table and time is refused with 409")
    void rejectsABookingForATakenSlot() {
        long tableId = Fixtures.createTable(4);
        Fixtures.createBooking(tableId, TestData.EVENING);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(409));
    }

    @Test
    @Story("Table conflicts")
    @DisplayName("B6 A booking two hours after another on the same table is accepted")
    void acceptsABookingTwoHoursLater() {
        long tableId = Fixtures.createTable(4);
        Fixtures.createBooking(tableId, TestData.EVENING);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, "21:30"))
        .when()
                .post("/api/bookings")
        .then()
                .statusCode(201);
    }

    @Test
    @Story("Table conflicts")
    @DisplayName("B7 A booking for a slot held by a reservation is refused with 409")
    void rejectsASlotHeldByAReservation() {
        long tableId = Fixtures.createTable(4);
        Fixtures.createReservation(tableId, TestData.FUTURE_DATE);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(409));
    }

    @Test
    @Story("Create")
    @DisplayName("B8 POST /api/bookings for an unknown table returns 404")
    void returns404WhenBookingAnUnknownTable() {
        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(UNKNOWN_ID, TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(404));
    }

    @Test
    @Story("Validation")
    @DisplayName("B9 A party larger than the table seats returns 400 naming partySize")
    void rejectsAPartyTooLargeForTheTable() {
        Map<String, Object> booking = new HashMap<>(
                TestData.booking(Fixtures.createTable(2), TestData.EVENING));
        booking.put("partySize", 3);

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(booking)
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("partySize"));
    }

    @Test
    @Story("Validation")
    @DisplayName("B10 POST /api/bookings without an Idempotency-Key returns 400")
    void rejectsAMissingIdempotencyKey() {
        given()
                .spec(Api.spec())
                .body(TestData.booking(Fixtures.createTable(4), TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey(IDEMPOTENCY_KEY));
    }

    @Test
    @Story("Validation")
    @DisplayName("B11 POST /api/bookings with a blank Idempotency-Key returns 400")
    void rejectsABlankIdempotencyKey() {
        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, "  ")
                .body(TestData.booking(Fixtures.createTable(4), TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey(IDEMPOTENCY_KEY));
    }

    @Test
    @Story("Validation")
    @DisplayName("B12 POST /api/bookings with missing and invalid fields returns 400 with field detail")
    void rejectsAnInvalidBooking() {
        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(Map.of("tableId", 1, "partySize", 0, "guestName", ""))
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("date"))
                .body("fields", hasKey("time"))
                .body("fields", hasKey("partySize"))
                .body("fields", hasKey("guestName"));
    }

    @Test
    @Story("Validation")
    @DisplayName("B13 POST /api/bookings for a past date returns 400 naming the date")
    void rejectsADateInThePast() {
        Map<String, Object> booking = new HashMap<>(
                TestData.booking(Fixtures.createTable(4), TestData.EVENING));
        booking.put("date", "2020-01-01");

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(booking)
        .when()
                .post("/api/bookings")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("date"));
    }

    @Test
    @Story("Read")
    @DisplayName("B14 GET /api/bookings/{id} returns the booking that was created")
    void getsABooking() {
        long tableId = Fixtures.createTable(4);
        long bookingId = Fixtures.createBooking(tableId, TestData.EVENING);

        given()
                .spec(Api.spec())
        .when()
                .get("/api/bookings/{id}", bookingId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) bookingId))
                .body("tableId", equalTo((int) tableId))
                .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @Story("Read")
    @DisplayName("B15 GET /api/bookings/{id} for an unknown id returns 404")
    void returns404ForAnUnknownBooking() {
        given()
                .spec(Api.spec())
        .when()
                .get("/api/bookings/{id}", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @Story("Cancel")
    @DisplayName("B16 Cancelling keeps the booking, now with status CANCELLED")
    void cancelsABooking() {
        long bookingId = Fixtures.createBooking(Fixtures.createTable(4), TestData.EVENING);

        given()
                .spec(Api.spec())
        .when()
                .post("/api/bookings/{id}/cancellation", bookingId)
        .then()
                .statusCode(200)
                .body("id", equalTo((int) bookingId))
                .body("status", equalTo("CANCELLED"));

        given().spec(Api.spec())
                .when().get("/api/bookings/{id}", bookingId)
                .then().statusCode(200).body("status", equalTo("CANCELLED"));
    }

    @Test
    @Story("Cancel")
    @DisplayName("B17 Cancelling twice returns 200 and adds no second cancel event")
    void cancellingTwiceIsSafe() {
        long bookingId = Fixtures.createBooking(Fixtures.createTable(4), TestData.EVENING);
        Fixtures.cancelBooking(bookingId);

        given()
                .spec(Api.spec())
        .when()
                .post("/api/bookings/{id}/cancellation", bookingId)
        .then()
                .statusCode(200)
                .body("status", equalTo("CANCELLED"));

        given().spec(Api.spec())
                .when().get("/api/bookings/{id}/history", bookingId)
                .then().statusCode(200).body("$", hasSize(2));
    }

    @Test
    @Story("Cancel")
    @DisplayName("B18 A cancelled booking frees its slot for another party")
    void cancellingFreesTheSlot() {
        long tableId = Fixtures.createTable(4);
        Fixtures.cancelBooking(Fixtures.createBooking(tableId, TestData.EVENING));

        given()
                .spec(Api.spec())
                .header(IDEMPOTENCY_KEY, TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, TestData.EVENING))
        .when()
                .post("/api/bookings")
        .then()
                .statusCode(201);
    }

    @Test
    @Story("Cancel")
    @DisplayName("B19 Cancelling an unknown booking returns 404")
    void returns404WhenCancellingAnUnknownBooking() {
        given()
                .spec(Api.spec())
        .when()
                .post("/api/bookings/{id}/cancellation", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    @Test
    @Story("History")
    @DisplayName("B20 History lists CREATED then CANCELLED, each with a time")
    void historyListsCreationThenCancellation() {
        long bookingId = Fixtures.createBooking(Fixtures.createTable(4), TestData.EVENING);
        Fixtures.cancelBooking(bookingId);

        given()
                .spec(Api.spec())
        .when()
                .get("/api/bookings/{id}/history", bookingId)
        .then()
                .statusCode(200)
                .body("$", hasSize(2))
                .body("[0].type", equalTo("CREATED"))
                .body("[1].type", equalTo("CANCELLED"))
                .body("[0].occurredAt", notNullValue())
                .body("[1].occurredAt", notNullValue());
    }

    @Test
    @Story("History")
    @DisplayName("B21 History of an unknown booking returns 404")
    void returns404ForTheHistoryOfAnUnknownBooking() {
        given()
                .spec(Api.spec())
        .when()
                .get("/api/bookings/{id}/history", UNKNOWN_ID)
        .then()
                .spec(apiError(404));
    }

    private static Response book(String idempotencyKey, Map<String, Object> booking) {
        return given().spec(Api.spec())
                .header(IDEMPOTENCY_KEY, idempotencyKey)
                .body(booking)
                .when().post("/api/bookings");
    }
}
