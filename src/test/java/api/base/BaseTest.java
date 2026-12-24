package api.base;

import api.utils.Config;
import api.utils.ContractValidation;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import org.junit.jupiter.api.BeforeAll;

/**
 * Parent of every test class. Points REST Assured at the API and attaches, once for the whole
 * run, the Allure request log and the OpenAPI contract check. The API has no authentication,
 * so nothing is set for it here.
 */
public abstract class BaseTest {

    @BeforeAll
    static void configureRestAssured() {
        RestAssured.baseURI = Config.baseUrl();
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
        if (RestAssured.filters().isEmpty()) {
            RestAssured.filters(new AllureRestAssured(), ContractValidation.filter());
        }
    }
}
