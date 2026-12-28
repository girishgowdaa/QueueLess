
from flask import Flask, request, jsonify
import joblib
import pandas as pd

app = Flask(__name__)

model = joblib.load("queue_wait_model.pkl")


@app.route("/predict", methods=["POST"])
def predict_waiting_time():

    try:
        data = request.get_json()

        people_ahead = int(data["people_ahead"])
        service_duration = int(data["service_duration"])
        busy_level = int(data["busy_level"])

        if people_ahead < 0 or service_duration <= 0:
            return jsonify({"error": "Invalid input values"}), 400

        if busy_level not in [1, 2, 3]:
            return jsonify({"error": "Busy level must be 1, 2, or 3"}), 400

        input_data = pd.DataFrame([{
            "people_ahead": people_ahead,
            "service_duration": service_duration,
            "busy_level": busy_level
        }])

        prediction = float(model.predict(input_data)[0])

        # Apply a minimum estimate for the first customer.
        if people_ahead == 0:
            prediction = max(prediction, service_duration * 0.15)

        prediction = max(1, round(prediction))

        return jsonify({
            "predicted_wait_minutes": prediction,
            "message": "Waiting time predicted successfully"
        })

    except (KeyError, TypeError, ValueError):
        return jsonify({
            "error": "Please provide valid prediction inputs"
        }), 400


if __name__ == "__main__":
    app.run(host="127.0.0.1", port=5000, debug=False)
