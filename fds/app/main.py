from fastapi import FastAPI
from pydantic import BaseModel

app = FastAPI()

class Item(BaseModel):
    id: int
    name: str

@app.get("/", tags=["root"])
async def read_root():
    return {"message": "FastAPI is running"}

@app.post("/items/", response_model=Item)
async def create_item(item: Item):
    return item
