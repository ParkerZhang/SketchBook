# Summary

## Running the 3-level PKI client

```bash
# Terminal 1 — start MQ server
scripts/run.sh mq-server

# Terminal 2 — run the new 3-level client
scripts/run.sh mq-client-3level
```

Chain: `newclient` → `MQ Intermediate CA` → `New PoC CA` (length 3).

## Running the SingleJKSClient (MQ + Kafka, one JKS)

```bash
# Terminal 1
scripts/run.sh mq-server

# Terminal 2
scripts/run.sh kafka-server

# Terminal 3
scripts/run.sh single-jks-client combined.jks
```

`combined.jks` merges `client.jks` (MQ) and `kafka-client.jks` (Kafka) into one file with 4 entries: `mq-ca`, `client`, `kafka-ca`, `kafkaclient`. `SunX509KeyManagerImpl` auto-selects the right alias per connection by matching each leaf cert's **issuer DN** against the `certificate_authorities` list in each server's `CertificateRequest`.

## Adding a new client with an intermediate CA

### 1. Where to add trust

| JKS | Add these as trusted certs | Reason |
|-----|---------------------------|--------|
| **Server's truststore** (`server.jks`) | intermediate CA + root CA | Server must recognize the signing chain so its `CertificateRequest` lists the intermediate's DN (for `SunX509KeyManagerImpl` alias selection on client side) |
| **Client's truststore** (`newclient.jks`) | server's CA (the original `CN=PoC CA`) | Client must trust the entity that signed the server's cert to validate the server during handshake |

### 2. Client JKS contents

A private key entry with chain length 3 (`leaf → intermediate → root`) plus the server's CA as a trusted cert entry.

### 3. Key property: no server code change

If the server already has `needClientAuth=true` on the connector (MQ does), adding the intermediate and root to its truststore is the **only** server-side change — no code or config reload needed beyond restart.

### 4. KeyManager alias selection

The server's `CertificateRequest` lists all trusted CA DNs. `SunX509KeyManagerImpl` on the client matches the **leaf cert's issuer DN** (the intermediate's DN) against that list. If the intermediate is not in the server's truststore, its DN won't appear, and the alias won't be selected.
