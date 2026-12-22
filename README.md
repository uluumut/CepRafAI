# CepRaf AI

Android için geliştirilmiş, **Firebase Firestore** tabanlı kitap vitrin, canlı döviz kuru destekli fiyatlandırma, favori yönetimi ve sipariş takip uygulaması.

## Özellikler

- **Kitap Kataloğu ve Canlı Kur:** Stoktaki kitapları listeler; TL fiyatlarının yanında güncel kur bilgisiyle yaklaşık USD karşılığını gösterir.
- **Arama ve Favoriler Filtresi:** Kitap adı veya yazara göre anlık arama yapılabilir. **Favoriler** filtresi açıkken yalnızca favoriye eklenen kitaplar listelenir; liste boşsa *Favori listesi boş* mesajı gösterilir.
- **Favorilere Ekleme / Çıkarma:** Karttan uzun basma veya `BookDetailActivity` üzerinden `FavoritesManager` (`cepraf_favorites_prefs`) ve `cepraf_fav_titles` ile yerel/Firestore senkronizasyonu.
- **Sepet ve Sipariş Geçmişi:** `CartActivity` ve `OrdersActivity` üzerinden sepet ve sipariş takibi.
- **Stok Kontrolü:** `StockGuard` ile stok rozetleri ve stoksuz ürünlerin filtrelenmesi.
- **AI Asistan ve Yönetim:** `AiAssistantActivity` ve `AdminActivity`.

## Kurulum

```bash
git clone [https://github.com/uluumut/CepRafAI.git](https://github.com/uluumut/CepRafAI.git)
cd CepRafAI
./gradlew assembleDebug
```

## Not

Bu depo **private** olarak açılmıştır; ileride **public** yapılacaksa `app/google-services.json` dosyasını geçmişten temizleyip `.gitignore` içine ekleyin.
