@echo off
cd /d "%~dp0..\ai"
call .venv\Scripts\activate
if not exist smartroom_model.pkl python train_model.py
uvicorn ai_api:app --host 127.0.0.1 --port 8001
