FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
RUN useradd --uid 10001 --create-home app && mkdir data && chown app data
COPY --chown=app:app . .
USER app
ENV DATABASE_URL=sqlite:////app/data/db.sqlite
EXPOSE 5000
CMD ["sh", "-c", "python data.py && exec gunicorn --bind 0.0.0.0:5000 app:app"]
