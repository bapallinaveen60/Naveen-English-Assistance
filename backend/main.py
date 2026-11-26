import os
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field
from openai import OpenAI

app = FastAPI(title="Naveen's English Assistant API")

class CorrectionRequest(BaseModel):
    text: str = Field(min_length=1, max_length=8000)
    style: str = Field(default="natural", max_length=40)

class CorrectionResponse(BaseModel):
    corrected: str

@app.get("/health")
def health():
    return {"status": "ok"}

@app.post("/correct", response_model=CorrectionResponse)
def correct(req: CorrectionRequest):
    endpoint = os.getenv("MODEL_BASE_URL", "").strip()
    key = os.getenv("MODEL_API_KEY", "").strip()
    model = os.getenv("MODEL_NAME", "").strip()
    if not endpoint or not key or not model:
        raise HTTPException(503, "Configure MODEL_BASE_URL, MODEL_API_KEY, and MODEL_NAME on the server")
    try:
        client = OpenAI(base_url=endpoint, api_key=key, timeout=35.0)
        result = client.chat.completions.create(
            model=model,
            temperature=0.2,
            messages=[
                {"role": "system", "content": "Correct the user's English grammar and phrasing. Preserve meaning, names, facts, and approximate tone. Use simple, natural, concise Indian professional English unless the input clearly calls for another tone. Return only the corrected text, with no explanation or quotation marks."},
                {"role": "user", "content": f"Style: {req.style}\n\nText to correct:\n{req.text}"},
            ],
        )
        corrected = (result.choices[0].message.content or "").strip()
        if not corrected:
            raise ValueError("Empty model response")
        return CorrectionResponse(corrected=corrected)
    except Exception as exc:
        raise HTTPException(502, "Model request failed") from exc
