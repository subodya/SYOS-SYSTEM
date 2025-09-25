graph TD
    subgraph "Creation Patterns"
        Factory[Factory Pattern]
        Builder[Builder Pattern]
        Singleton[Singleton Pattern]
    end
    
    subgraph "Structural Patterns"
        Adapter[Adapter Pattern]
        Decorator[Decorator Pattern]
    end
    
    subgraph "Behavioral Patterns"
        Strategy[Strategy Pattern]
        Observer[Observer Pattern]
        Template[Template Method]
        Command[Command Pattern]
        Chain[Chain of Responsibility]
        Repository[Repository Pattern]
    end
    
    Factory --> Repository
    Factory --> Strategy
    Strategy --> Template
    Template --> Command
    Builder --> Decorator
    Observer --> Command
    Chain --> Repository
    Adapter --> Repository
    Singleton --> Repository