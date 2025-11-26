import sqlite3

# Connect to the database
conn = sqlite3.connect('path_to_your_database.db')  # Update with actual database path
cursor = conn.cursor()

# Create the products table
create_table_query = """
CREATE TABLE IF NOT EXISTS products (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    description TEXT,
    price DECIMAL(10, 2) NOT NULL,
    currentStock INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
"""

# Execute the query
cursor.execute(create_table_query)
conn.commit()

# Close the connection
conn.close()
print("Products table created successfully.")
