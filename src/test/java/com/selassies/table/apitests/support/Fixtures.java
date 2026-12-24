package com.selassies.table.apitests.support;

import static io.restassured.RestAssured.given;

/**
 * "Given" steps that create the data a test needs. Each one fails loudly if the setup call
 * itself does not succeed, so a broken precondition is not mistaken for the behaviour under test.
 */
public final class Fixtures {

    private Fixtures() {
    }

    /** Creates a table only this test uses, so tests never compete for a table or slot. */
    public static long createTable(int seats) {
        return given().spec(Api.spec()).body(TestData.table(seats))
                .when().post("/api/tables")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    public static long createReservation(long tableId, String date) {
        return given().spec(Api.spec()).body(TestData.reservation(tableId, date, 2))
                .when().post("/api/reservations")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    public static long createBooking(long tableId, String time) {
        return given().spec(Api.spec())
                .header("Idempotency-Key", TestData.newIdempotencyKey())
                .body(TestData.booking(tableId, time))
                .when().post("/api/bookings")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }

    public static void cancelBooking(long bookingId) {
        given().spec(Api.spec())
                .when().post("/api/bookings/{id}/cancellation", bookingId)
                .then().statusCode(200);
    }
}
