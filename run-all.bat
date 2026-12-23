echo Start Docker containers with Ollama and service

docker compose -f docker-compose.yml -f docker-compose-prod.yml up --build
