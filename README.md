# CepRaf AI

Android için Kotlin ile geliştirilmiş; **Firebase Firestore** tabanlı kitap vitrini, canlı döviz kuru destekli fiyatlandırma, çok katmanlı favori yönetimi, dinamik liste filtreleme ve sipariş geçmişi takibi sunan mobil uygulama.

## 1. Proje Özeti ve Kapsam

CepRaf AI; stoktaki kitapların listelenmesi, kullanıcı etkileşimleriyle favori durumlarının kalıcı tutulması, detay ekranı ile ana vitrin arasında durum senkronizasyonu sağlanması ve geçmiş siparişlerin görüntülenmesi için geliştirilmiştir. Uygulama, adaptör seviyesinde filtreleme (`BookAdapter.applyCeprafFilter`) ve kanca/yardımcı katmanı (`CepRafFeatureHook`) ile arayüz tutarlılığını korur.

## 2. Temel Özellikler

- **Stok Odaklı Katalog ve Canlı Kur:** `HomeActivity` üzerinden Firestore verileri çekilir; stok durumu `StockGuard` ile doğrulanır ve TL tutarlarının yanında `ApiClient` üzerinden alınan kur ile yaklaşık USD karşılığı gösterilir.
- **Favoriler Filtresi ve Boş Durum Yönetimi:** Üst çubuktaki **Favoriler** filtresi aktifken yalnızca favori eşleşmeleri gösterilir; eşleşme yoksa alt navigasyon çubuğunun düzeni bozulmadan *Favori listesi boş* uyarısı sunulur.
- **Çift Yönlü Favori Ekleme / Çıkarma:** Kitap kartına uzun basma veya `BookDetailActivity` içindeki aksiyon butonu üzerinden favori durumu değiştirilebilir.
- **Yerel + Bulut Senkronizasyonu:** `FavoritesManager` (`cepraf_favorites_prefs`) ile `cepraf_fav_titles` önbelleği birlikte kullanılarak ID ve başlık bazlı eşleştirme yapılır.
- **Sipariş Geçmişi (`OrdersActivity`):** Kullanıcının Firestore `orders` koleksiyonundaki kayıtları ayrı bir aktivitede listelenir.
- **Ek Modüller:** Sepet yönetimi (`CartActivity`, `CartManager`), AI asistan (`AiAssistantActivity`), profil (`ProfileActivity`), kimlik doğrulama (`LoginActivity`, `RegisterActivity`) ve yönetim paneli (`AdminActivity`).

## 3. Mimari ve Dosya Yapısı

```text
app/src/main/java/com/cepraf/ai/
├── adapter/
│   ├── BookAdapter.kt          # Orijinal liste yedeği ve applyCeprafFilter()
│   └── CartAdapter.kt          # Sepet öğeleri adaptörü
├── data/
│   └── FavoritesManager.kt     # cepraf_favorites_prefs ve Firestore senkronu
├── model/
│   └── Models.kt               # Book ve ilgili veri modelleri
├── network/
│   └── ApiClient.kt            # Döviz kuru istemcisi
├── ui/
│   ├── HomeActivity.kt         # Vitrin, BOOK intent aktarımı, onResume yenileme
│   ├── BookDetailActivity.kt   # Detay görünümü ve favori butonu entegrasyonu
│   ├── OrdersActivity.kt       # Kullanıcı sipariş geçmişi ekranı
│   ├── CartActivity.kt         # Sepet ekranı
│   ├── ProfileActivity.kt      # Kullanıcı profili
│   ├── AiAssistantActivity.kt  # AI asistan ekranı
│   ├── AdminActivity.kt        # Yönetim/stok ekranı
│   ├── LoginActivity.kt        # Giriş ekranı
│   └── RegisterActivity.kt     # Kayıt ekranı
└── utils/
    ├── CepRafFeatureHook.kt    # Filtre kancası, başlık/ID eşleştirme, onResume tazeleme
    ├── CartManager.kt          # Sepet işlemleri
    ├── StockGuard.kt           # Stok rozeti ve filtre kontrolü
    └── AccountOrderHelper.kt   # Sipariş yardımcı metotları
```

## 4. Veri Akışı ve Teknik Çözümler

- **Intent ve Kimlik Eşleştirme:** `HomeActivity` detay ekranına `BOOK` nesnesi gönderir; `BookDetailActivity` yansıma/alan okuma ile `id` ve `title` değerlerini çıkarıp `CepRafFeatureHook.attachDetailFavoriteButton` ile bağlar.
- **Hayalet Boşluk ve Kart Sızıntısının Giderilmesi:** Yalnızca `View.GONE` / `height = 0` yaklaşımı `RecyclerView` geri dönüşümü ve dekorasyonları nedeniyle boşluk/diğer kart sızıntısı üretmiştir. Bunun yerine `BookAdapter` içinde orijinal liste korunarak `applyCeprafFilter(query, onlyFavorites, matchers)` üzerinden doğrudan veri kümesi filtrelenmiştir.
- **Geri Dönüşte Durum Tutarlılığı:** Favoriden çıkarma işleminde hem `cepraf_fav_titles` hem `cepraf_favorites_prefs` temizlenir; `HomeActivity.onResume()` içinde `CepRafFeatureHook.refreshOnResume(this)` çağrılarak sekmeyi kapatıp açmadan liste güncellenir.

## 5. Kurulum, Derleme ve Test

```bash
git clone [https://github.com/uluumut/CepRafAI.git](https://github.com/uluumut/CepRafAI.git)
cd CepRafAI
./gradlew assembleDebug
```

- **Çevrimdışı Gradle derlemesi:** `sh gradlew assembleDebug --offline`
- **Doğrulama senaryosu:** Detaydan favori ekle -> `Favoriler ✓` ile yalnızca seçili kitapların kaldığını doğrula -> detaydan çıkarıp geri dönünce listenin otomatik güncellendiğini kontrol et.

## 6. Güvenlik ve Depo Notları

- Depo şu anda **private** olarak barındırılmaktadır.
- `app/google-services.json` Firebase yapılandırmasını içerir; repo **public** yapılacaksa geçmişten temizlenmeli ve `.gitignore` kapsamına alınmalıdır.
