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

