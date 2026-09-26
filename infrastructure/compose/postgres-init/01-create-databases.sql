-- Runs ONLY on first startup of an empty data volume (docker-entrypoint-initdb.d).
-- Re-run it with: docker compose -f docker-compose-app.yml down -v && ... up
--
-- `petclinic` itself is already created by POSTGRES_DB; this adds the second database
-- so each service keeps its own Flyway schema history. Owner defaults to POSTGRES_USER.
CREATE DATABASE "petclinic-vet";
CREATE DATABASE "petclinic-visit";
