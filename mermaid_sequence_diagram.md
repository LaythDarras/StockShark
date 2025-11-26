sequenceDiagram
    participant U as L'utilisateur
    participant F as Le frontend React
    participant A as L'API backend
    participant DB as La base de données PostgreSQL

    U->>F: Soumettre une nouvelle transaction (POST /api/stock/transactions)
    F->>A: Requête POST avec les données de la transaction
    A->>DB: Insérer la transaction dans la table "transactions"
    DB-->>A: Confirmation d'insertion
    A-->>F: Réponse 201 Created avec la transaction créée
    F-->>U: Afficher confirmation de la transaction ajoutée

    U->>F: Demander l'historique des transactions (GET /api/stock/transactions)
    F->>A: Requête GET avec paramètres de pagination et filtres
    A->>DB: Requête SELECT sur la table "transactions"
    DB-->>A: Résultat des transactions
    A-->>F: Réponse JSON avec la liste des transactions
    F-->>U: Afficher la liste des transactions
