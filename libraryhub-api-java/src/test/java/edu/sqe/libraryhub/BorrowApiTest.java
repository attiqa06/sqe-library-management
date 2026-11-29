package edu.sqe.libraryhub;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

class BorrowApiTest extends ApiTestBase {

    private static void borrow(int member, String isbn, int expectedStatus) {
        given().contentType(JSON).body(Map.of("isbn", isbn))
        .when().post("/members/" + member + "/borrow")
        .then().statusCode(expectedStatus);
    }

    @Test
    void borrowBookWhenAvailable() {
        addBook("9780132350884", 1);

        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
        .when().post("/members/501/borrow")
        .then()
            .statusCode(200)                                                   // layer 1
            .contentType(JSON)                                                 // layer 1
            .body(matchesJsonSchemaInClasspath("schemas/inventory.schema.json")) // layer 2
            .body("isbn", equalTo("9780132350884"))                            // layer 3
            .body("availableCopies", equalTo(0));
    }

    @Test // N2
    void borrowWhenNoCopiesLeftReturns400() {
        addBook("9780132350884", 1);
        borrow(1, "9780132350884", 200);

        given().contentType(JSON).body(Map.of("isbn", "9780132350884"))
        .when().post("/members/2/borrow")
        .then()
            .statusCode(400)
            .contentType(JSON)
            .body(matchesJsonSchemaInClasspath("schemas/error.schema.json"))
            .body("error", containsStringIgnoringCase("copies"));
    }

    @Test // N6 (BVA: limit of 5)
    void sixthLoanForSameMemberIsRejected() {
        String[] isbns = {"1001", "1002", "1003", "1004", "1005", "1006"};
        for (String isbn : isbns) addBook(isbn, 1);

        for (int i = 0; i < 5; i++) borrow(9, isbns[i], 200);

        given().contentType(JSON).body(Map.of("isbn", isbns[5]))
        .when().post("/members/9/borrow")
        .then()
            .statusCode(400)
            .body("error", containsString("limit"));
    }

    @Test
    void borrowUnknownIsbnReturns404() {
        borrow(1, "does-not-exist", 404);
    }

    @Test
    void borrowWithoutIsbnReturns400() {
        given().contentType(JSON).body(Map.of())
        .when().post("/members/1/borrow")
        .then()
            .statusCode(400)
            .body("error", containsString("isbn"));
    }
}
