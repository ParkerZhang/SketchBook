# Command Walkthrough — Four Clients from Simple to Complex

## Prerequisites

```bash
cd /home/src/SketchBook/anatomy/jks

# Build once (all clients and servers share the same classes)
./mvnw compile -q
```

---

## Step 0: Start both servers (required for all clients)

### Option A — Two terminals (simplest)

Open two terminals and run:

```bash
# Terminal 1 — MQ Server (port 61617)
scripts/run.sh mq-server

# Terminal 2 — Kafka Server (port 9092)
scripts/run.sh kafka-server
```

### Option B — tmux (recommended)

```bash
# Start servers in background
tmux new-session -d -s mq 'scripts/run.sh mq-server'
tmux new-session -d -s kafka 'scripts/run.sh kafka-server'

# Poll until both are listening
for i in $(seq 1 30); do sleep 1
  mq=$(ss -tlnp 2>/dev/null | grep -c "61617" || true)
  kf=$(ss -tlnp 2>/dev/null | grep -c "9092" || true)
  [ "$mq" -gt 0 ] && [ "$kf" -gt 0 ] && echo "ready" && break
done

# To attach (see output): tmux attach -t mq
# To detach:              Ctrl+B then d
# To check logs:          tmux capture-pane -t mq -p | tail -20
# To stop:                tmux kill-session -t mq && tmux kill-session -t kafka
```

Each server uses its own JKS:
- MQ server → `server.jks` (contains `ca` trusted cert + `server` private key)
- Kafka server → `kafka-server.jks` (contains `ca` trusted cert + `kafkaserver` private key)

Wait for both to print "started" (or the tmux poll loop to print "ready") before running clients.

---

## Client 1: MQClient — simplest, one protocol, one JKS

**File:** `src/main/java/mq/MQClient.java`  
**JKS:** `client.jks` (2 entries: `ca` trusted + `client` private key)  
**Target:** MQ only

```bash
scripts/run.sh mq-client
```

**How it works:**
- JVM system properties `javax.net.ssl.keyStore` and `javax.net.ssl.trustStore` point to `client.jks`
- ActiveMQ's `ActiveMQConnectionFactory` picks up the JVM default SSL context
- Certificates flow: `client` (private key) ↔ `ca` (trusted CA)
- Simple: one JVM flag, one connection, one JKS file

**Expected output:**
```
Connecting to: ssl://localhost:61617
Using JKS: /home/src/.../client.jks
Sent: Hello from JKS-authenticated client!
Received: Hello from JKS-authenticated client!
JKS authentication and messaging successful!
```

---

## Client 2: KafkaClient — different protocol, same pattern

**File:** `src/main/java/mq/KafkaClient.java`  
**JKS:** `kafka-client.jks` (2 entries: `ca` trusted + `kafkaclient` private key)  
**Target:** Kafka only

```bash
scripts/run.sh kafka-client
```

**How it works:**
- JVM system properties `javax.net.ssl.keyStore` and `javax.net.ssl.trustStore` point to `kafka-client.jks`
- Kafka uses its own SSL config properties (`ssl.keystore.location`, `ssl.truststore.location`, etc.)
- Same pattern as MQClient, but Kafka requires explicit SSL property setup
- Certificates flow: `kafkaclient` (private key) ↔ `ca` (trusted CA)

**Expected output:**
```
Connecting to: localhost:9092
Using JKS: /home/src/.../kafka-client.jks
Produced message to topic: test-topic
Consumed: Hello from JKS-authenticated Kafka client!
JKS authentication and messaging successful!
```

---

## Client 3: CombinedClient — two protocols, two separate JKS files

**File:** `src/main/java/mq/CombinedClient.java`  
**JKS:** `client.jks` for MQ + `kafka-client.jks` for Kafka (separate files)  
**Target:** MQ **and** Kafka in one process

```bash
scripts/run.sh combined-client
```

**How it works:**
- Programmatically loads **two separate JKS files** from disk
- MQ path: passes `loadKeyManagers("client.jks")` + `loadTrustManagers("client.jks")` to ActiveMQ's `SslContext.setCurrentSslContext()`
- Kafka path: passes `ssl.keystore.location=kafka-client.jks` via Kafka's SSL properties
- Each connection gets its own dedicated KeyManager/TrustManager pair
- Certificates flow:
  - MQ: `client` (key) ↔ `ca` (trust) from `client.jks`
  - Kafka: `kafkaclient` (key) ↔ `ca` (trust) from `kafka-client.jks`

**Why two JKS files?** ActiveMQ uses `SslContext` (thread-local) while Kafka uses its own SSL properties. They don't share a common keystore configuration mechanism, so the simplest approach is two separate files.

**Expected output:**
```
=== Connecting to MQ ===
Using JKS: /home/src/.../client.jks
MQ sent: Hello from CombinedClient (MQ)!
MQ received: Hello from CombinedClient (MQ)!

=== Connecting to Kafka ===
Using JKS: /home/src/.../kafka-client.jks
Kafka produced to: test-topic
Kafka consumed: Hello from CombinedClient (Kafka)!

Combined client: both MQ and Kafka authentication successful!
```

---

## Client 4: SingleJKSClient — two protocols, one JKS file (the goal)

**File:** `src/main/java/mq/SingleJKSClient.java`  
**JKS:** `combined.jks` (4 entries: `mq-ca` + `client` + `kafka-ca` + `kafkaclient`)  
**Target:** MQ **and** Kafka using a single keystore

```bash
scripts/run.sh single-jks-client combined.jks
```

**How it works:**
- Loads **one** JKS file (`combined.jks`) into a single `KeyStore` instance
- Creates one `KeyManagerFactory` and one `TrustManagerFactory` from that single keystore
- Same KeyManager/TrustManager pair is reused for **both** connections:
  - MQ: `SslContext.setCurrentSslContext(...)` with the shared managers
  - Kafka: `ssl.keystore.location=combined.jks` pointing to the same file on disk
- `SunX509KeyManagerImpl` selects the right certificate per connection:
  - **MQ**: `CertificateRequest` lists `CN=PoC CA` → selects `client` (issuer `CN=PoC CA`), skips `kafkaclient`
  - **Kafka**: `CertificateRequest` lists `CN=Kafka PoC CA` → selects `kafkaclient` (issuer `CN=Kafka PoC CA`), skips `client`

**The key insight:** Both connections use the same `combined.jks` on disk. For MQ, ActiveMQ's `SslContext` wraps the shared managers. For Kafka, the file path is passed via Kafka SSL properties (which reload it). The alias is selected by `SunX509KeyManagerImpl` matching issuer DN against each server's `certificate_authorities`.

**Expected output:**
```
=== Connecting to MQ using single JKS: /home/src/.../combined.jks ===
MQ sent: Hello from SingleJKSClient (MQ)!
MQ received: Hello from SingleJKSClient (MQ)!

=== Connecting to Kafka using single JKS: /home/src/.../combined.jks ===
Kafka produced to: test-topic
Kafka consumed: Hello from SingleJKSClient (Kafka)!

Single JKS client: both MQ and Kafka authentication successful!
```

---

## Summary table

| # | Client | JKS files | JKS entries | Connections | Keystore config method |
|---|--------|-----------|-------------|-------------|------------------------|
| 1 | `MQClient` | `client.jks` | 2 (`ca` + `client`) | MQ only | JVM system properties |
| 2 | `KafkaClient` | `kafka-client.jks` | 2 (`ca` + `kafkaclient`) | Kafka only | Kafka SSL properties |
| 3 | `CombinedClient` | `client.jks` + `kafka-client.jks` | 2 + 2 = 4 total | MQ + Kafka | Programmatic per-connection |
| 4 | `SingleJKSClient` | `combined.jks` | 4 (merged) | MQ + Kafka | Single file, shared managers |

## Architecture progression

```
Client 1:  MQClient        ── client.jks ──→ MQ
                                            
Client 2:  KafkaClient     ── kafka-client.jks ──→ Kafka
                                            
Client 3:  CombinedClient  ── client.jks ──→ MQ
                           ── kafka-client.jks ──→ Kafka
                                            
Client 4:  SingleJKSClient ── combined.jks ──→ MQ
                                             ──→ Kafka
                           (one file, auto-selects alias per server)
```

## Cleanup

```bash
# Stop servers (Ctrl+C in each terminal, or:)
kill $(ps aux | grep -E "MQServer|KafkaServer" | grep -v grep | awk '{print $2}')
```
