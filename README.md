# Cart DB Starter (Postgres + Adminer)

Minimalny pakiet do odpalenia bazy dla warsztatu o agregatach/DDD.

## Co w środku
- `docker-compose.yml` – Postgres 16 + Adminer
- `.env` – zmienne środowiskowe (login/hasło/baza)
- `db/init/schema.sql` – definicje tabel `cart`, `cart_item`
- `db/init/seed.sql` – przykładowe dane (1 koszyk, 2 pozycje)

## Szybki start
```bash
docker compose up -d
# sprawdź zdrowie
docker compose ps
# Adminer: http://localhost:8080  (System: PostgreSQL, Server: postgres, User: user, Password: pass, DB: carts)
```

> Uwaga: pliki w `db/init/` są wykonywane automatycznie tylko przy **pierwszym** starcie (gdy volume jest puste). 
> Aby zainicjalizować ponownie, usuń volume: `docker compose down -v` i uruchom ponownie.

## Connection string
- Lokalnie (host): `postgresql://user:pass@localhost:5432/carts`
- W sieci compose (np. z kontenera appki): `postgresql://user:pass@postgres:5432/carts`
