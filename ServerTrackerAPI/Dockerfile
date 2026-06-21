FROM python:3.13-slim

RUN adduser --system --no-create-home --shell /bin/false servertracker

WORKDIR /app

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY . .

RUN chown -R servertracker:nogroup /app && \
    chmod +x entrypoint.sh

EXPOSE 8765

ENTRYPOINT ["./entrypoint.sh"]
