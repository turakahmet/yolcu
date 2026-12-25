package com.islamyolu.app.Utils;

public class APIUrl {
    public static final String API_BASE_URL = "https://turakahmet.github.io/";//github link
    /** Namaz vakitleri v2 verisi (countries.json, places/, times/). Sonu "/" ile bitmeli. */
    public static final String PRAYER_TIMES_BASE_URL = "https://turakahmet.github.io/yolcu/v2/";
    /** İbadet yazıları (yapılandırılmış, sürümlü). Eski uygulama sürümleri temp_card/txt dosyalarını okur. */
    public static final String IBADET_CONTENT_URL = "https://raw.githubusercontent.com/turakahmet/yolcu-db/refs/heads/main/ibadet/v1/ibadet.json";
    /** Diyanet'in dini günler listesi */
    public static final String RELIGIOUS_DAYS_URL = API_BASE_URL + "yolcu-db/importantDays.json";
    public static final String API_TEMP_BASE_URL = "https://raw.githubusercontent.com/turakahmet/yolcu-db/refs/heads/main/temp_card/txt/";//github link
//    public static final String API_BASE_URL = "http://10.0.4.24:8082/";//TTK ağına bağlı olunca acilacak olan
//  public static final String API_BASE_URL = "http://10.0.2.2:8082/";//local test
}
