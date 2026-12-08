# ShiftOps

Vardiya planlama, saha kontrol noktası takibi, devriye kaydı ve olay yönetimi için geliştirilmiş **Java 21 / Spring Boot** tabanlı saha operasyon uygulaması. Aynı proje içinde JWT ile korunan bir REST API ve onu kullanan koyu temalı bir web paneli bulunur.

## Özellikler

- **Vardiya planlama:** Vardiyalar zamana göre otomatik olarak *Devam ediyor / Yaklaşan / Tamamlandı* durumlarına ayrılır; süre ve konum bilgisi gösterilir.
- **Kontrol noktaları:** Nokta ekleme ve yöneticiler için tek tıkla aktif/pasif yapma. Yalnızca aktif noktalar devriye kaydında seçilebilir.
- **Devriye kayıtları:** Saha personeli kayıt ekler; son kayıtlar göreli zamanla ("5 dk önce") listelenir.
- **Olay yönetimi:** Kategori ve öncelikle olay bildirimi, duruma göre filtreleme (Açık / İşlemde / Çözüldü), kritik ve açık olayların öne çıkarılması, yetkili roller için durum güncelleme.
- **Rol tabanlı erişim:** `ADMIN`, `SHIFT_SUPERVISOR` ve `FIELD_STAFF` rolleri; arayüz ve API aynı yetki kurallarını uygular.
- **Panel:** Özet kartları, yükleme iskeletleri, 30 saniyede bir otomatik yenileme, parola göster/gizle ve mobil uyumlu düzen.

## Hızlı başlangıç

Gereksinimler: Java 21+ ve Maven 3.9+ (PostgreSQL isteğe bağlıdır).

```shell
mvn spring-boot:run
```

Ardından `http://localhost:8080/` adresini açın. Varsayılan `dev` profili bellekte H2 kullandığından ayrıca veritabanı kurmanız gerekmez. Testleri çalıştırmak için:

```shell
mvn test
```

### Örnek kullanıcılar

`prod` dışındaki profillerde ilk açılışta aşağıdaki kullanıcılar eklenir (tekrar başlatmada çoğaltılmaz). Giriş ekranındaki demo ipucu yalnızca `localhost` üzerinde görünür.

| Kullanıcı adı | Geliştirme parolası | Rol |
|---|---|---|
| `admin` | `Admin@123` | `ADMIN` |
| `supervisor` | `Supervisor@123` | `SHIFT_SUPERVISOR` |
| `fieldstaff` | `Field@123` | `FIELD_STAFF` |
| `fieldstaff2` | `Field@123` | `FIELD_STAFF` |

> **Güvenlik notu:** Bu kimlik bilgileri ve `application.yml` içindeki geliştirme JWT anahtarı yalnızca yerel geliştirme ve test içindir. Uygulamayı ağ üzerinden erişime açacaksanız mutlaka `prod` profilini ve kendi `JWT_SECRET` değerinizi kullanın. Parolalar BCrypt ile hash'lenerek saklanır.

## API

`POST /api/auth/login` kullanıcı adı ve parola ile 30 dakika geçerli bir JWT döndürür. Diğer isteklerde `Authorization: Bearer <token>` başlığını gönderin.

| Uç nokta | Açıklama | Yetki |
|---|---|---|
| `POST /api/auth/login` | Giriş, JWT üretir | Herkes |
| `GET /api/shifts`, `GET /api/shifts/{id}` | Vardiyaları listele / görüntüle | Giriş yapmış kullanıcı |
| `POST /api/shifts`, `PUT /api/shifts/{id}` | Vardiya oluştur / güncelle | `ADMIN`, `SHIFT_SUPERVISOR` |
| `DELETE /api/shifts/{id}` | Vardiya sil | `ADMIN` |
| `GET /api/checkpoints`, `GET /api/checkpoints/{id}` | Kontrol noktalarını listele / görüntüle | Giriş yapmış kullanıcı |
| `POST /api/checkpoints`, `PUT /api/checkpoints/{id}` | Nokta oluştur / güncelle | `ADMIN`, `SHIFT_SUPERVISOR` |
| `PATCH /api/checkpoints/{id}/active` | Noktayı aktif/pasif yap (`{"active": true}`) | `ADMIN`, `SHIFT_SUPERVISOR` |
| `DELETE /api/checkpoints/{id}` | Nokta sil | `ADMIN` |
| `GET /api/patrol-logs` | Devriye kayıtlarını listele | Giriş yapmış kullanıcı |
| `POST /api/patrol-logs` | Oturum açmış kullanıcı adına kayıt ekle | Giriş yapmış kullanıcı |
| `GET /api/incidents` | Olayları listele | Giriş yapmış kullanıcı |
| `POST /api/incidents` | Olay bildir | Giriş yapmış kullanıcı |
| `PATCH /api/incidents/{id}/status` | Olay durumunu güncelle | `ADMIN`, `SHIFT_SUPERVISOR` |

Olay kategorileri: `SECURITY_BREACH`, `EQUIPMENT_FAILURE`, `DELAY`, `OTHER`. Öncelikler: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`. Durumlar: `OPEN`, `IN_PROGRESS`, `RESOLVED`.

Örnek giriş isteği:

```shell
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}'
```

## Mimari

Kod katmanlara göre düzenlenmiştir (`com.shiftops`):

| Paket | Sorumluluk |
|---|---|
| `entity` | JPA domain modelleri (`User`, `Shift`, `ShiftAssignment`, `Checkpoint`, `PatrolLog`, `Incident`) ve durum enum'ları |
| `repository` | Spring Data JPA veri erişim arayüzleri |
| `dto` | API sözleşmeleri; entity nesneleri doğrudan dışarı açılmaz |
| `service` | İş kuralları |
| `controller` | REST uçları ve `@PreAuthorize` yetki kuralları |
| `security` | BCrypt, JWT üretimi/doğrulaması, filtre zinciri |
| `initializer` | Geliştirme/test için başlangıç verisi |

Web arayüzü `src/main/resources/static` altında, derleme gerektirmeyen düz HTML/CSS/JS olarak bulunur ve uygulamayla birlikte sunulur.

## Yapılandırma ve profiller

| Profil | Veritabanı | Şema | Not |
|---|---|---|---|
| `dev` (varsayılan) | H2 (bellekte) | `update` | Seed verisi yüklenir, H2 konsolu açıktır |
| `postgres` | PostgreSQL | `update` | Yerel PostgreSQL ile geliştirme |
| `prod` | PostgreSQL | `validate` | Seed verisi devre dışı, `JWT_SECRET` zorunlu |
| `test` | H2 | `create-drop` | Test çalıştırmaları |

PostgreSQL ile başlatmak için `shiftops` veritabanını oluşturup ortam değişkenlerini ayarlayın:

```powershell
$env:SPRING_PROFILES_ACTIVE = "postgres"
$env:DB_URL = "jdbc:postgresql://localhost:5432/shiftops"
$env:DB_USERNAME = "shiftops"
$env:DB_PASSWORD = "shiftops"
mvn spring-boot:run
```

| Ortam değişkeni | Açıklama |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Veritabanı bağlantısı (`prod` için zorunlu) |
| `JWT_SECRET` | En az 32 karakterlik rastgele değer (`prod` için zorunlu) |
| `JWT_EXPIRATION_SECONDS` | Token süresi, varsayılan `1800` |
| `SERVER_PORT` | Sunucu portu, varsayılan `8080` |

H2 konsolu yalnızca geliştirme profilinde `http://localhost:8080/h2-console` adresindedir (JDBC URL: `jdbc:h2:mem:shiftops`, kullanıcı: `sa`, parola: boş).

## Yol haritası

- [x] Maven/Spring Boot iskeleti, domain modelleri, H2 ve PostgreSQL yapılandırması
- [x] Tekrar ekleme yapmayan seed yükleyicisi
- [x] JWT/rol yetkilendirmesi, REST DTO/controller/service katmanları
- [x] Operasyon paneli (vardiya, nokta, devriye, olay)
- [ ] Flyway/Liquibase ile şema migration'ları (`prod` öncesi gerekli)
- [ ] Controller ve servis katmanı için birim/entegrasyon testleri
- [ ] Vardiyalara personel atama ekranı (`ShiftAssignment` modeli hazır)
- [ ] Vardiya ve olay kayıtlarında sayfalama ve arama
