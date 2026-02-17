# Server Sent Evvents (SSE); demonstracija rada

## Overview

Projekat demonstrira mehanizam rada SSE i predstavlja funkcionalni primer za upotrebu u projektima bilo koje velicine.
Demonstracija ukljucuje:
- **Primer upotrebe Event Id**: Sekvenca identifikatora dogadjaja koja osigurava da ne dodje do gubitaka poruka prilikom client reconnect-a
- **Emitter Management**: Thread-safe skladistenje emitera u hes mapi za konkurentno izvrsavanje 
- **Timeout handling**: Konfiguracija timeout-a i heartbeat mehanizma
- **Connection lifecycle**: Implementiran Callback za svaki od dogadjaja u zivotnom ciklusu emitera(onComplete, onTimeout, onError)
- **Error Handling**: IOException handling i cleanup (prilikom neuspelih operacija emitera generise se IOException)
- **Thread safety**L: Koriscenje konkurentne hes mape (ConcurrentHashMap) i AtomicLong za generisanje identifikatora
- **Heartbeat mehanizam**: keep-alive signal kojim se izbegava proxy timeout

## Sadrzaj
- [Osnove za pokretanje](#osnove-za-pokretanje)
- [Arhitektura aplikacije](#arhitektura-)
- [API endpointi](#api-endpointi)


## Osnove za pokretanje

### Preduslovi za pokretanje
- Java verzija 21
- Maven 3.6+

### Build i pokretanje
Build se radi koriscenjem maven-a komandom:
`mvn clean install`

Pokretanje iz terminala:
`mvn sprint-boot:run`
ili alternativno pokretanjem klase `main` metode klase `Main.class`

Aplikacija se pokrece na: **https://localhost:8080**

## Arhitektura 

### Struktura projekta

kotroleri: 
* `SseController.java`  `#SSE endpointi za subskripciju`
* `TriggerEventController.java`  `#endpointi za trigerovanje slanja poruke`
servisi:
* `EventService.java` `#biznis logika razlicitih tipova dogadjaja`
* `HeartbeatService.java` `#keep-alive mehanizam`
* `SseEmitterManagementServise.java`  `#kljucni servis za upravljanje zivotnim vekom emitera i njihovim skladistenjem`
model:
* `SseEvent.java` `#model sa podrskom za ID`
* `NotificationMessagee.java` `#model koji cuva poruke`
* `EventData.java` `#wrapper za preglednije slanje data komponente dogadjaja`
config:
* `AsyncConfig.java` `#thread pool konfiguracija za asinhrona izvrsavanja`
* `SseConfig` `#CORS konfiguracija za SSE`

### Kljucne komponente 

#### SSEEmitterManager (glavna komponenta za upravljanje emiterima)
Glavna logika za upravljanje emiterima nalazi se u ovoj klasi:
- `ConcurrentHashMap<String, SseEmitter` za thread-safe skladistenje emitera
- `AtomicLong` za generisanje sekvencijalnog identifikatora dogadjaja
- Callback implementacija za razlicite lifecycle dogadjaje (completion/timeout/error)
- Automatski cleanup za mrtve konekcije 

#### HeartbeatService
Upravlja scheduled heartbeat taskovima:
- na intervalu od n-sekundi (industrijski standard je 15 sekundi)
- izbegava proxy/firewall timeoute
- poruka se salje iskljucivo kao komentar da ne bi doslo do okidanja client handlera

#### EventService
Sloj biznis logike:
- Shodno razlicitim tipovima dogadjaja ovde se moze implemetirati razlicita funkcionalnost (tipovi dogadjaja mogu biti connection, notification, announcemen, data-stream)
- Postize se separation of concerns u odnosu na sloj core upravljanja emiterima

## API Endpointi

### SSE subscription endpointi
| Endpoint | Metoda | Opis |
|----------|------|------|
|`/api/sse/subscribe/{clientId}` | GET  | Endpoint koji se koristi za povezivanje, kreira se konekcija i pokrece heartbeat|
|`/api/sse/stream/{clientId}` | GET | Kontinualni streaming podataka |

### Event trigger endpoint
| Endpoint | Metoda | Opis                                                                 |
|----------|--------|----------------------------------------------------------------------|
|`/api/trigger-sse-event/send/{clientId}` | POST   | Slanje specificne notifikacije odredjenom klijentu (okidanje slanja) |


## Testiranje koriscenjem curl-a 

### Primer poziva API endpointa

**Terminal 1** - Subscribe:

```bash
curl.exe --http1.1 -N -H "Last-Event-ID: 1" http://localhost:8080/api/sse/subscribe/1
```

Ocekivani output:

```aiignore
id:1
data:{"status":null,"clientId":"1","timestamp":"2026-02-17T14:06:39.738114","message":"SSE connection established successfully","notificationMessage":null}

:heartbeat
```
Odmah nakon uspostavljanja konekcije, salje se i prvi heartbeat signal

**Terminal 2** - Slanje notifikacije: 
```bash
Invoke-RestMethod `
>>   -Method POST `
>>   -Uri "http://localhost:8080/api/trigger-sse-event/send/1" `
>>   -ContentType "application/json" `
>>   -Body '{
>>     "title": "Test",
>>     "content": "Hello from PowerShell",
>>     "severity": "INFO"
>>   }'
```

Ocekivani output:
```aiignore
Notification 'Test' sent to client: 1
```
**Terminal 1 ce dobiti sledecu poruku**

```aiignore
id:2
data:{"status":null,"clientId":null,"timestamp":null,"message":null,"notificationMessage":{"title":"Test","content":"Hello from PowerShell","timestamp":"2026-02-17T14:08:18.300709","severity":"INFO"}}
```

### Data streaming

Slanjem zahteva
```bash
curl.exe --http1.1 -N http://localhost:8080/api/sse/stream/2?type=alert
```
Dobija se ocekivani output:

```aiignore
id:3
data:{"status":null,"clientId":null,"timestamp":null,"message":"Server's time: %s2026-02-17T14:10:34.128341800","notificationMessage":null}

id:4
data:{"status":null,"clientId":null,"timestamp":null,"message":"Server's time: %s2026-02-17T14:10:36.135548400","notificationMessage":null}

id:5
data:{"status":null,"clientId":null,"timestamp":null,"message":"Server's time: %s2026-02-17T14:10:38.132710200","notificationMessage":null}
```

### Reconnect koriscenjem last event ID:
```bash
curl.exe --http1.1 -N -H "Last-Event-ID: 42" http://localhost:8080/api/sse/subscribe/1
```
Server ce u logovima ispisati 
` Client 1 subscribing, last event id 42`