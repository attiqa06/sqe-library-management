# GitHub issue draft (use .github/ISSUE_TEMPLATE/bug_report.md)

**Title:** GET /books exposes internal field `totalCopies`, violating the API contract

## Description
The Book JSON returned by POST /books, GET /books and GET /books/{isbn} contains five
fields. The contract allows exactly four: title, isbn, author, availableCopies. The extra
field `totalCopies` is an internal implementation detail leaked through Jackson
serialization of the `Book.getTotalCopies()` getter.

## Steps to Reproduce
1. Use the starter `Book.java` (no `@JsonIgnore` on `getTotalCopies()`).
2. `POST /books` with `{"title":"Clean Code","isbn":"9780132350884","author":"R. Martin","totalCopies":3}`.
3. `GET /books`.
4. Or run `BooksApiTest#bookListMatchesContractSchema`.

## Expected Result
Each item has exactly: title, isbn, author, availableCopies.

## Actual Result
Each item also contains `"totalCopies": 3`. The schema test fails with an
additionalProperties violation naming `totalCopies`.

## Environment
Windows/Linux, JDK 17+, Spring Boot 3.3.5, REST Assured (managed version), branch feature/lab12-api-tests.

## Severity
Medium. No crash or data loss, but the response breaks the published contract
(clients using strict schemas will fail) and exposes internal state.

## Fix
Annotate `getTotalCopies()` with `@JsonIgnore`. Verified by the schema test.
