# TLS Handshake Reverse Engineering — SingleJKSClient → MQ + Kafka

> **Color legend:**
> - <span style="color: #2ecc71">🟢 green</span> = alias name in keystore
> - <span style="color: #3498db">🔵 blue</span> = server / entity name

---

## 1. All entries across all JKS files

### <span style="color: #3498db">MQ domain</span>

| File | <span style="color: #2ecc71">Alias</span> | Type | Owner | Issuer | SHA-256 |
|------|--------|------|-------|--------|---------|
| <span style="color: #3498db">server.jks</span> | <span style="color: #2ecc71">ca</span> | trustedCert | `CN=PoC CA,O=PoC,L=NY,C=US` | self | `E2:2E:3B:99:45:26:82:69...` |
| <span style="color: #3498db">server.jks</span> | <span style="color: #2ecc71">server</span> | PrivateKey | `CN=localhost,O=PoC,L=NY,C=US` | `CN=PoC CA` | `8D:A8:37:20:33:7C:B8:2E...` |
| <span style="color: #3498db">client.jks</span> | <span style="color: #2ecc71">ca</span> | trustedCert | `CN=PoC CA,O=PoC,L=NY,C=US` | self | `E2:2E:3B:99:45:26:82:69...` ← same as above |
| <span style="color: #3498db">client.jks</span> | <span style="color: #2ecc71">client</span> | PrivateKey | `CN=client,O=PoC,L=NY,C=US` | `CN=PoC CA` | `50:B6:5C:B7:12:E7:B1:67...` |

### <span style="color: #3498db">Kafka domain</span>

| File | <span style="color: #2ecc71">Alias</span> | Type | Owner | Issuer | SHA-256 |
|------|--------|------|-------|--------|---------|
| <span style="color: #3498db">kafka-server.jks</span> | <span style="color: #2ecc71">ca</span> | trustedCert | `CN=Kafka PoC CA,O=PoC,...` | self | `C1:42:47:06:AC:B9:D7:FD...` |
| <span style="color: #3498db">kafka-server.jks</span> | <span style="color: #2ecc71">kafkaserver</span> | PrivateKey | `CN=kafkaserver,O=PoC,...` | `CN=Kafka PoC CA` | `5B:9D:72:87:41:7E:46:10...` |
| <span style="color: #3498db">kafka-client.jks</span> | <span style="color: #2ecc71">ca</span> | trustedCert | `CN=Kafka PoC CA,O=PoC,...` | self | `C1:42:47:06:AC:B9:D7:FD...` ← same as above |
| <span style="color: #3498db">kafka-client.jks</span> | <span style="color: #2ecc71">kafkaclient</span> | PrivateKey | `CN=kafkaclient,O=PoC,...` | `CN=Kafka PoC CA` | `0F:B2:14:78:72:B9:62:39...` |

### <span style="color: #3498db">Combined (SingleJKSClient)</span>

| File | <span style="color: #2ecc71">Alias</span> | Type | Owner | Issuer | SHA-256 | Origin |
|------|--------|------|-------|--------|---------|--------|
| <span style="color: #3498db">combined.jks</span> | <span style="color: #2ecc71">mq-ca</span> | trustedCert | `CN=PoC CA` | self | `E2:2E:3B:99...` | MQ domain |
| <span style="color: #3498db">combined.jks</span> | <span style="color: #2ecc71">client</span> | PrivateKey | `CN=client` | `CN=PoC CA` | `50:B6:5C:B7...` | MQ domain |
| <span style="color: #3498db">combined.jks</span> | <span style="color: #2ecc71">kafka-ca</span> | trustedCert | `CN=Kafka PoC CA` | self | `C1:42:47:06...` | Kafka domain |
| <span style="color: #3498db">combined.jks</span> | <span style="color: #2ecc71">kafkaclient</span> | PrivateKey | `CN=kafkaclient` | `CN=Kafka PoC CA` | `0F:B2:14:78...` | Kafka domain |

**Trust chains:**

```
MQ domain:    ca (E2:2E) ─signs→ server (8D:A8)
              ca (E2:2E) ─signs→ client (50:B6)

Kafka domain: ca (C1:42) ─signs→ kafkaserver (5B:9D)
              ca (C1:42) ─signs→ kafkaclient (0F:B2)
```

---

## 2. TLS 1.3 Handshake — <span style="color: #3498db">MQ</span> connection, side by side

```
 SERVER (ActiveMQ)                               CLIENT (SingleJKSClient)
 uses: server.jks                                uses: combined.jks
 key:  "server" (8D:A8)                          key:  "client" (50:B6) + "kafkaclient" (0F:B2)
 trust:"ca" (E2:2E)                              trust:"mq-ca" (E2:2E) + "kafka-ca" (C1:42)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

                                                 [1] Produced ClientHello
                                                 → WRITE: TLSv1.3 handshake (435B)

[2] READ: handshake (435B)
    └─ Consuming ClientHello
       Negotiated: TLSv1.3
       cipher: TLS_AES_256_GCM_SHA384

[3] Produced ServerHello
    → WRITE: TLSv1.3 handshake (122B)            [3] READ: handshake (122B)
                                                    └─ Consuming ServerHello
                                                       Negotiated: TLSv1.3

[4] Produced EncryptedExtensions
    → WRITE: TLSv1.3 handshake (32B)             [4] Consuming EncryptedExtensions

[5] Produced CertificateRequest                  [5] Consuming CertificateRequest
    → WRITE: TLSv1.3 handshake (204B)
    Server populates certificate_authorities       "certificate_authorities": [
    from its truststore (trustedCertEntry          ┌────────────────────────────────────────────────────────────────────
    subjects) plus its own cert chain subjects:   │  1) CN=PoC CA, O=PoC, L=NY, C=US  ← from trusted cert "ca"
     ┌─────────────────────────────────────────   │  2) CN=localhost, O=PoC, L=NY, C=US ← from server's own cert
     │ trusted cert "ca"    subject = CN=PoC CA   └────────────────────────────────────────────────────────────────────
     │ server cert          subject = CN=localhost]
     └─────────────────────────────────────────

[6] matching alias: server                       [6] Consuming server Certificate
    Produced server Certificate                      "subject": "CN=localhost, O=PoC, L=NY, C=US"
    → WRITE: TLSv1.3 handshake (1686B)              "issuer":  "CN=PoC CA, O=PoC, L=NY, C=US"
                                                    └─ TrustManager checks issuer vs truststore
                                                       Found trusted certificate:
                                                       → "mq-ca" (E2:2E) matches "CN=PoC CA" ✓

[7] Produced CertificateVerify                  [7] Consuming CertificateVerify
    → WRITE: TLSv1.3 handshake (264B)

[8] Produced Finished                           [8] Consuming Finished
    → WRITE: TLSv1.3 handshake (52B)

                                                              ↓↓↓  KeyManager selection ↓↓↓
                                                              SunX509KeyManagerImpl iterates:
                                                              "client"      → issuer "CN=PoC CA"       → matches → ✓
                                                              "kafkaclient" → issuer "CN=Kafka PoC CA" → no match → ✗
                                                              matching alias: client  (50:B6)

                                                 [9] Produced client Certificate
                                                     certificate_list: [
                                                       1) subject: "CN=client",  issuer: "CN=PoC CA"    ← "client" (50:B6) leaf
                                                       2) subject: "CN=PoC CA", issuer: "CN=PoC CA"    ← "mq-ca"  (E2:2E) root
                                                     ]
                                                     → WRITE: TLSv1.3 handshake (1656B)

[9'] READ: change_cipher_spec + handshake
     └─ Consuming client Certificate
        certificate_list: [
          1) subject: "CN=client",  issuer: "CN=PoC CA"    ← client cert (50:B6)
          2) subject: "CN=PoC CA", issuer: "CN=PoC CA"    ← CA root   (E2:2E)
        ]
        └─ TrustManager checks issuer vs truststore
           Found trusted certificate:
           → "ca" (E2:2E) matches issuer "CN=PoC CA" ✓

[10] Consuming CertificateVerify                 [10] Produced CertificateVerify
                                                     → WRITE: TLSv1.3 handshake (264B)

[11] Consuming client Finished                   [11] Produced client Finished
                                                     → WRITE: TLSv1.3 handshake (52B)

[12] Produced NewSessionTicket                   [12] Consuming NewSessionTicket
     → WRITE: TLSv1.3 handshake

     ──── TLS session established ────
     MQ sent: Hello from SingleJKSClient (MQ)!
     MQ received: Hello from SingleJKSClient (MQ)!
```

---

## 3. MQ CertificateRequest → Certificate_authorities

The server reads every **trustedCertEntry** subject DN from its truststore, plus the subject DNs from its own certificate chain, and sends them as `certificate_authorities`.

| DN in `certificate_authorities` | Source in <span style="color: #3498db">server.jks</span> | Entry type |
|---|---|---|
| `CN=PoC CA, O=PoC, L=NY, C=US` | <span style="color: #2ecc71">ca</span> (E2:2E) | trustedCertEntry (truststore subject) |
| `CN=localhost, O=PoC, L=NY, C=US` | <span style="color: #2ecc71">server</span> (8D:A8) | PrivateKeyEntry (server cert subject) |

---

## 4. Step 9 — KeyManager matching logic (MQ)

`SunX509KeyManagerImpl` performs an **exact X500Principal DER match** between each private key cert's **issuer DN** and the DNs listed in the server's `certificate_authorities`.

| <span style="color: #2ecc71">Alias</span> | Cert subject | Cert **issuer** | Matches CA list? | Result |
|---|---|---|---|---|
| <span style="color: #2ecc71">client</span> (50:B6) | `CN=client` | `CN=PoC CA, O=PoC, L=NY, C=US` | ✅ exact match | **selected** |
| <span style="color: #2ecc71">kafkaclient</span> (0F:B2) | `CN=kafkaclient` | `CN=Kafka PoC CA, O=PoC, L=NY, C=US` | ❌ `CN` differs | **skipped** |

---

## 5. How `SunX509KeyManagerImpl` works

1. <span style="color: #3498db">Server</span> populates `certificate_authorities` from the **subject DNs** of all trustedCertEntry entries in its truststore, plus the subject DNs from its own certificate chain. This list is sent in the `CertificateRequest`.
2. Client's `SunX509KeyManagerImpl` iterates all private key entries in the keystore.
3. For each entry, it compares the leaf cert's **issuer** DN against each DN in the server's list (exact X500Principal DER match).
4. The **first matching** <span style="color: #2ecc71">alias</span> is selected.
5. The selected alias's full certificate chain (leaf + CA root) is sent back.

---

## 6. TLS 1.3 Handshake — <span style="color: #3498db">Kafka</span> connection, side by side

```
 KAFKA SERVER                                    CLIENT (SingleJKSClient)
 uses: kafka-server.jks                          uses: combined.jks
 key:  "kafkaserver" (5B:9D)                     key:  "client" (50:B6) + "kafkaclient" (0F:B2)
 trust:"ca"        (C1:42)                       trust:"mq-ca" (E2:2E) + "kafka-ca" (C1:42)
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

                                                 [1] Produced ClientHello
                                                 → WRITE: TLSv1.3 handshake (417B)

[2] READ: handshake (417B)
    └─ Consuming ClientHello
       Negotiated: TLSv1.3
       cipher: TLS_AES_256_GCM_SHA384

[3] Produced ServerHello                         [3] READ: handshake (122B)
    Produced EncryptedExtensions                     └─ Consuming ServerHello
    Produced CertificateRequest                       Negotiated: TLSv1.3
    → WRITE: TLSv1.3 handshake (122B)
                                                 [4] READ: change_cipher_spec
                                                     Consuming EncryptedExtensions

                                                  [5] Consuming CertificateRequest
                                                  Server populates certificate_authorities    "certificate_authorities": [
                                                  from its truststore (trustedCertEntry      ┌────────────────────────────────────────────────────────────────────
                                                  subjects) plus its own cert chain subjects:│  1) CN=Kafka PoC CA, O=PoC, L=NY, C=US  ← from trusted cert "ca"
                                                   ┌──────────────────────────────────────── │  2) CN=localhost, O=PoC, L=NY, C=US      ← from kafkaserver's cert
                                                   │ trusted cert "ca"    subject = CN=Kafka PoC CA  └────────────────────────────────────────────────────────────────────
                                                   │ kafkaserver cert     subject = CN=localhost
                                                   └──────────────────────────────────────── ]

[6] matching alias: kafkaserver                  [6] Consuming server Certificate
    Produced server Certificate                      "subject": "CN=localhost, O=PoC, L=NY, C=US"
    → WRITE: TLSv1.3 handshake (2261B)              "issuer":  "CN=Kafka PoC CA, O=PoC, L=NY, C=US"
                                                    └─ TrustManager checks issuer vs truststore
                                                       Found trusted certificate:
                                                       → "kafka-ca" (C1:42) matches ✓

[7] Produced CertificateVerify                   [7] Consuming CertificateVerify
    Produced Finished

    → WRITE: change_cipher_spec + handshake
                                                             ↓↓↓  KeyManager selection ↓↓↓
                                                             SunX509KeyManagerImpl iterates:
                                                             "client"      → issuer "CN=PoC CA"       → no match → ✗
                                                             "kafkaclient" → issuer "CN=Kafka PoC CA" → matches  → ✓
                                                             matching alias: kafkaclient  (0F:B2)

                                                 [8] Produced client Certificate
                                                     certificate_list: [
                                                       1) subject: "CN=kafkaclient", issuer: "CN=Kafka PoC CA"  ← "kafkaclient" (0F:B2) leaf
                                                       2) subject: "CN=Kafka PoC CA", issuer: "CN=Kafka PoC CA"  ← "kafka-ca"   (C1:42) root
                                                     ]
                                                 [9] Produced CertificateVerify
                                                 [10] Produced Finished
                                                 → WRITE: TLSv1.3 handshake (1993B)

[8'] READ: change_cipher_spec
     └─ Consuming client Certificate
        certificate_list: [
          1) subject: "CN=kafkaclient", issuer: "CN=Kafka PoC CA"  ← kafkaclient (0F:B2)
          2) subject: "CN=Kafka PoC CA", issuer: "CN=Kafka PoC CA"  ← CA root (C1:42)
        ]
        └─ TrustManager checks issuer vs truststore
           Found trusted certificate:
           → "ca" (C1:42) matches issuer "CN=Kafka PoC CA" ✓

[9'] Consuming CertificateVerify
[10'] Consuming client Finished

[11] Produced NewSessionTicket                   [11] Consuming NewSessionTicket
     → WRITE: TLSv1.3 handshake

     ──── TLS session established ────
     Kafka sent: Hello from SingleJKSClient (Kafka)!
     Kafka received: Hello from SingleJKSClient (Kafka)!
```

---

## 7. Kafka CertificateRequest → Certificate_authorities

Same mechanism as MQ: the server reads every **trustedCertEntry** subject DN from its truststore, plus the subject DNs from its own certificate chain.

| DN in `certificate_authorities` | Source in <span style="color: #3498db">kafka-server.jks</span> | Entry type |
|---|---|---|
| `CN=Kafka PoC CA, O=PoC, L=NY, C=US` | <span style="color: #2ecc71">ca</span> (C1:42) | trustedCertEntry (truststore subject) |
| `CN=localhost, O=PoC, L=NY, C=US` | <span style="color: #2ecc71">kafkaserver</span> (5B:9D) | PrivateKeyEntry (server cert subject) |

---

## 8. KeyManager matching logic (Kafka)

| <span style="color: #2ecc71">Alias</span> | Cert subject | Cert **issuer** | Matches CA list? | Result |
|---|---|---|---|---|
| <span style="color: #2ecc71">kafkaclient</span> (0F:B2) | `CN=kafkaclient` | `CN=Kafka PoC CA, O=PoC, L=NY, C=US` | ✅ exact match | **selected** |
| <span style="color: #2ecc71">client</span> (50:B6) | `CN=client` | `CN=PoC CA, O=PoC, L=NY, C=US` | ❌ `CN` differs | **skipped** |

---

## 9. Summary: MQ vs Kafka — KeyManager selection

| Connection | <span style="color: #3498db">Server</span> | CA list in `CertificateRequest` | <span style="color: #2ecc71">Selected alias</span> | <span style="color: #2ecc71">Skipped alias</span> | Reason |
|---|---|---|---|---|---|
| **MQ** (61617) | <span style="color: #3498db">ActiveMQ</span> | `CN=PoC CA` | <span style="color: #2ecc71">client</span> (50:B6) | <span style="color: #2ecc71">kafkaclient</span> (0F:B2) | issuer `CN=Kafka PoC CA` ≠ `CN=PoC CA` |
| **Kafka** (9092) | <span style="color: #3498db">Kafka Broker</span> | `CN=Kafka PoC CA` | <span style="color: #2ecc71">kafkaclient</span> (0F:B2) | <span style="color: #2ecc71">client</span> (50:B6) | issuer `CN=PoC CA` ≠ `CN=Kafka PoC CA` |

The same `combined.jks` serves both connections. The differentiator is **not** fingerprints, not alias names, but the **full issuer X500Principal** of each private key cert matching the `certificate_authorities` list in the server's `CertificateRequest`.

---

## 10. Fingerprint & Identifier map — extracted from logs

Each certificate is identified in the TLS handshake by its **serial number**, **Subject/Issuer DNs**, and **SubjectKeyIdentifier (SKI)**. This table maps every cert that appears in the logs to its alias and pinpoints where it appears in each handshake step.

### <span style="color: #3498db">MQ domain</span>

| <span style="color: #2ecc71">Alias</span> | Role | Serial | Subject | SKI | Appears at steps |
|---|---|---|---|---|---|
| <span style="color: #2ecc71">ca</span> / <span style="color: #2ecc71">mq-ca</span> | CA root (self-signed) | `00:d5:5e:3d:ab:e6:bb:a9:10` | `CN=PoC CA` | `9C:F3:B5:EC:79:22:91:DD:8F:9C:0F:2A:75:2D:99:86:58:B2:E4:53` | MQ [5] (in CA list), MQ [6] (trusted by client), MQ [9] (sent by client as 2nd cert), MQ [9'] (trusted by server) |
| <span style="color: #2ecc71">server</span> | MQ server cert | `49:04:e8:e8:22:c2:df:b1` | `CN=localhost` | `C7:A4:34:AE:D5:57:B2:A7:90:B9:86:00:3A:91:AB:83:B3:29:97:AE` | MQ [5] (in CA list), MQ [6] (produced by server, consumed by client) |
| <span style="color: #2ecc71">client</span> | MQ client cert | `00:be:c1:1e:9e:76:8a:bf:aa` | `CN=client` | `FC:0F:BF:DF:DE:B3:DB:05:4C:A9:E7:32:35:23:43:13:E8:C4:90:CE` | MQ [9] (produced by client), MQ [9'] (consumed by server) |

**AKI (AuthorityKeyIdentifier) for `server` and `client` certs** = `9C:F3:B5:EC:79:22:91:DD:8F:9C:0F:2A:75:2D:99:86:58:B2:E4:53` → points to `ca`/`mq-ca` SKI ✓

### <span style="color: #3498db">Kafka domain</span>

| <span style="color: #2ecc71">Alias</span> | Role | Serial | Subject | SKI | Appears at steps |
|---|---|---|---|---|---|
| <span style="color: #2ecc71">ca</span> / <span style="color: #2ecc71">kafka-ca</span> | CA root (self-signed) | `41:7d:a1:34:60:4c:bc:1b` | `CN=Kafka PoC CA` | `EA:37:07:C1:34:4B:EC:60:06:26:98:90:91:95:DD:6B:E8:3F:87:F6` | Kafka [5] (in CA list), Kafka [6] (trusted by client), Kafka [8] (sent by client as 2nd cert), Kafka [8'] (trusted by server) |
| <span style="color: #2ecc71">kafkaserver</span> | Kafka server cert | `53:44:38:76:fa:5e:a0:89` | `CN=localhost` | `EC:A6:49:D9:B7:54:11:F6:FF:04:2F:DF:EA:80:75:D0:20:0B:D7:1E` | Kafka [5] (in CA list), Kafka [6] (produced by server, consumed by client) |
| <span style="color: #2ecc71">kafkaclient</span> | Kafka client cert | `2d:d7:35:e4:d7:f7:0b:32` | `CN=kafkaclient` | `5F:FE:E0:31:4B:ED:1C:07:33:28:D4:79:12:10:CB:1D:BB:34:F9:A7` | Kafka [8] (produced by client), Kafka [8'] (consumed by server) |

**AKI (AuthorityKeyIdentifier) for `kafkaserver` and `kafkaclient` certs** = `EA:37:07:C1:34:4B:EC:60:06:26:98:90:91:95:DD:6B:E8:3F:87:F6` → points to `ca`/`kafka-ca` SKI ✓

### Trust decisions by identifier

| Log entry | Connection | Side | Which cert was found trusted | Matched against |
|---|---|---|---|---|
| `Found trusted certificate` serial `00:d5:5e:3d:ab:e6:bb:a9:10` | MQ [6] | Client | `mq-ca` (CN=PoC CA) | Issuer of server cert (`CN=PoC CA`) |
| `Found trusted certificate` serial `00:d5:5e:3d:ab:e6:bb:a9:10` | MQ [9'] | Server | `ca` (CN=PoC CA) | Issuer of client cert (`CN=PoC CA`) |
| `Found trusted certificate` serial `41:7d:a1:34:60:4c:bc:1b` | Kafka [6] | Client | `kafka-ca` (CN=Kafka PoC CA) | Issuer of server cert (`CN=Kafka PoC CA`) |
| `Found trusted certificate` serial `41:7d:a1:34:60:4c:bc:1b` | Kafka [8'] | Server | `ca` (CN=Kafka PoC CA) | Issuer of client cert (`CN=Kafka PoC CA`) |

### KeyManager selection by identifier

| Connection | Side | Log entry | <span style="color: #2ecc71">Alias</span> selected | Because... |
|---|---|---|---|---|
| MQ [9] | Client | `matching alias: client` | <span style="color: #2ecc71">client</span> | `client` issuer `CN=PoC CA` matches CA list; `kafkaclient` issuer `CN=Kafka PoC CA` does not |
| Kafka [8] | Client | `matching alias: kafkaclient` | <span style="color: #2ecc71">kafkaclient</span> | `kafkaclient` issuer `CN=Kafka PoC CA` matches CA list; `client` issuer `CN=PoC CA` does not |
| MQ [6] | Server | `matching alias: server` | <span style="color: #2ecc71">server</span> | Only private key in server.jks |
| Kafka [6] | Server | `matching alias: kafkaserver` | <span style="color: #2ecc71">kafkaserver</span> | Only private key in kafka-server.jks |

---

## Appendix: All fingerprints quick reference

| <span style="color: #2ecc71">Alias</span> | File | SHA-256 | Serial | SKI |
|---|---|---|---|---|
| <span style="color: #2ecc71">ca</span> | server.jks / client.jks | `E2:2E:3B:99:45:26:82:69...` | `00:d5:5e:3d:ab:e6:bb:a9:10` | `9C:F3:B5:EC:79:22:91:DD...` |
| <span style="color: #2ecc71">server</span> | server.jks | `8D:A8:37:20:33:7C:B8:2E...` | `49:04:e8:e8:22:c2:df:b1` | `C7:A4:34:AE:D5:57:B2:A7...` |
| <span style="color: #2ecc71">client</span> | client.jks / combined.jks | `50:B6:5C:B7:12:E7:B1:67...` | `00:be:c1:1e:9e:76:8a:bf:aa` | `FC:0F:BF:DF:DE:B3:DB:05...` |
| <span style="color: #2ecc71">ca</span> | kafka-server.jks / kafka-client.jks | `C1:42:47:06:AC:B9:D7:FD...` | `41:7d:a1:34:60:4c:bc:1b` | `EA:37:07:C1:34:4B:EC:60...` |
| <span style="color: #2ecc71">kafkaserver</span> | kafka-server.jks | `5B:9D:72:87:41:7E:46:10...` | `53:44:38:76:fa:5e:a0:89` | `EC:A6:49:D9:B7:54:11:F6...` |
| <span style="color: #2ecc71">kafkaclient</span> | kafka-client.jks / combined.jks | `0F:B2:14:78:72:B9:62:39...` | `2d:d7:35:e4:d7:f7:0b:32` | `5F:FE:E0:31:4B:ED:1C:07...` |
| <span style="color: #2ecc71">mq-ca</span> | combined.jks | `E2:2E:3B:99:45:26:82:69...` | `00:d5:5e:3d:ab:e6:bb:a9:10` | `9C:F3:B5:EC:79:22:91:DD...` |
| <span style="color: #2ecc71">kafka-ca</span> | combined.jks | `C1:42:47:06:AC:B9:D7:FD...` | `41:7d:a1:34:60:4c:bc:1b` | `EA:37:07:C1:34:4B:EC:60...` |
