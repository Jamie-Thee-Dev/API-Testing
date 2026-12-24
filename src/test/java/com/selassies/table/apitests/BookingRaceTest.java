package com.selassies.table.apitests;

import com.selassies.table.apitests.support.Api;
import com.selassies.table.apitests.support.Fixtures;
import com.selassies.table.apitests.support.TestData;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Sends many requests at the same moment. A booking app that times out often retries while
 * the first request is still in flight, and two diners can tap "book" for one table at once.
 * Tests that send one request at a time cannot see either case.
 */
@Epic("Selassie's Table API")
@Feature("Bookings under concurrent load")
class BookingRaceTest {

    private static final int SIMULTANEOUS_REQUESTS = 10;
    private static final int REPEATS = SIMULTANEOUS_REQUESTS - 1;

    @Test
    @DisplayName("X1 Ten copies of one request sent at once create exactly one booking")
    void simultaneousRetriesCreateOneBooking() throws Exception {
        Map<String, Object> booking = TestData.booking(Fixtures.createTable(4), TestData.EVENING);
        String key = TestData.newIdempotencyKey();

        List<Response> responses = sendAtOnce(() -> book(key, booking));

        long distinctIds = responses.stream()
                .map(response -> response.path("id"))
                .distinct()
                .count();
        assertAll(
                () -> assertEquals(1, countWithStatus(responses, 201), "created"),
                () -> assertEquals(REPEATS, countWithStatus(responses, 200), "replayed"),
                () -> assertEquals(1, distinctIds, "distinct booking ids"));
    }

    @Test
    @DisplayName("X2 Ten parties booking one table and time at once: one gets it, nine get 409")
    void simultaneousBookingsForOneSlotLetOneThrough() throws Exception {
        long tableId = Fixtures.createTable(4);
        Map<String, Object> booking = TestData.booking(tableId, TestData.EVENING);

        List<Response> responses = sendAtOnce(() -> book(TestData.newIdempotencyKey(), booking));

        assertAll(
                () -> assertEquals(1, countWithStatus(responses, 201), "created"),
                () -> assertEquals(REPEATS, countWithStatus(responses, 409), "refused"));
    }

    private static Response book(String idempotencyKey, Map<String, Object> booking) {
        return given().spec(Api.spec())
                .header("Idempotency-Key", idempotencyKey)
                .body(booking)
                .when().post("/api/bookings");
    }

    // Every request waits on one latch, then all are released together so they really overlap.
    private static List<Response> sendAtOnce(Callable<Response> request) throws Exception {
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<Response>> pending = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(SIMULTANEOUS_REQUESTS)) {
            for (int i = 0; i < SIMULTANEOUS_REQUESTS; i++) {
                pending.add(executor.submit(() -> {
                    startSignal.await();
                    return request.call();
                }));
            }
            startSignal.countDown();
        }
        List<Response> responses = new ArrayList<>();
        for (Future<Response> response : pending) {
            responses.add(response.get());
        }
        return responses;
    }

    private static long countWithStatus(List<Response> responses, int status) {
        return responses.stream().filter(response -> response.statusCode() == status).count();
    }
}
