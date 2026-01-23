FROM python:3.9-slim

WORKDIR /app

COPY ./file_pipeline/requirements.txt /app/requirements.txt
RUN pip install --no-cache-dir -r requirements.txt

COPY . /app

ENV PYTHONPATH /app
