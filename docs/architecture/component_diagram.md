graph TB
    subgraph "Presentation Layer"
        CLI[CLI Interface]
        Controllers[Controllers]
        Validators[Input Validators]
    end
    
    subgraph "Application Layer"
        UseCases[Use Cases]
        Services[Application Services]
        Commands[Command Handlers]
        Factories[Component Factories]
    end
    
    subgraph "Domain Layer"
        Entities[Domain Entities]
        ValueObjects[Value Objects]
        Interfaces[Repository Interfaces]
        DomainServices[Domain Services]
    end
    
    subgraph "Infrastructure Layer"
        Repositories[Repository Implementations]
        Database[(MySQL Database)]
        PDF[PDF Generator]
        Config[Configuration]
    end
    
    CLI --> Controllers
    Controllers --> UseCases
    UseCases --> Services
    Services --> Entities
    Services --> Interfaces
    Interfaces --> Repositories
    Repositories --> Database
    Services --> PDF
    Factories --> Services
    Commands --> Services