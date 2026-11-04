#!/usr/bin/env bash
set -euo pipefail

BOOTSTRAP_SERVER="${KAFKA_BOOTSTRAP_SERVER:-kafka:9093}"

create_topic() {
  local name="$1"
  local partitions="$2"
  local cleanup_policy="$3"

  kafka-topics.sh \
	--bootstrap-server "${BOOTSTRAP_SERVER}" \
	--create \
	--if-not-exists \
	--topic "${name}" \
	--partitions "${partitions}" \
	--replication-factor 1 \
	--config "cleanup.policy=${cleanup_policy}"
}

echo "Creating Petclinic Kafka topics on ${BOOTSTRAP_SERVER}..."
create_topic "petclinic.vet.events" 3 "compact"
create_topic "petclinic.vet.events.dlt" 3 "delete"
create_topic "petclinic.visit.commands" 8 "delete"
create_topic "petclinic.visit.commands.dlt" 8 "delete"
create_topic "petclinic.visit.events" 8 "delete"
create_topic "petclinic.visit.events.dlt" 8 "delete"
echo "Kafka topics are ready."

