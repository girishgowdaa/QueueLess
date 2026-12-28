
import pandas as pd
import numpy as np
import joblib

from sklearn.ensemble import RandomForestRegressor
from sklearn.model_selection import train_test_split
from sklearn.metrics import mean_absolute_error, r2_score

# Generate sample training data for QueueLess
np.random.seed(42)

records = []

for _ in range(3000):

    people_ahead = np.random.randint(0, 31)
    service_duration = np.random.randint(5, 31)
    busy_level = np.random.randint(1, 4)

    # Estimate waiting time using queue conditions
    busy_factor = {
        1: 1.0,
        2: 1.2,
        3: 1.5
    }[busy_level]

    actual_wait = (
        people_ahead * service_duration * busy_factor
    )

    # Add variation to simulate real queue conditions
    actual_wait += np.random.normal(0, 5)

    actual_wait = max(0, actual_wait)

    records.append([
        people_ahead,
        service_duration,
        busy_level,
        actual_wait
    ])

# Create dataset
df = pd.DataFrame(
    records,
    columns=[
        "people_ahead",
        "service_duration",
        "busy_level",
        "actual_wait"
    ]
)

# Separate input and output
X = df[
    ["people_ahead", "service_duration", "busy_level"]
]

y = df["actual_wait"]

# Split training and testing data
X_train, X_test, y_train, y_test = train_test_split(
    X,
    y,
    test_size=0.2,
    random_state=42
)

# Create Random Forest model
model = RandomForestRegressor(
    n_estimators=200,
    max_depth=15,
    random_state=42
)

# Train model
model.fit(X_train, y_train)

# Evaluate model
predictions = model.predict(X_test)

mae = mean_absolute_error(y_test, predictions)
r2 = r2_score(y_test, predictions)

print("QueueLess AI Model Training Completed!")
print("---------------------------------------")
print("Training records:", len(X_train))
print("Testing records:", len(X_test))
print("Mean Absolute Error:", round(mae, 2), "minutes")
print("R2 Score:", round(r2, 3))

# Save model
joblib.dump(model, "queue_wait_model.pkl")

print("---------------------------------------")
print("Model saved successfully!")
