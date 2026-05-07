# Kryptografie – Dokumentation

## 1. Passwort-Hashing

### Konzept

Beim Registrieren wird das Passwort **nie im Klartext** gespeichert.  
Es wird mit **BCrypt (Cost 12)** gehasht, ergänzt durch **Pepper** (geheimer Wert in `application.properties`).  
BCrypt bettet automatisch einen **Salt** in den Hash ein.

- **Salt** – zufälliger Wert, der in den BCrypt-Hash eingebettet ist → gleiche Passwörter bekommen verschiedene Hashes
- **Pepper** – geheimes Suffix (`TresorPepper42!`), das dem Passwort **vor** dem Hashing angehängt wird, aber **nicht in der DB** gespeichert ist

### Sequenzdiagramm – Passwort hashen (Registrierung)

```mermaid
sequenceDiagram
    actor User
    participant Frontend
    participant UserController
    participant PasswordEncryptService
    participant DB

    User->>Frontend: Gibt Passwort ein
    Frontend->>UserController: POST /api/user (email, password)
    UserController->>PasswordEncryptService: hashPassword(password)
    PasswordEncryptService->>PasswordEncryptService: password + Pepper zusammenfügen
    PasswordEncryptService->>PasswordEncryptService: BCrypt.encode(password+pepper, cost=12)
    Note right of PasswordEncryptService: Salt wird automatisch<br/>in den Hash eingebettet
    PasswordEncryptService-->>UserController: BCrypt-Hash (z.B. $2a$12$...)
    UserController->>DB: INSERT user (email, bcrypt_hash, ...)
    DB-->>UserController: OK
    UserController-->>Frontend: 200 OK
    Frontend-->>User: Registrierung erfolgreich
```

### Sequenzdiagramm – Passwort prüfen (Login)

```mermaid
sequenceDiagram
    actor User
    participant Frontend
    participant UserController
    participant PasswordEncryptService
    participant DB

    User->>Frontend: Gibt E-Mail + Passwort ein
    Frontend->>UserController: POST /api/user/login (email, password)
    UserController->>DB: SELECT user WHERE email = ?
    DB-->>UserController: User mit gespeichertem BCrypt-Hash
    UserController->>PasswordEncryptService: passwordMatches(password, hash)
    PasswordEncryptService->>PasswordEncryptService: password + Pepper zusammenfügen
    PasswordEncryptService->>PasswordEncryptService: BCrypt.matches(password+pepper, hash)
    Note right of PasswordEncryptService: Salt wird aus dem<br/>Hash extrahiert und<br/>automatisch verwendet
    PasswordEncryptService-->>UserController: true / false
    alt Passwort korrekt
        UserController-->>Frontend: 200 OK + LoginResponse
        Frontend-->>User: Login erfolgreich
    else Passwort falsch
        UserController-->>Frontend: 400 Bad Request
        Frontend-->>User: Fehlermeldung
    end
```

---

## 2. Secret-Verschlüsselung

### Konzept

Secrets werden mit **AES-256** (`PBEWithHmacSHA256AndAES_256`) verschlüsselt, bevor sie in der DB gespeichert werden.  
Jeder Benutzer hat einen **individuellen Schlüssel**:

```
Encryption-Key = encryptPassword (vom User eingegeben) + userSalt (zufällig, in DB gespeichert)
```

- **encryptPassword** – wird vom Frontend bei jeder Anfrage mitgesendet (nicht in DB gespeichert)
- **userSalt** – einmalig generierter Base64-String, in der Spalte `user.salt` gespeichert
- **IV (Initialization Vector)** – zufällig pro Verschlüsselung via `RandomIvGenerator` → gleicher Text bekommt jedes Mal anderen Ciphertext

### Sequenzdiagramm – Secret verschlüsseln (erstellen)

```mermaid
sequenceDiagram
    actor User
    participant Frontend
    participant SecretController
    participant EncryptUtil
    participant UserService
    participant DB

    User->>Frontend: Gibt Secret-Inhalt ein
    Frontend->>SecretController: POST /api/secret (email, encryptPassword, content)
    SecretController->>DB: SELECT user WHERE email = ?
    DB-->>SecretController: User (inkl. userSalt)
    
    alt userSalt noch nicht vorhanden
        SecretController->>EncryptUtil: generateSalt()
        EncryptUtil-->>SecretController: neuer Salt (Base64)
        SecretController->>UserService: updateSalt(userId, salt)
        UserService->>DB: UPDATE user SET salt = ?
    end

    SecretController->>SecretController: encryptKey = encryptPassword + userSalt
    SecretController->>EncryptUtil: new EncryptUtil(encryptKey)
    SecretController->>EncryptUtil: encrypt(contentAsJson)
    EncryptUtil->>EncryptUtil: AES-256 + zufälliger IV
    EncryptUtil-->>SecretController: Ciphertext (Base64)
    SecretController->>DB: INSERT secret (userId, ciphertext)
    DB-->>SecretController: OK
    SecretController-->>Frontend: 200 OK
    Frontend-->>User: Secret gespeichert
```

### Sequenzdiagramm – Secret entschlüsseln (lesen)

```mermaid
sequenceDiagram
    actor User
    participant Frontend
    participant SecretController
    participant EncryptUtil
    participant DB

    User->>Frontend: Öffnet Secrets-Seite
    Frontend->>SecretController: GET /api/secret (email, encryptPassword)
    SecretController->>DB: SELECT user WHERE email = ?
    DB-->>SecretController: User (inkl. userSalt)
    SecretController->>DB: SELECT secrets WHERE user_id = ?
    DB-->>SecretController: Liste mit Ciphertext-Secrets

    loop Für jedes Secret
        SecretController->>SecretController: encryptKey = encryptPassword + userSalt
        SecretController->>EncryptUtil: new EncryptUtil(encryptKey)
        SecretController->>EncryptUtil: decrypt(ciphertext)
        EncryptUtil->>EncryptUtil: AES-256 Entschlüsselung
        EncryptUtil-->>SecretController: Klartext-JSON
    end

    SecretController-->>Frontend: Liste mit entschlüsselten Secrets
    Frontend-->>User: Secrets werden angezeigt
```

---

## 3. Speicherorte

| Was | Wo gespeichert | Warum |
|---|---|---|
| BCrypt-Hash | Datenbank (`user.password`) | Wird für Login-Vergleich benötigt |
| Salt | Im BCrypt-Hash eingebettet | BCrypt macht das automatisch |
| Pepper | `application.properties` (nicht in DB) | Erhöht Sicherheit – selbst bei DB-Leak nicht nutzbar |
| userSalt | Datenbank (`user.salt`) | Muss persistent sein für Entschlüsselung |
| encryptPassword | Nur im Request (nicht gespeichert) | Bleibt beim User – Backend kann ohne es nicht entschlüsseln |
| Ciphertext | Datenbank (`secret.content`) | Verschlüsselt, ohne Key unlesbar |
