package api.tests.availability;

import api.base.BaseTest;
import api.specs.RequestSpecs;
import api.utils.Fixtures;
import api.utils.TestData;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static api.specs.ResponseSpecs.apiError;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

@Epic("Selassie's Table API")
@Feature("Availability")
class AvailabilityApiTest extends BaseTest {

    @Test
    @DisplayName("A1 GET /api/availability includes a free table that seats the party")
    void listsAFreeTableThatFits() {
        long tableId = Fixtures.createTable(6);

        given()
                .spec(RequestSpecs.json())
                .queryParam("date", TestData.FUTURE_DATE)
                .queryParam("time", TestData.EVENING)
                .queryParam("partySize", 5)
        .when()
                .get("/api/availability")
        .then()
                .statusCode(200)
                .body("id", hasItem((int) tableId))
                .body("seats", everyItem(greaterThanOrEqualTo(5)));
    }

    @Test
    @DisplayName("A2 GET /api/availability leaves out a table booked for an overlapping time")
    void leavesOutABookedTable() {
        long tableId = Fixtures.createTable(4);
        Fixtures.createBooking(TestData.booking(tableId));

        given()
                .spec(RequestSpecs.json())
                .queryParam("date", TestData.FUTURE_DATE)
                .queryParam("time", "20:30")
                .queryParam("partySize", 2)
        .when()
                .get("/api/availability")
        .then()
                .statusCode(200)
                .body("id", not(hasItem((int) tableId)));
    }

    @Test
    @DisplayName("A3 GET /api/availability leaves out a table with too few seats")
    void leavesOutATableTooSmall() {
        long tableId = Fixtures.createTable(2);

        given()
                .spec(RequestSpecs.json())
                .queryParam("date", TestData.FUTURE_DATE)
                .queryParam("time", TestData.EVENING)
                .queryParam("partySize", 3)
        .when()
                .get("/api/availability")
        .then()
                .statusCode(200)
                .body("id", not(hasItem((int) tableId)));
    }

    @Test
    @DisplayName("A4 GET /api/availability without parameters returns 400 naming each one")
    void rejectsMissingParameters() {
        given()
                .spec(RequestSpecs.json())
        .when()
                .get("/api/availability")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("date"))
                .body("fields", hasKey("time"))
                .body("fields", hasKey("partySize"));
    }

    @Test
    @DisplayName("A5 GET /api/availability with party size 0 returns 400 naming partySize")
    void rejectsAPartySizeBelowOne() {
        given()
                .spec(RequestSpecs.json())
                .queryParam("date", TestData.FUTURE_DATE)
                .queryParam("time", TestData.EVENING)
                .queryParam("partySize", 0)
        .when()
                .get("/api/availability")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("partySize"));
    }

    @Test
    @DisplayName("A6 GET /api/availability with time=evening returns 400 naming time")
    void rejectsATimeThatIsNotHoursAndMinutes() {
        given()
                .spec(RequestSpecs.json())
                .queryParam("date", TestData.FUTURE_DATE)
                .queryParam("time", "evening")
                .queryParam("partySize", 2)
        .when()
                .get("/api/availability")
        .then()
                .spec(apiError(400))
                .body("fields", hasKey("time"));
    }
}
