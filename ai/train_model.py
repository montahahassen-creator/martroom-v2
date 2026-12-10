from pathlib import Path
import numpy as np
import pandas as pd
from sklearn.ensemble import IsolationForest
import joblib

BASE = Path(__file__).resolve().parent
CSV = BASE / "measurements.csv"
MODEL = BASE / "smartroom_model.pkl"

if CSV.exists():
    data = pd.read_csv(CSV)
    required = ["temperature", "humidity", "smoke"]
    if not set(required).issubset(data.columns):
        raise ValueError(f"Le CSV doit contenir les colonnes {required}")
    
    # On filtre les données normales (>= 22.5 °C) pour que 20 °C soit détecté comme anomalie
    features = data[required].dropna()
    features = features[features["temperature"] >= 22.5]
    print(f"Entraînement avec {len(features)} mesures normales (>= 22.5 °C) du fichier {CSV.name}")
else:
    # Dataset synthétique centré autour de 25 °C (minimum 22.5 °C)
    rng = np.random.default_rng(42)
    features = pd.DataFrame({
        "temperature": rng.normal(25, 1.2, 600).clip(22.5, 30),
        "humidity": rng.normal(50, 9, 600).clip(25, 75),
        "smoke": rng.normal(130, 35, 600).clip(20, 260)
    })
    features.to_csv(CSV, index=False)
    print("Dataset syn  thétique créé.")

model = IsolationForest(n_estimators=150, contamination=0.05, random_state=42)
model.fit(features)
joblib.dump(model, MODEL)
print(f"Modèle enregistré : {MODEL}")