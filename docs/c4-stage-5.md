# C4 Architecture Diagrams - Stage 5

## A1: Level 1, Context

```plantuml
@startuml
!include <C4/C4_Context>

title System Context Diagram (C4 Level 1) - Library System

Person(librarian, "Librarian", "Manages the book catalog, members, loans, and reservations.")
Person(operator, "Operator", "Queries registered library members from a terminal.")

System(library, "Library System", "Manages books, members, loans, overdue fees, and reservations.")

Rel(librarian, library, "Manages books, members, loans, and reservations")
Rel(operator, library, "Lists and looks up members")

SHOW_LEGEND()
@enduml
```

The Library System uses no external backend systems; the browser only loads Bulma and Font Awesome stylesheets from public CDNs.

`MemberClientApp` is part of the library system, not a person or separate system, because it lives in the same codebase and shares the domain `Member` model and `member.proto` contract.

SQLite is part of the library system, not an external system, because it runs as an embedded database file owned exclusively by the application rather than an independent shared service.

## A2: Level 2, Container

```plantuml
@startuml
!include <C4/C4_Container>

title Container Diagram (C4 Level 2) - Library System

Person(librarian, "Librarian", "Manages the book catalog, members, loans, and reservations.")
Person(operator, "Operator", "Queries registered library members from a terminal.")

System_Boundary(library_sys, "Library System") {
    Container(browser_ui, "Browser UI", "HTML5, Bulma CSS, Vanilla JS", "Single-page web interface served from classpath /public (index.html, app.js).")

    Container_Boundary(jvm_app, "Library JVM Process (App.java)") {
        Container(rest_server, "Javalin REST & Static Server", "Java 21, Javalin 7 (Jetty 12)", "Serves static browser files from /public and exposes REST API endpoints.")
        Container(grpc_server, "Member gRPC Server", "Java 21, gRPC / Netty", "Exposes MemberService RPCs sharing MemberService in the same JVM.")
    }

    ContainerDb(sqlite_db, "SQLite Database", "SQLite, JDBC / ORMLite", "Stores books, members, loans, and reservations in a single database file.")
    Container(cli_client, "Member CLI Client", "Java 21, gRPC Client (MemberClientApp)", "Command-line client that lists all members and fetches members by ID.")
}

Rel(librarian, browser_ui, "Uses library interface", "Browser UI")
Rel(operator, cli_client, "Runs client with optional member IDs", "CLI")
Rel(browser_ui, rest_server, "Loads static files (index.html, app.js)", "HTTP, port 7070")
Rel(browser_ui, rest_server, "Calls REST API endpoints", "HTTP and JSON, port 7070")
Rel(cli_client, grpc_server, "Calls ListMembers and GetMember", "gRPC and protobuf, port 50051")
Rel(rest_server, sqlite_db, "Reads and writes library records", "JDBC / SQLite")
Rel(grpc_server, sqlite_db, "Reads and writes member records", "JDBC / SQLite")

SHOW_LEGEND()
@enduml
```

Sharing one JVM and database removes network overhead between `MemberGrpcService` and `MemberService` and keeps deployment simple with one artifact. The cost is tight failure and scaling coupling: a crash or out-of-memory error in REST also stops gRPC, and neither server can scale independently.

| C4 container | Compose service |
| --- | --- |
| Browser UI | None (runs in host browser) |
| Javalin REST & Static Server | `library` |
| Member gRPC Server | `library` |
| SQLite Database | `library-data` (named volume) |
| Member CLI Client | `member-client` (profile `tools`) |

## A3: Level 3, Component

```plantuml
@startuml
!include <C4/C4_Component>

title Component Diagram (C4 Level 3) - Library JVM Application

Container(browser_ui, "Browser UI", "HTML5, Bulma CSS, Vanilla JS", "Single-page web interface.")
Container(cli_client, "Member CLI Client", "Java 21, gRPC Client", "Command-line gRPC client (MemberClientApp).")

Container_Boundary(library_app, "Library JVM Application (App.java)") {
    Component(book_ctrl, "BookController", "Javalin handler", "Handles REST routes for paginated book listing, lookup, and creation.")
    Component(member_ctrl, "MemberController", "Javalin handler", "Handles REST routes for listing and registering members.")
    Component(loan_ctrl, "LoanController", "Javalin handler", "Handles REST routes for checkout, return, and overdue loans.")
    Component(res_ctrl, "ReservationController", "Javalin handler", "Handles REST routes for creating, listing, and fulfilling reservations.")
    Component(member_grpc, "MemberGrpcService", "gRPC adapter", "Translates MemberService protobuf RPCs and maps domain errors to gRPC status.")

    Component(book_svc, "BookService", "Java service", "Manages book catalog, pagination validation, and available copy counts.")
    Component(member_svc, "MemberService", "Java service", "Manages member registration, listing, lookup, and name search.")
    Component(loan_svc, "LoanService", "Java service", "Handles book checkouts, returns, and overdue fee calculation.")
    Component(res_svc, "ReservationService", "Java service", "Handles book reservations and converts them into loans on fulfill.")
    Component(loan_policy, "LoanPolicy", "Domain policy", "Defines the 21-day loan period and 1.0 daily overdue fee rules.")

    Component(book_dao, "BookDao", "ORMLite DAO", "Persists books and executes SQL LIMIT/OFFSET pagination queries.")
    Component(member_dao, "MemberDao", "ORMLite DAO", "Persists members and queries case-insensitive name matches.")
    Component(loan_dao, "LoanDao", "ORMLite DAO", "Persists loans and manages database transactions.")
    Component(res_dao, "ReservationDao", "ORMLite DAO", "Persists reservations and manages database transactions.")
    Component(database, "Database", "ORMLite / JDBC", "Opens JdbcConnectionSource, creates tables, and seeds initial data.")
}

ContainerDb(sqlite_db, "SQLite Database", "SQLite", "Stores books, members, loans, and reservations.")

Rel(browser_ui, book_ctrl, "Calls /books endpoints", "HTTP and JSON, port 7070")
Rel(browser_ui, member_ctrl, "Calls /members endpoints", "HTTP and JSON, port 7070")
Rel(browser_ui, loan_ctrl, "Calls /loans endpoints", "HTTP and JSON, port 7070")
Rel(browser_ui, res_ctrl, "Calls /reservations endpoints", "HTTP and JSON, port 7070")
Rel(cli_client, member_grpc, "Calls MemberService RPCs", "gRPC and protobuf, port 50051")

Rel(book_ctrl, book_svc, "Delegates book operations", "Java method call")
Rel(member_ctrl, member_svc, "Delegates member operations", "Java method call")
Rel(member_grpc, member_svc, "Delegates member RPCs", "Java method call")
Rel(loan_ctrl, loan_svc, "Delegates loan operations", "Java method call")
Rel(res_ctrl, res_svc, "Delegates reservation operations", "Java method call")

Rel(book_svc, book_dao, "Reads and writes books", "Java method call")
Rel(member_svc, member_dao, "Reads and writes members", "Java method call")
Rel(loan_svc, loan_dao, "Reads and writes loans", "Java method call")
Rel(loan_svc, member_dao, "Looks up member directly", "Java method call")
Rel(loan_svc, book_svc, "Borrows and returns book copies", "Java method call")
Rel(loan_svc, loan_policy, "Computes due dates and fees", "Static method call")
Rel(res_svc, res_dao, "Reads and writes reservations", "Java method call")
Rel(res_svc, member_dao, "Looks up member directly", "Java method call")
Rel(res_svc, loan_dao, "Creates loan on fulfill", "Java method call")
Rel(res_svc, book_svc, "Checks and borrows book copy", "Java method call")
Rel(res_svc, loan_policy, "Computes due date on fulfill", "Static method call")

Rel(book_dao, database, "Uses ConnectionSource", "ORMLite / JDBC")
Rel(member_dao, database, "Uses ConnectionSource", "ORMLite / JDBC")
Rel(loan_dao, database, "Uses ConnectionSource", "ORMLite / JDBC")
Rel(res_dao, database, "Uses ConnectionSource", "ORMLite / JDBC")
Rel(database, sqlite_db, "Executes SQL statements", "JDBC / SQLite")

SHOW_LEGEND()
@enduml
```

The most coupled component is `ReservationService`, with 6 arrows in total: 1 incoming (`ReservationController`) and 5 outgoing (`ReservationDao`, `MemberDao`, `LoanDao`, `BookService`, and `LoanPolicy`).

The two services that read data from another module directly are `LoanService` and `ReservationService`. Both call `MemberDao` directly to look up members instead of going through `MemberService` (and `ReservationService` also writes loans directly via `LoanDao`).


