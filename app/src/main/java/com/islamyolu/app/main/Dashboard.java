package com.islamyolu.app.main;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.Layout;
import android.transition.ChangeBounds;
import android.transition.Fade;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.view.animation.PathInterpolator;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.widget.ImageViewCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.google.android.material.card.MaterialCardView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.islamyolu.app.Entity.Hadis;
import com.islamyolu.app.R;
import com.islamyolu.app.Rozet.Badge;
import com.islamyolu.app.Service.BadgeService;
import com.islamyolu.app.preferences.AppPreferences;
import com.islamyolu.app.preferences.WeatherPreferences;
import com.islamyolu.app.databinding.FragmentDashboardBinding;
import com.islamyolu.app.islamicDays.IslamicDayActivity;
import com.islamyolu.app.prayertimes.ui.PrayerTimesViewModel;
import com.islamyolu.app.weather.WeatherData;
import com.islamyolu.app.weather.WeatherIcon;
import com.islamyolu.app.weather.WeatherLocation;
import com.islamyolu.app.weather.WeatherService;
import com.islamyolu.app.weather.WeatherUpdateScheduler;
import com.islamyolu.app.Service.NetworkServiceUtil;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Dashboard extends Fragment {


    private View erkekCardView, kizCardView, rozetBasari;
    private CardView duaCardView;
    private FragmentDashboardBinding binding;
    private BadgeService badgeService;
    private TextView erkekBebekLabel, kizBebekLabel;
    private TextView badgeName, hadisBilgi, hadisGiris, hadisMetin;
    private TextView badgeDescription;
    private TextView weatherTemp, weatherDesc, dahaFazla;
    /** Hava durumunun şehri (başlıkta gösterilir; burada yalnızca hata metninde geçer) */
    private String weatherCity = "";
    /** Gösterilen hadis: ekranda kısaltılmış olsa da paylaşımda tamamı kullanılır */
    @Nullable private Hadis currentHadis;
    private ImageView badgeIcon, weatherIcon;
    private ProgressBar badgeProgress;
    private TextView badgeProgressText;
    private ImageButton eBabyRefresh, kBabyRefresh, wheatherRefresh, hadisYenile, hadisPaylas;
    private Dialog mDialog;
    private String eisimAnlami, kisimAnlami;
    private View weatherFrame, weatherPanel;
    /** Hissedilen / Nem / Rüzgar sığmazsa bugünün altına indirir */
    private WeatherStatsLayout weatherStatsLayout;
    /** Hadis kartı kapalıyken görünen satırlar */
    private static final int HADITH_INTRO_LINES = 3;
    private static final int HADITH_BODY_LINES = 5;
    private boolean acikMi = false;
    /** Hava konumu çözümleme (Geocoder/ağ) ana thread dışında */
    private final ExecutorService weatherExecutor = Executors.newSingleThreadExecutor();
    /**
     * Saatlik arka plan işi veya widget yeni hava verisi kaydedince kart kayıtlı veriden yenilenir
     * (ağ isteği atılmaz).
     */
    private final SharedPreferences.OnSharedPreferenceChangeListener weatherDataListener = (prefs, key) -> {
        if (WeatherPreferences.isDataKey(key) && binding != null && isAdded()) {
            initializeWeather(binding.getRoot(), requireContext(), WeatherRefresh.CACHE_ONLY);
        }
    };

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        View root = binding.getRoot();
        initializeViews(root);
        initializeServices(root.getContext());
        initializeBadgeList();
        initializeNames();
        initializeHadis(root.getContext());


        buttonClicker();
        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Hava kartının şehri: seçili namaz vakti şehri (MainActivity ile aynı ViewModel)
        new ViewModelProvider(requireActivity()).get(PrayerTimesViewModel.class).getState()
                .observe(getViewLifecycleOwner(), state -> weatherCity = state.selection != null
                        ? state.selection.getCityName()
                        : getString(R.string.prayer_choose_city));
    }

    /**
     * Ekran her görünür olduğunda (ilk açılış, şehir seçiminden/ayarlardan dönüş) hava kartı kayıttan
     * çizilir; son güncellemeden 1 saat geçtiyse arka planda yenilenir. Gelen veri dinleyiciyle yansır.
     */
    @Override
    public void onStart() {
        super.onStart();
        AppPreferences.from(requireContext()).weather().registerListener(weatherDataListener);
        if (binding != null) {
            initializeWeather(binding.getRoot(), requireContext(), WeatherRefresh.IF_STALE);
        }
    }

    @Override
    public void onStop() {
        AppPreferences.from(requireContext()).weather().unregisterListener(weatherDataListener);
        super.onStop();
    }

    @Override
    public void onDestroy() {
        weatherExecutor.shutdownNow();
        super.onDestroy();
    }

    private void initializeHadis(Context context) {
        List<Hadis> hadisList = loadHadisListFromAssets(context);
        if (hadisList != null && !hadisList.isEmpty()) {
            Hadis randomHadis = getRandomHadis(hadisList);
            currentHadis = randomHadis;
            HadithText text = HadithText.of(randomHadis.getMetin());
            hadisGiris.setText(text.intro);
            hadisGiris.setVisibility(text.intro.isEmpty() ? View.GONE : View.VISIBLE);
            hadisMetin.setText(text.body);
            hadisBilgi.setText(randomHadis.getAltBilgi());
            applyHadithState();
        }
    }

    /** Kartın açık/kapalı hâli. Metin zaten sığıyorsa "Devamını oku" gösterilmez. */
    private void applyHadithState() {
        hadisGiris.setMaxLines(acikMi ? Integer.MAX_VALUE : HADITH_INTRO_LINES);
        hadisMetin.setMaxLines(acikMi ? Integer.MAX_VALUE : HADITH_BODY_LINES);
        dahaFazla.setText(acikMi ? R.string.home_hadith_less : R.string.home_hadith_more);
        updateHadithButton();
    }

    private void updateHadithButton() {
        // Kısaltma olup olmadığı yerleşimden sonra belli olur
        hadisMetin.post(() -> {
            if (binding != null) {
                boolean expandable = acikMi || isShortened(hadisGiris) || isShortened(hadisMetin);
                dahaFazla.setVisibility(expandable ? View.VISIBLE : View.GONE);
                duaCardView.setClickable(expandable);
            }
        });
    }

    private static boolean isShortened(TextView view) {
        Layout layout = view.getLayout();
        return view.getVisibility() == View.VISIBLE && layout != null && layout.getLineCount() > 0
                && layout.getEllipsisCount(layout.getLineCount() - 1) > 0;
    }

    /** Hava kartının nasıl yenileneceği */
    private enum WeatherRefresh {
        /** Yalnızca kayıtlı veri çizilir (yeni veri kaydedildi bildirimi) */
        CACHE_ONLY,
        /** Kayıtlı veri çizilir; son güncellemeden 1 saat geçtiyse arka plan işi istenir */
        IF_STALE,
        /** Kullanıcı yenile düğmesine bastı: hemen sunucudan istenir */
        FORCE
    }

    /**
     * Hava kartı çevrim dışı önceliklidir: son kayıtlı veri hemen gösterilir. Open-Meteo ücretsiz
     * olduğundan ekran kendisi istek atmaz; 1 saat dolduysa tek bir arka plan işi istenir (aynı anda
     * sırada olan iş varsa yenisi eklenmez), gelen veri tercih dinleyicisiyle karta yansır.
     * Konum (seçili şehir → cihaz konumu) arka planda çözümlenir; Geocoder/ağ ana thread'i bekletmez.
     */
    private void initializeWeather(View root, Context context, WeatherRefresh refresh) {
        WeatherService weatherService = new WeatherService(context.getApplicationContext());
        weatherExecutor.execute(() -> {
            WeatherLocation location = weatherService.resolveLocation();
            WeatherData cached = location != null ? weatherService.getCached(location) : null;
            root.post(() -> loadWeather(root, weatherService, location, cached, refresh));
        });
    }

    private void loadWeather(View root, WeatherService weatherService, @Nullable WeatherLocation location,
                             @Nullable WeatherData cached, WeatherRefresh refresh) {
        if (binding == null || !isAdded()) {
            return; // ekran kapandı
        }
        if (location == null) {
            // Şehir seçilmedi, konum da yok: "konum bekleniyor"; konum/şehir gelince iş kartı yeniler
            weatherPanel.setVisibility(View.VISIBLE);
            weatherFrame.setVisibility(View.INVISIBLE);
            return;
        }
        weatherPanel.setVisibility(View.GONE);
        weatherFrame.setVisibility(View.VISIBLE);
        if (refresh != WeatherRefresh.FORCE) {
            if (cached != null) {
                showWeather(root, cached);
            } else if (!NetworkServiceUtil.isConnected(requireContext())) {
                // Hiç kayıtlı veri yok ve internet yok (ör. ilk açılış)
                weatherDesc.setText(getString(R.string.weather_unavailable, weatherCity));
            }
            if (refresh == WeatherRefresh.IF_STALE) {
                WeatherUpdateScheduler.refreshIfStale(requireContext(), location);
            }
            return;
        }
        weatherService.load(location.getLatitude(), location.getLongitude(), WeatherService.MAX_AGE_FORCE,
                new WeatherService.WeatherCallback() {
            @Override
            public void onSuccess(WeatherData weatherData) {
                // Yanıt geldiğinde ekran kapanmış olabilir
                if (binding == null || !isAdded()) {
                    return;
                }
                showWeather(root, weatherData);
            }

            @Override
            public void onError(String error) {
                // Hiç kayıtlı veri yok ve indirilemedi (ör. ilk açılış, internet yok)
                Log.w("WeatherService", "Hava durumu alınamadı: " + error);
                if (binding != null && isAdded()) {
                    weatherDesc.setText(getString(R.string.weather_unavailable, weatherCity));
                }
            }
        });
    }

    private void showWeather(View root, WeatherData weatherData) {
        WeatherData.CurrentWeather current = weatherData.getCurrentWeather();
        if (current != null) {
            weatherTemp.setText(formatTemp(current.getTemperature()));
            weatherIcon.setImageResource(WeatherIcon.getWeatherIconResource(current.getWeatherCode(), current.isDay()));
            weatherDesc.setText(weatherData.getWeatherDescriptionRes());
            Double feels = current.getApparentTemperature();
            Integer humidity = current.getHumidity();
            Double wind = current.getWindSpeed();
            setStatValue(root, R.id.weather_stat_feels, feels != null ? formatTempWhole(feels) : null);
            setStatValue(root, R.id.weather_stat_humidity,
                    humidity != null ? getString(R.string.weather_humidity_format, humidity) : null);
            setStatValue(root, R.id.weather_stat_wind,
                    wind != null ? getString(R.string.weather_wind_format, wind) : null);
            // Yeni değerler daha geniş olabilir: yan yana sığıyor mu yeniden bak
            weatherStatsLayout.update();
        }

        WeatherData.DailyWeatherForecast forecast = weatherData.getDaily();
        if (forecast == null || forecast.getDates() == null || forecast.getWeatherCodes() == null
                || forecast.getMaxTemperatures() == null) {
            return;
        }
        List<String> days = forecast.getDates();
        List<Integer> codes = forecast.getWeatherCodes();
        List<Double> temps = forecast.getMaxTemperatures();
        int size = Math.min(days.size(), Math.min(codes.size(), temps.size()));
        // Bugünden sonraki günler (kayıtlı veri birkaç gün eskiyse geçmiş günler atlanır)
        LocalDate today = LocalDate.now();
        int cell = 0;
        for (int i = 0; i < size && cell < FORECAST_CELLS.length; i++) {
            LocalDate date = parseDate(days.get(i));
            if (date == null || !date.isAfter(today)) {
                continue;
            }
            View cellView = root.findViewById(FORECAST_CELLS[cell++]);
            ((TextView) cellView.findViewById(R.id.forecast_day))
                    .setText(date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.getDefault()));
            ((ImageView) cellView.findViewById(R.id.forecast_icon))
                    .setImageResource(WeatherIcon.getWeatherIconResource(codes.get(i), true));
            ((TextView) cellView.findViewById(R.id.forecast_temp)).setText(formatTempWhole(temps.get(i)));
        }
    }

    /** Hissedilen / Nem / Rüzgar hücresinin etiketini bir kez yazar (initializeViews). */
    private static void bindStat(View root, int cellId, int labelRes) {
        ((TextView) root.findViewById(cellId).findViewById(R.id.weather_stat_label)).setText(labelRes);
    }

    /** Değer yoksa (eski kayıt) yer tutucu "—" gösterilir */
    private void setStatValue(View root, int cellId, @Nullable String value) {
        TextView view = root.findViewById(cellId).findViewById(R.id.weather_stat_value);
        view.setText(value != null ? value : getString(R.string.weather_temp_placeholder));
    }
    /** 5 günlük tahmin hücreleri (item_weather_forecast_day) */
    private static final int[] FORECAST_CELLS = {
            R.id.weather_day_cell_1, R.id.weather_day_cell_2, R.id.weather_day_cell_3,
            R.id.weather_day_cell_4, R.id.weather_day_cell_5
    };

    /** Anlık sıcaklık tek ondalıkla, uygulama diline göre: "18,4°" / "18.4°" */
    private String formatTemp(double celsius) {
        return getString(R.string.weather_temp_format, celsius);
    }

    /** Hissedilen ve 5 günlük tahmin tam sayıya yuvarlanır: "3°" (sade görünüm; -0,4 → "0°") */
    private String formatTempWhole(double celsius) {
        return getString(R.string.weather_temp_whole_format, (int) Math.round(celsius));
    }

    /** "2026-11-06" → tarih; okunamazsa null */
    @Nullable
    private static LocalDate parseDate(String isoDate) {
        try {
            return LocalDate.parse(isoDate);
        } catch (DateTimeParseException e) {
            Log.w("WeatherService", "Tahmin tarihi okunamadı: " + isoDate, e);
            return null;
        }
    }

    private void initializeNames() {
        eBabyRefreshClick();
        kBabyRefreshClick();
    }

    /** Rozet kartı: listede kazanılmamış ilk rozet (sabit bir hedef) ve toplam ilerleme */
    private void initializeBadgeList() {
        List<Badge> remaining = badgeService.getDisableBadges();
        if (remaining.isEmpty()) {
            // Kazanılmamış rozet kalmadı: boş/yer tutucu kart gösterme
            rozetBasari.setVisibility(View.GONE);
            return;
        }
        Badge next = remaining.get(0);
        badgeName.setText(next.getBadgeType().getLabel());
        badgeDescription.setText(next.getBadgeType().getDescription());
        badgeIcon.setImageResource(next.getBadgeType().getIconResId());
        int total = badgeService.getBadges().size();
        int earned = total - remaining.size();
        badgeProgress.setMax(total);
        badgeProgress.setProgress(earned);
        badgeProgressText.setText(getString(R.string.home_badge_progress, earned, total));
        rozetBasari.setVisibility(View.VISIBLE);
    }

    private void initializeServices(Context context) {
        badgeService = new BadgeService(context);
    }

    private void buttonClicker() {
        rozetBasari.setOnClickListener(v -> openScreen(R.id.nav_rozet));
        dahaFazla.setOnClickListener(v -> dahaFazlaClick());
        eBabyRefresh.setOnClickListener(v -> eBabyRefreshClick());
        kBabyRefresh.setOnClickListener(v -> kBabyRefreshClick());
        erkekCardView.setOnClickListener(v -> eCardViewPopup());
        kizCardView.setOnClickListener(v -> kCardViewPopup());
        wheatherRefresh.setOnClickListener(v -> wheatherRefreshClick());
        duaCardView.setOnClickListener(v -> dahaFazlaClick());
        hadisYenile.setOnClickListener(v -> hadisYenileClick());
        hadisPaylas.setOnClickListener(v -> hadisPaylasClick());
    }

    private void hadisPaylasClick() {
        if (currentHadis == null) {
            return;
        }
        // 1. LayoutInflater ile özel layout'u yükle
        LayoutInflater inflater = LayoutInflater.from(getContext());
        View shareView = inflater.inflate(R.layout.ibadet_share_card, new FrameLayout(requireContext()), false);

        // 2. Verileri layout içine doldur
        TextView rivayet = shareView.findViewById(R.id.shareBaslik);
        TextView hadis = shareView.findViewById(R.id.shareAciklama);
        ImageView ivImage = shareView.findViewById(R.id.shareImage);
        ivImage.setVisibility(View.GONE);

        String formattedText = getString(R.string.hadis_format, getString(R.string.hadis_header), currentHadis.getAltBilgi());
        rivayet.setText(formattedText);
        hadis.setText(currentHadis.getMetin());

        // 3. Ölçülmeyen view'dan bitmap al (önce ölç!)
        DisplayMetrics displayMetrics = requireContext().getResources().getDisplayMetrics();
        int width = displayMetrics.widthPixels;  // ekran genişliği
        int height = displayMetrics.heightPixels; // ekran yüksekliği

// View'i ölç ve yerleştir
        shareView.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.AT_MOST)
        );
        shareView.layout(0, 0, shareView.getMeasuredWidth(), shareView.getMeasuredHeight());

        Bitmap bitmap = Bitmap.createBitmap(shareView.getMeasuredWidth(), shareView.getMeasuredHeight(), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        shareView.draw(canvas);

        // 4. Bitmap'i paylaş
        try {
            File file = new File(requireContext().getCacheDir(), "islamyolu.png");
            FileOutputStream out = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            out.flush();
            out.close();

            Uri uri = FileProvider.getUriForFile(requireContext(),
                    requireContext().getPackageName() + ".fileprovider", file);

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            shareIntent.setType("image/png");
            shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
            requireContext().startActivity(Intent.createChooser(shareIntent, "Paylaş"));

        } catch (IOException e) {
            Log.d("CardAdapter", "Hata oluştu:" + e.getMessage());
        }
    }

    private void hadisYenileClick() {
        initializeHadis(getContext());

    }

    /** Hadis kartı açılıp kapanırken kartın ve altındaki panellerin kayma süresi */
    private static final long HADIS_TOGGLE_DURATION_MS = 300;

    private void dahaFazlaClick() {
        // Kök, kartların ortak üst katmanı: kart büyürken/küçülürken altındaki kısayol ve rozet
        // panelleri de aynı anda yumuşakça kayar (yalnızca kart kök olunca alttakiler bir anda atlıyordu).
        // Boyut değişimi ve düğmelerin belirmesi birlikte çalışır; ardışık AutoTransition'daki bekleme yok.
        ViewGroup sceneRoot = (ViewGroup) duaCardView.getParent();
        TransitionSet transition = new TransitionSet()
                .setOrdering(TransitionSet.ORDERING_TOGETHER)
                .addTransition(new ChangeBounds())
                .addTransition(new Fade())
                .setDuration(HADIS_TOGGLE_DURATION_MS)
                .setInterpolator(new PathInterpolator(0.4f, 0f, 0.2f, 1f));
        TransitionManager.beginDelayedTransition(sceneRoot, transition);

        acikMi = !acikMi;
        applyHadithState();
    }

    private void wheatherRefreshClick() {
        initializeWeather(binding.getRoot(), requireContext(), WeatherRefresh.FORCE);
    }

    private void kCardViewPopup() {
        // Yeni bir Dialog oluştur
        mDialog = new Dialog(requireContext());
        Objects.requireNonNull(mDialog.getWindow()).setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        // custom_popup.xml layoutunu dialog'a yükle
        mDialog.setContentView(R.layout.isim_info_popup);
        // Dialog dışına tıklanıldığında kapansın
        mDialog.setCancelable(true);
        Button closeButton = mDialog.findViewById(R.id.closeButton);
        ImageView image = mDialog.findViewById(R.id.imagePopUp);
        image.setImageResource(R.drawable.k_baby);

        TextView text = mDialog.findViewById(R.id.hintPopUpTextHeader);

        String metin = getString(R.string.isim_aciklama,
                kizBebekLabel.getText(),
                getString(R.string.isimtagAnlam),
                kisimAnlami);
        text.setText(metin);

        closeButton.setOnClickListener(view -> mDialog.dismiss());
        mDialog.show();
    }

    private void eCardViewPopup() {
        // Yeni bir Dialog oluştur
        mDialog = new Dialog(requireContext());
        Objects.requireNonNull(mDialog.getWindow()).setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        // custom_popup.xml layoutunu dialog'a yükle
        mDialog.setContentView(R.layout.isim_info_popup);
        // Dialog dışına tıklanıldığında kapansın
        mDialog.setCancelable(true);
        Button closeButton = mDialog.findViewById(R.id.closeButton);
        ImageView image = mDialog.findViewById(R.id.imagePopUp);
        image.setImageResource(R.drawable.e_baby);

        TextView text = mDialog.findViewById(R.id.hintPopUpTextHeader);
        String metin = getString(R.string.isim_aciklama,
                erkekBebekLabel.getText(),
                getString(R.string.isimtagAnlam),
                eisimAnlami);
        text.setText(metin);

        closeButton.setOnClickListener(view -> mDialog.dismiss());
        mDialog.show();
    }

    private void kBabyRefreshClick() {
        String[] kbabyNames = getResources().getStringArray(R.array.kbebek_isim);
        Random kRandom = new Random();
        int kRandomIndex = kRandom.nextInt(kbabyNames.length);
        String kRandomName = kbabyNames[kRandomIndex];
        String[] parcalar = kRandomName.split("#", 2); // Sadece 2 parçaya ayır
        if (parcalar.length == 2) {
            String isim = parcalar[0].trim();
            String anlam = parcalar[1].trim();
            // Uzun isim satır kaydırır; uzun anlam kartta kısalır, dokununca tamamı açılır
            kizBebekLabel.setText(isim);
            kisimAnlami = anlam;
            ((TextView) kizCardView.findViewById(R.id.name_card_meaning)).setText(anlam);
        }
    }

    private void eBabyRefreshClick() {
        String[] ebabyNames = getResources().getStringArray(R.array.ebebek_isim);
        Random eRandom = new Random();
        int eRandomIndex = eRandom.nextInt(ebabyNames.length);
        String eRandomName = ebabyNames[eRandomIndex];
        String[] parcalar = eRandomName.split("#", 2); // Sadece 2 parçaya ayır

        if (parcalar.length == 2) {
            String isim = parcalar[0].trim();
            String anlam = parcalar[1].trim();
            // Uzun isim satır kaydırır; uzun anlam kartta kısalır, dokununca tamamı açılır
            erkekBebekLabel.setText(isim);
            eisimAnlami = anlam;
            ((TextView) erkekCardView.findViewById(R.id.name_card_meaning)).setText(anlam);
        }
    }

    private List<Hadis> loadHadisListFromAssets(Context context) {
        try {
            AssetManager assetManager = context.getAssets();
            InputStream inputStream = assetManager.open("hadisler.json");
            InputStreamReader reader = new InputStreamReader(inputStream);

            Type listType = new TypeToken<List<Hadis>>() {
            }.getType();
            return new Gson().fromJson(reader, listType);

        } catch (Exception e) {
            Log.e("HadisJsonParser", "Hata oluştu", e);
            return null;
        }
    }

    private Hadis getRandomHadis(List<Hadis> hadisList) {
        Random random = new Random();
        int index = random.nextInt(hadisList.size());
        return hadisList.get(index);
    }

    /** Menüdeki bir ekranı açar (hızlı erişim, yarışma ve rozet kartları) */
    private void openScreen(int destinationId) {
        NavController navController = NavHostFragment.findNavController(this);
        NavOptions options = new NavOptions.Builder()
                .setLaunchSingleTop(true)
                .setPopUpTo(navController.getGraph().getStartDestinationId(), true)
                .build();
        navController.navigate(destinationId, null, options);
    }

    // Takvim ekranı şehir bilgisi kullanmaz; konum şartı olmadan herkes açabilir.
    private void takvimFragment() {
        Intent intent = new Intent(getContext(), IslamicDayActivity.class);
        startActivity(intent);
    }

    private void initializeViews(View root) {
        erkekCardView = root.findViewById(R.id.erkekCardView);
        kizCardView = root.findViewById(R.id.kizCardView);
        duaCardView = root.findViewById(R.id.duaCardView);
        rozetBasari = root.findViewById(R.id.rozetBasari);
        setupShortcuts(root);
        // Yarışma kartı ve üstündeki düğme aynı ekranı açar
        View.OnClickListener openContest = v -> openScreen(R.id.nav_home);
        root.findViewById(R.id.yarismaCardView).setOnClickListener(openContest);
        root.findViewById(R.id.home_contest_button).setOnClickListener(openContest);
        badgeProgress = root.findViewById(R.id.badgeProgress);
        badgeProgressText = root.findViewById(R.id.badgeProgressText);
        badgeName = root.findViewById(R.id.badgeName);
        badgeDescription = root.findViewById(R.id.badgeDescription);
        badgeIcon = root.findViewById(R.id.badgeIcon);
        setupNameCard(erkekCardView, R.string.home_name_boy_title, R.drawable.e_baby,
                R.drawable.bg_home_name_boy, R.color.color_name_boy_text, R.color.color_name_boy_stroke,
                R.string.home_name_boy_refresh_cd);
        setupNameCard(kizCardView, R.string.home_name_girl_title, R.drawable.k_baby,
                R.drawable.bg_home_name_girl, R.color.color_name_girl_text, R.color.color_name_girl_stroke,
                R.string.home_name_girl_refresh_cd);
        erkekBebekLabel = erkekCardView.findViewById(R.id.name_card_value);
        kizBebekLabel = kizCardView.findViewById(R.id.name_card_value);
        eBabyRefresh = erkekCardView.findViewById(R.id.name_card_refresh);
        kBabyRefresh = kizCardView.findViewById(R.id.name_card_refresh);
        weatherFrame = root.findViewById(R.id.weatherFrame);
        weatherIcon = root.findViewById(R.id.weather_icon);
        weatherTemp = root.findViewById(R.id.weather_temp);
        weatherDesc = root.findViewById(R.id.weather_desc);
        bindStat(root, R.id.weather_stat_feels, R.string.weather_feels_like);
        bindStat(root, R.id.weather_stat_humidity, R.string.weather_humidity);
        bindStat(root, R.id.weather_stat_wind, R.string.weather_wind);
        weatherStatsLayout = new WeatherStatsLayout(root.findViewById(R.id.weather_top_row),
                root.findViewById(R.id.weather_today), root.findViewById(R.id.weather_stats_divider),
                root.findViewById(R.id.weather_stats_row), root.findViewById(R.id.weather_stat_feels),
                root.findViewById(R.id.weather_stat_humidity), root.findViewById(R.id.weather_stat_wind));
        wheatherRefresh = root.findViewById(R.id.wheatherRefresh);
        weatherPanel = root.findViewById(R.id.weatherPanel);
        hadisBilgi = root.findViewById(R.id.hadisBilgi);
        hadisGiris = root.findViewById(R.id.hadisGiris);
        hadisMetin = root.findViewById(R.id.hadisMetin);
        // Pencere genişliği değişince metnin sığıp sığmadığı yeniden değerlendirilir
        hadisMetin.addOnLayoutChangeListener((v, l, top, r, b, ol, ot, or, ob) -> {
            if (r - l != or - ol) {
                updateHadithButton();
            }
        });
        dahaFazla = root.findViewById(R.id.dahaFazla);
        hadisYenile = root.findViewById(R.id.hadisYenile);
        hadisPaylas = root.findViewById(R.id.hadisPaylas);
    }

    /** Hızlı erişim: menüdeki ekranlara tek dokunuşla geçiş */
    private void setupShortcuts(View root) {
        setupShortcut(root, R.id.shortcut_worship, R.drawable.baseline_mosque_24,
                R.string.home_shortcut_worship, v -> openScreen(R.id.nav_gallery));
        setupShortcut(root, R.id.shortcut_qibla, R.drawable.baseline_near_me_24,
                R.string.home_shortcut_qibla, v -> openScreen(R.id.nav_compass));
        setupShortcut(root, R.id.shortcut_times, R.drawable.baseline_calendar_month_24,
                R.string.home_shortcut_times, v -> ((MainActivity) requireActivity()).openMonthlyPrayers());
        setupShortcut(root, R.id.shortcut_days, R.drawable.baseline_today_24,
                R.string.home_shortcut_days, v -> takvimFragment());
        setupShortcut(root, R.id.shortcut_contest, R.drawable.baseline_hive_24,
                R.string.home_shortcut_contest, v -> openScreen(R.id.nav_home));
        setupShortcut(root, R.id.shortcut_zakat, R.drawable.baseline_calculate_24,
                R.string.home_shortcut_zakat, v -> openScreen(R.id.nav_zekat));
        setupShortcut(root, R.id.shortcut_museum, R.drawable.baseline_museum_24,
                R.string.home_shortcut_museum, v -> openScreen(R.id.nav_muze));
        setupShortcut(root, R.id.shortcut_badges, R.drawable.baseline_local_activity_24,
                R.string.home_shortcut_badges, v -> openScreen(R.id.nav_rozet));

        // Yarışma altın renkle öne çıkar
        ImageView contest = root.findViewById(R.id.shortcut_contest).findViewById(R.id.shortcut_icon);
        contest.setBackgroundResource(R.drawable.bg_home_shortcut_gold);
        setTint(contest, R.color.color_home_shortcut_gold);
    }

    private static void setupShortcut(View root, int id, int iconRes, int nameRes, View.OnClickListener onClick) {
        View shortcut = root.findViewById(id);
        ((ImageView) shortcut.findViewById(R.id.shortcut_icon)).setImageResource(iconRes);
        ((TextView) shortcut.findViewById(R.id.shortcut_name)).setText(nameRes);
        shortcut.setOnClickListener(onClick);
    }

    /** Ortak isim kartı (item_home_name_card): başlık, görsel, renkler, yenile açıklaması */
    private void setupNameCard(View card, int titleRes, int iconRes, int backgroundRes, int accentColorRes,
                               int strokeColorRes, int refreshCdRes) {
        TextView title = card.findViewById(R.id.name_card_title);
        title.setText(titleRes);
        title.setTextColor(ContextCompat.getColor(card.getContext(), accentColorRes));
        ((ImageView) card.findViewById(R.id.name_card_icon)).setImageResource(iconRes);
        card.findViewById(R.id.name_card_content).setBackgroundResource(backgroundRes);
        ((MaterialCardView) card).setStrokeColor(ContextCompat.getColor(card.getContext(), strokeColorRes));
        ImageButton refresh = card.findViewById(R.id.name_card_refresh);
        setTint(refresh, accentColorRes);
        refresh.setContentDescription(getString(refreshCdRes));
    }

    private static void setTint(ImageView view, int colorRes) {
        ImageViewCompat.setImageTintList(view, ColorStateList.valueOf(
                ContextCompat.getColor(view.getContext(), colorRes)));
    }
}
