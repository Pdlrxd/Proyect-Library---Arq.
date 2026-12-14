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
