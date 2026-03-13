FROM python:3.11-slim

WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

# FastAPI 등을 uvicorn으로 띄운다고 가정 (app/main.py 기준)
CMD ["uvicorn", "app.main:app", "--host", "0.0.0.0", "--port", "8000"]
