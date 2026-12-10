from contextlib import asynccontextmanager
from pathlib import Path
import joblib
import pandas as pd
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

MODEL_PATH = Path(__file__).resolve().parent / "smartroom_model.pkl"
model = None


@asynccontextmanager
async def lifespan(app: FastAPI):
    global model
    if MODEL_PATH.exists():
        model = joblib.load(MODEL_PATH)
    yield


app = FastAPI(title="SmartRoom AI Service", version="2.0.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=[
        "http://localhost:5500",
        "http://127.0.0.1:5500",
        "http://localhost:5501",
        "http://127.0.0.1:5501",
        "http://localhost:4200",
    ],
    allow_methods=["GET", "POST", "OPTIONS"],
    allow_headers=["*"],
)


class MeasurementInput(BaseModel):
    temperature: float = Field(ge=-20, le=100)
    humidity: float = Field(ge=0, le=100)
    smoke: int = Field(ge=0, le=1023)


@app.get("/health")
def health():
    return {"status": "ok", "model_loaded": model is not None}


@app.post("/predict")
def predict(data: MeasurementInput):
    if model is None:
        raise HTTPException(status_code=503, detail="Modèle absent. Lancez python train_model.py")
    row = pd.DataFrame([{
        "temperature": data.temperature,
        "humidity": data.humidity,
        "smoke": data.smoke,
    }])
    prediction = int(model.predict(row)[0])
    score = float(model.decision_function(row)[0])
    anomaly = prediction == -1
    return {
        "anomaly": anomaly,
        "status": "ANOMALY" if anomaly else "NORMAL",
        "score": round(score, 5),
        "algorithm": "IsolationForest",
    }
