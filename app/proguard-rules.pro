# =====================================================================
#  R8 (kod küçültme ve karartma) kuralları - yalnızca yayın (release) derlemesi
#  Room, WorkManager, Retrofit, Gson, Glide ve Firebase kendi kurallarını
#  kütüphanenin içinde getirir; burada yalnızca projeye özel istisnalar durur.
# =====================================================================

# Kilitlenme raporlarında satır numaraları okunabilsin (eşleme dosyası pakete eklenir)
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# --- Gson ile eşlenen modeller ---
# Alan adları JSON'daki adların kendisidir (@SerializedName yok). Karartılırsa veri sessizce
# boş gelir. Buraya giren sınıflara yeni bir JSON modeli eklenince o da yazılmalıdır.

# Yarışma soruları (sual.json) ve günün hadisi
-keep class com.islamyolu.app.Entity.Question { <fields>; <init>(...); }
-keep enum com.islamyolu.app.Entity.SoruTip { *; }
-keep class com.islamyolu.app.Entity.Hadis { <fields>; <init>(...); }

# Namaz vakitleri: ülke ve şehir listeleri
-keep class com.islamyolu.app.prayertimes.remote.CountriesResponse { <fields>; <init>(...); }
-keep class com.islamyolu.app.prayertimes.remote.CountriesResponse$* { <fields>; <init>(...); }
-keep class com.islamyolu.app.prayertimes.remote.PlacesResponse { <fields>; <init>(...); }
-keep class com.islamyolu.app.prayertimes.remote.PlacesResponse$* { <fields>; <init>(...); }

# İbadet yazıları (ibadet.json)
-keep class com.islamyolu.app.ibadet.content.IbadetContent { <fields>; <init>(...); }
-keep class com.islamyolu.app.ibadet.content.IbadetContent$* { <fields>; <init>(...); }

# Zekât yedek dosyası: eski sürümlerde alınan yedekler açılabilmeli
-keep class com.islamyolu.app.zekat.ZekatBackup$* { <fields>; <init>(...); }

# Dini günler ve hava durumu (@SerializedName var; kurucular ve iç sınıflar korunur)
-keep class com.islamyolu.app.islamicDays.IslamicDayResponse { <fields>; <init>(...); }
-keep class com.islamyolu.app.weather.WeatherData { <fields>; <init>(...); }
-keep class com.islamyolu.app.weather.WeatherData$* { <fields>; <init>(...); }
-keep class com.islamyolu.app.weather.GeocodingResponse { <fields>; <init>(...); }
-keep class com.islamyolu.app.weather.GeocodingResponse$* { <fields>; <init>(...); }

# --- Hicri takvim (ummalqura-calendar) ---
# Takvim tablosunu ve ay adlarını kendi paket/sınıf adıyla yükler; kendi R8 kuralı yoktur
-keep class com.github.msarhan.ummalqura.calendar.** { *; }
