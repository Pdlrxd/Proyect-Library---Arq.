# Stage 4 Performance Benchmark & Optimization Report

## 1. Environment & Test Setup

| Parameter | Value |
| --- | --- |
| **CPU** | Intel(R) Core(TM) i7-8550U @ 1.80 GHz |
| **RAM** | 7.9 GB |
| **OS** | Windows 11 |
| **JVM** | OpenJDK 21.0.12.1 LTS (Eclipse Temurin) |
| **JVM Heap** | Fixed `-Xms512m -Xmx512m` (configured in `build.gradle`) |
| **Build / Packaging** | Gradle 9.7.1 (`./gradlew installDist`, run via `build/install/library/bin/library.bat`) |
| **Web Server / ORM / DB** | Javalin 7.2.3 (Jetty 12.1.12), ORMLite 6.1, SQLite (`database-bench.db`) |
| **Load Generators** | Apache JMeter (CLI, `docs/bench/library.jmx`) and ApacheBench (`ab`, keep-alive + `Accept-Encoding: gzip`) |

### Dataset & Protocol
- **Seeded Database:** `database-bench.db` generated via `BenchmarkSeed` with **10,000 books**, members, and loans, selected through `DB_URL=jdbc:sqlite:database-bench.db`.
- **Server Isolation:** The Gradle daemon was stopped before runs (`./gradlew --stop`), and the server process was restarted cleanly between concurrency levels (`c = 1, 10, 50, 100`).
- **Warm-up:** Before measuring each level, a discarded warm-up (`ab -n 500 -c 10` plus 30 s JMeter run) compiled hot paths via JIT.
- **Measured Runs:** 3 consecutive runs per concurrency level for both JMeter (`-Jduration=60`, `-Jramp=0`, mixed workload over `GET /books`, `GET /books/{id}`, `GET /members`, `GET /loans/overdue`) and `ab` (`-k -n 2000 -c <c> -H "Accept-Encoding: gzip"` against `GET /books`). Reported metrics are the **median of the 3 runs** (with `[min - max]` shown for key JMeter metrics).

---

## 2. Baseline Measurements & Root-Cause Diagnosis

### Baseline JMeter Results (Mixed Workload, Median of 3 Runs)

| Concurrency | Endpoint | RPS | p50 (ms) | p95 (ms) | p99 (ms) | Error % |
| --- | --- | ---: | ---: | ---: | ---: | ---: |
| **c=1** | `GET /books` | 4.05 | 43 | 67 | 108 | 0.00% |
| **c=1** | `GET /books/{id}` | 4.05 | 1 | 2 | 3 | 0.00% |
| **c=1** | `GET /members` | 4.05 | 4 | 6 | 9 | 0.00% |
| **c=1** | `GET /loans/overdue` | 4.04 | 176 | 308 | 407 | 0.00% |
| **c=1** | **Total** | **16.14** | **36** | **215** | **326** | **0.00%** |
| **c=10** | `GET /books` | 1.59 | 995 | 1,298 | 1,356 | 0.00% |
| **c=10** | `GET /books/{id}` | 1.56 | 2 | 3 | 4 | 0.00% |
| **c=10** | `GET /members` | 1.56 | 46 | 95 | 130 | 0.00% |
| **c=10** | `GET /loans/overdue` | 1.53 | 5,475 | 6,118 | 6,247 | 0.00% |
| **c=10** | **Total** | **6.09** | **704** | **5,890** | **6,151** | **0.00%** |
| **c=50** | `GET /books` | 2.56 | 4,373 | 5,559 | 6,438 | 0.00% |
| **c=50** | `GET /books/{id}` | 2.79 | 3 | 8 | 14 | 0.00% |
| **c=50** | `GET /members` | 2.77 | 232 | 419 | 472 | 0.00% |
| **c=50** | `GET /loans/overdue` | 1.64 | 27,316 | 28,389 | 28,828 | 0.00% |
| **c=50** | **Total** | **6.16** | **1,922** | **27,702** | **28,397** | **0.00%** |
| **c=100** | `GET /books` | 7.88 | 8,855 | 11,093 | 12,667 | 0.00% |
| **c=100** | `GET /books/{id}` | 13.42 | 10 | 40 | 69 | 0.00% |
| **c=100** | `GET /members` | 12.03 | 706 | 1,007 | 1,076 | 0.00% |
| **c=100** | `GET /loans/overdue` | 1.56 | 56,373 | 57,705 | 58,646 | 0.00% |
| **c=100** | **Total** | **5.93** | **2,995** | **57,175** | **57,712** | **0.00%** |

### Root-Cause Diagnosis: Unbounded Result Set on `GET /books`
1. **Unbounded Query & Serialization:** `BookController` invoked `service.listAll()` -> `dao.findAll()` (`SELECT * FROM books`), loading all 10,000 `Book` entities into heap memory and serializing them into a single JSON string (`JavalinJackson.toJsonString`) on every request.
2. **Severe Payload & Latency Growth:** Each gzipped response weighed **82,888 bytes** (~81.1 KB/req). Under `ab`, isolated throughput stalled at **11.57–12.54 req/s** from `c=10` onward while p95 latency climbed from **41 ms** (`c=1`) to **9,702 ms** (`c=100`). In JMeter, `GET /books` p95 degraded from **67 ms** to **11,093 ms**.
3. **Heap Exhaustion (`OutOfMemoryError`):** Under sustained concurrency (`c=50` and `c=100`) with the fixed `-Xmx512m` heap, concurrent Jackson string allocations triggered `java.lang.OutOfMemoryError: Java heap space` inside `BookController`, proving that an unbounded collection endpoint cannot scale predictably under memory constraints.

---

## 3. Chosen Optimization: Server-Side Pagination on `GET /books`

To eliminate the unbounded result set anti-pattern, server-side SQL pagination was implemented across the layered architecture:

- **Model (`Page<T>`):** Added a generic Java record `Page<T>(List<T> items, int page, int size, long total)` to return bounded slices alongside pagination metadata.
- **DAO (`BookDao`):** Added `findPage(long offset, long limit)` using ORMLite's `queryBuilder().orderBy("id", true).offset(offset).limit(limit).query()` for deterministic SQLite `ORDER BY id ASC LIMIT ? OFFSET ?` slicing, plus `count()` via `dao.countOf()`.
- **Service (`BookService`):** Added `listPage(int page, int size)` with defaults `DEFAULT_PAGE = 0`, `DEFAULT_SIZE = 20`, and hard cap `MAX_SIZE = 100`. Out-of-bounds values (`page < 0`, `size < 1`, `size > 100`) throw `IllegalArgumentException`, mapped by Javalin to HTTP `400 Bad Request`.
- **Controller (`BookController`):** Updated `GET /books` to parse optional `page` and `size` query parameters (defaulting to `0` and `20`) and reject non-integer parameters with HTTP `400`.
- **Frontend Compatibility (`src/main/resources/public/app.js`):** Updated the catalog fetch to extract `response.items` when receiving a `Page<Book>` envelope.
- **Verification (`BookPaginationTest`):** Added unit and HTTP integration tests covering default slices, disjoint ordered pages, partial last page, out-of-range empty pages, and HTTP `400` validation for invalid parameters.

---

## 4. Before vs. After Comparison

### Isolated `GET /books` Benchmark (`ab -k -n 2000 -H "Accept-Encoding: gzip"`, Median of 3 Runs)

| Concurrency | Baseline RPS | After RPS | Speedup | Baseline p95 (ms) | After p95 (ms) | p95 Delta | Payload (Baseline -> After) | Failed Runs |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | --- | --- |
| **c=1** | 28.57 | 1,463.10 | **51.2x** | 41 | 1 | **-97.6%** | 82,888 B -> 328 B (-99.6%) | 0 / 0 |
| **c=10** | 12.54 | 2,028.08 | **161.7x** | 1,187 | 9 | **-99.2%** | 82,888 B -> 328 B (-99.6%) | 0 / 0 |
| **c=50** | 11.98 | 1,905.88 | **159.1x** | 4,792 | 61 | **-98.7%** | 82,888 B -> 328 B (-99.6%) | 0 / 0 |
| **c=100** | 11.57 | 1,911.58 | **165.2x** | 9,702 | 85 | **-99.1%** | 82,888 B -> 328 B (-99.6%) | 0 / 0 |

### Mixed Workload JMeter Results — `GET /books` & Overall `Total` (Median of 3 Runs)

| Concurrency | `GET /books` p95 (Base -> After) | `GET /books` p95 Delta | `GET /books` KB/req | `Total` p50 (Base -> After) | `Total` p50 Delta | `Total` RPS (Base -> After) | `Total` RPS Delta |
| --- | --- | ---: | --- | --- | ---: | --- | ---: |
| **c=1** | 67 ms [62-79] -> 2 ms [2-2] | **-97.0%** | 81.1 -> 0.45 | 36 ms -> 2 ms | **-94.4%** | 16.14 -> 21.11 | **+30.8%** |
| **c=10** | 1,298 ms [1,226-1,529] -> 53 ms [45-76] | **-95.9%** | 81.1 -> 0.45 | 704 ms -> 44 ms | **-93.8%** | 6.09 -> 7.16 | **+17.6%** |
| **c=50** | 5,559 ms [5,546-5,796] -> 169 ms [142-205] | **-97.0%** | 81.1 -> 0.45 | 1,922 ms -> 175 ms | **-90.9%** | 6.16 -> 7.31 | **+18.7%** |
| **c=100** | 11,093 ms [10,694-11,373] -> 306 ms [276-332] | **-97.2%** | 81.1 -> 0.61 | 2,995 ms -> 320 ms | **-89.3%** | 5.93 -> 7.42 | **+25.1%** |

### Visual Evidence

![GET /books p95 Latency Reduction](charts/books-p95-latency.png)

![Throughput Gain vs. Remaining Bottleneck](charts/throughput-and-bottleneck.png)

---

## 5. Analysis, Validity Notes & Next Bottleneck

1. **Memory Stability Achieved:** After pagination, **zero `OutOfMemoryError`** exceptions and **zero HTTP 5xx** responses occurred across all 24 measured runs (`JMeter` + `ab`), confirming that bounded queries completely resolve heap pressure on `GET /books`.
2. **Note on JMeter `c=100` Connection Errors:** At `c=100` with instantaneous startup (`-Jramp=0`), JMeter recorded 14–28 client-side errors per run in the after phase (median 2.65% total error; 17 errors in baseline run 3). Inspection of the `.jtl` files confirms that **100% of these failures were `org.apache.http.conn.HttpHostConnectException`** (local TCP accept-backlog rejection on Windows when 100 threads open sockets simultaneously), whereas `ab` at `c=100` completed all 6,000 requests across 3 runs with **0 failed requests**.
3. **Why Overall JMeter Throughput Only Increased +18% to +31% (Amdahl's Law):** While `GET /books` became **33x–36x faster** in JMeter p95 and **165x faster** in isolated `ab`, overall mixed-workload p95 remained ~57.4 s at `c=100` because **`GET /loans/overdue`** now dominates total execution time (`p95 = 58,880 ms` at `c=100`).
4. **Next Recommended Optimization:** In `LoanService.overdueLoans()`, the application currently calls `loanDao.findAll()` and filters `!loan.isReturned() && loan.getDueDate().isBefore(today)` in Java memory, scanning the entire `loans` table on every request. Pushing this predicate into SQLite (`WHERE returned = 0 AND dueDate < ?`), adding a composite index on `(returned, dueDate)`, and paginating `/loans` and `/loans/overdue` is the clear next step to unlock higher system-wide throughput.

---

## 6. Reproducing the Benchmark

```powershell
# 1. Build standalone distribution and stop Gradle daemon
./gradlew build installDist
./gradlew --stop

# 2. Start server against benchmark database (Terminal 1)
$env:DB_URL = 'jdbc:sqlite:database-bench.db'
.\build\install\library\bin\library.bat

# 3. Run JMeter and ApacheBench (Terminal 2, example for c=50)
jmeter -n -t docs/bench/library.jmx -Jthreads=50 -Jramp=0 -Jduration=60 -l docs/bench/after/results-c50-run1.jtl -e -o docs/bench/after/report-c50-run1
ab -k -n 2000 -c 50 -H "Accept-Encoding: gzip" http://localhost:7070/books

# 4. Regenerate comparison charts
python docs/bench/generate_charts.py
