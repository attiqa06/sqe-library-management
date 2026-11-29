# API Exploration Notes (Lab 12, Task 2)

Start the app: `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`
(listens on http://localhost:8081, because port 8080 is used by a Windows background service on my machine).
Each request was run with curl.exe on Windows. Anything surprising is marked ⚠.

| # | Request | Expected (from contract) | Actual | Surprise? |
|---|---------|--------------------------|--------|-----------|
| 1 | `curl.exe -i -X POST localhost:8081/books -H "Content-Type: application/json" -d "{\"title\":\"Clean Code\",\"isbn\":\"9780132350884\",\"author\":\"R. Martin\",\"totalCopies\":1}"` | 201, book JSON with 4 fields | 201, `Content-Type: application/json`, `{"isbn":"9780132350884","title":"Clean Code","author":"R. Martin","totalCopies":1,"availableCopies":1}` | ⚠ Extra field `totalCopies` (5 fields, contract allows 4) |
| 2 | `curl.exe -i localhost:8081/books` | 200, JSON array | 200, `[{"isbn":"9780132350884","title":"Clean Code","author":"R. Martin","totalCopies":1,"availableCopies":1}]` | ⚠ Extra field `totalCopies` not in the contract |
| 3 | `curl.exe -i localhost:8081/books/9780132350884` | 200, book JSON | 200, `{"isbn":"9780132350884","title":"Clean Code","author":"R. Martin","totalCopies":1,"availableCopies":1}` | ⚠ Extra field `totalCopies` not in the contract |
| 4 | `curl.exe -i -X POST localhost:8081/members/501/borrow -H "Content-Type: application/json" -d "{\"isbn\":\"9780132350884\"}"` | 200, `{isbn, availableCopies: 0}` | 200, `{"isbn":"9780132350884","availableCopies":0}` | No |
| 5 | `curl.exe -i -X POST localhost:8081/members/501/return -H "Content-Type: application/json" -d "{\"isbn\":\"9780132350884\"}"` | 200, `{isbn, availableCopies: 1}` | 200, `{"isbn":"9780132350884","availableCopies":1}` | No |
| 6 | `curl.exe -i "localhost:8081/members/501/fines?daysOverdue=15"` | 200, `{memberId:501, daysOverdue:15, tier:"High"}` | 200, `{"tier":"High","daysOverdue":15,"memberId":501}` | No (field order differs, which is fine for JSON) |
| 7 | Missing field: `curl.exe -i -X POST localhost:8081/books -H "Content-Type: application/json" -d "{\"isbn\":\"1\",\"author\":\"A\",\"totalCopies\":1}"` | 400, error mentions title | 400, `{"error":"title is required"}` | No |
| 8 | Wrong type: `... POST /books -d "{\"title\":\"T\",\"isbn\":\"2\",\"author\":\"A\",\"totalCopies\":\"two\"}"` | 400 | 400, `{"error":"totalCopies must be an integer >= 1"}` | No |
| 9 | Unknown ISBN: `curl.exe -i localhost:8081/books/nope` | 404, `{"error": ...}` | 404, `{"error":"Unknown ISBN: nope"}` | No |
| 10 | `curl.exe -i "localhost:8081/members/501/fines?daysOverdue=-1"` | 400 | 400, `{"error":"daysOverdue cannot be negative"}` | No |
| 11 | `curl.exe -i "localhost:8081/members/501/fines"` | 400 | 400, `{"error":"daysOverdue is required"}` | No |
| 12 | Duplicate ISBN: repeat request 1 | 409 | 409, `{"error":"ISBN already exists"}` | No |

## Defect observed in requests 1, 2 and 3

The book JSON returned by requests 1, 2 and 3 on the **unfixed** starter `Book.java`
(without `@JsonIgnore`) contains an extra field, `totalCopies`, that the contract does not
list (the contract says exactly: title, isbn, author, availableCopies). It is an internal
field leaking through serialization of `getTotalCopies()`. See the Task 5 GitHub issue.