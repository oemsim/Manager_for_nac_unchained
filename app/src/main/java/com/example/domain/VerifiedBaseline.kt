package com.example.domain

/**
 * Built-in baseline that this Manager APK was compiled and verified against.
 * Matched against official GitHub release: Nac_Unchained_v2.2 (Omelnyk55).
 * Upstream changes beyond this tag are surfaced as informational notices only —
 * the app never auto-updates its installer logic or module definitions.
 */
object VerifiedBaseline {
    const val APP_TITLE = "Manager for nac_unchained (Omelnyk55)"
    const val REPO_OWNER = "Omelnyk55"
    const val REPO_NAME = "nac_unchained"
    const val REPO_DISPLAY = "nac_unchained (Omelnyk55)"
    const val REPO_URL = "https://github.com/Omelnyk55/nac_unchained"
    const val RELEASES_URL = "https://github.com/Omelnyk55/nac_unchained/releases"
    const val LICENSE_URL = "https://github.com/Omelnyk55/nac_unchained/blob/main/LICENSE"
    const val OPEN_MY_NAC_URL = "https://github.com/ludwig-v/open-my-nac"

    /** Exact official release tag verified with this Manager build. */
    const val VERIFIED_RELEASE_TAG = "Nac_Unchained_v2.2"
    const val VERIFIED_REF = "Nac_Unchained_v2.2"
    const val VERIFIED_LABEL = "✓ UYGUN • Nac_Unchained_v2.2 (01–10)"
    const val VERIFIED_COMPILED_NOTE = "nac_unchained (Omelnyk55) • Nac_Unchained_v2.2 uyumlu"
    const val VERIFIED_RELEASE_NOTES =
        "v2.2: Modül 08 yeni IVI tarzı kamera ekranı (sol tek dokunuş görünüm tuşları, alt çubuk kaldırıldı, büyütülmüş araç/sensör paneli), " +
            "çift kamera (VP2 ön+arka) desteği ve yeni payload/config anahtarları (MENU=bottom, VIEW=stretched, CONTRAST=0–100, TWO_CAMERAS=0/1); " +
            "Modül 10 çift kameralı araçlarda Car tuşu (CAR_KEY=1/0, 2 sn basılı tut = kamera aç/kapat) ve albüm kapağı bellek sızıntısı düzeltmesi (COVER_NO_LEAK); " +
            "v2.1'deki 02/06 kablosuz CarPlay, NAVI_KEY, check-clean.sh ve D-Bus reboot düzeltmeleri dahildir."
    const val VERIFIED_DATE = "2026-12-31"
    const val DISCLAIMER_VERSION = 2

    /** Hardware & firmware explicitly documented as supported in nac_unchained (Omelnyk55) v2.2. */
    const val SUPPORTED_HARDWARE = "PSA / Stellantis NAC Wave 4 (HW19 & HW21)"
    val TESTED_FIRMWARES = listOf("44.07.33.32", "44.06.44.22", "44.07.05.22", "44.02.16.52")

    /** Canonical NAC paths used by the official scripts. */
    const val REMOTE_STAGE_PATH = "/var/temp/NAC_UNCHAINED"
    const val FEATURES_ROOT_PATH = "/opt/nac-unchained/features"
    const val BACKUP_ROOT_PATH = "/opt/nac-unchained/backup"
    const val SERVICE_NAME = "nac-unchained.service"

    /** Mandatory structural items checked before allowing deployment. */
    val REQUIRED_ROOT_FILES = listOf("install-all.sh", "uninstall-all.sh", "README.md", "LICENSE")
    val EXPECTED_MODULE_PREFIXES = listOf("01", "02", "03", "04", "05", "06", "07", "08", "09", "10")

    fun matchesVerifiedTag(tag: String): Boolean {
        val clean = tag.trim().lowercase()
        if (clean.isBlank()) return false
        return clean == VERIFIED_RELEASE_TAG.lowercase() || clean == "v2.2" || clean == "v2.2.0"
    }

    /** License summary */
    const val LICENSE_TITLE = "PolyForm Noncommercial 1.0.0"
    const val LICENSE_SUMMARY =
        "nac_unchained (Omelnyk55) kişisel kullanım, araştırma ve hobi amaçlarıyla ücretsizdir. " +
            "Ticari kullanım, satış veya ücretli kurulum kesinlikle yasaktır. " +
            "Yama sırasında değiştirilen fabrika sistem dosyaları PSA/Stellantis ve ilgili hak sahiplerinin mülkiyetinde kalır."

    /** Explicit experimental tool & zero-liability disclaimer */
    const val DISCLAIMER_TITLE = "Deneysel Araç • Sorumluluk Reddi"
    const val DISCLAIMER_BODY =
        "Bu uygulama yalnızca referans gösterilen nac_unchained (Omelnyk55) reposunun kurulumunu Android üzerinden birebir (noktasından virgülüne aynı scriptlerle) çalıştırmak için hazırlanmış basit ve deneysel bir aracıdır. " +
            "Tüm krediler ilgili repoları geliştirenlere (Omelnyk55, ludwig-v ve topluluk katkıcılarına) aittir. " +
            "Yalnızca NAC Wave 4 (HW19/HW21) içindir; Wave 2 ünitelerinde kesinlikle denemeyin (cihazı kullanılamaz hale getirebilir). " +
            "Tüm risk ve sorumluluk tamamen kullanıcıya aittir; hiçbir sorumluluk veya garanti kabul edilmez."

    /** Credits */
    data class CreditEntry(
        val name: String,
        val role: String,
        val url: String? = null,
    )

    val CREDITS = listOf(
        CreditEntry(
            name = "Omelnyk55",
            role = "nac_unchained (Omelnyk55) tüm modül paketi (01–10), _framework ve kurulum/kaldırma scriptleri",
            url = REPO_URL,
        ),
        CreditEntry(
            name = "ludwig-v",
            role = "open-my-nac (ESP32-S3 tabanlı root & SSH erişim aracı)",
            url = OPEN_MY_NAC_URL,
        ),
        CreditEntry(
            name = "Stellantis / PSA Topluluğu",
            role = "Wave 4 (Peugeot 3008/5008, 508, 2008, Citroën C5 Aircross, Opel Corsa F) test ve doğrulama katkıları",
            url = null,
        ),
        CreditEntry(
            name = "Açık Kaynak Android Kütüphaneleri",
            role = "Jetpack Compose, Material 3, Retrofit, OkHttp, Moshi, Room, DataStore, Coil, JSch (mwiede), Bouncy Castle",
            url = null,
        ),
    )

    /** Safe step-by-step guides matching the official nac_unchained (Omelnyk55) v2.2 README verbatim. */
    data class GuideStep(
        val number: String,
        val title: String,
        val detail: String,
    )

    val INSTALL_STEPS = listOf(
        GuideStep("1", "Ön Koşulları Doğrula", "Ünitenin NAC Wave 4 (HW19/HW21), desteklenen yazılımlardan biri (${TESTED_FIRMWARES.joinToString(", ")}) ve root SSH erişimli olduğundan emin olun. Wave 2 ünitelerinde kesinlikle çalıştırmayın."),
        GuideStep("2", "Tam Paketi İndir & Yerel Bütünlük Kontrolü", "nac_unchained (Omelnyk55) Nac_Unchained_v2.2 arşivinin tamamı indirilir; _framework, install-all.sh, uninstall-all.sh, README.md, LICENSE, 01–10 klasörleri, dosya boyutları, MD5 ve arşiv SHA-256 özetleri doğrulanır."),
        GuideStep("3", "Kurulum Öncesi Ayarlar & payload/config", "Modül 06 için canlı 6 araç ön ayarından birini seçin veya güncellemede 'Mevcudu Koru (Enter)' kullanın. 02 (CP_TRACK, CP_TRACK_COVER), 06 (CARPLAY_TURNS, CARPLAY_PICTURE, CROP_..., SIZE_...), 08 (MENU, VIEW, CONTRAST, TWO_CAMERAS) ve 10 (NAVI_KEY, CAR_KEY, COVER_NO_LEAK) payload/config anahtarları LF uyumlu düzenlenebilir."),
        GuideStep("4", "Eski Klasörü Sil & Doğrulanmış Tek Arşiv Aktarımı", "Eski /var/temp/NAC_UNCHAINED silinip yeniden oluşturulur. Paket güvenli .tar ile tek akışta aktarılır, NAC üzerinde boyut/MD5 kontrol edilip açılır (destek yoksa SFTP dosya dosya yedeğine döner)."),
        GuideStep("5", "Resmi Script & Yeniden Başlatma", "Çift bütünlük kontrolü geçilince (ve seçiliyse payload/config değişiklikleri LF olarak yazılınca) 'sh install-all.sh <no...>' çalıştırılır. Sonunda üniteyi bir kez yeniden başlatın."),
    )

    val UPDATE_STEPS = listOf(
        GuideStep("1", "Özel Dosyalarınızı Yedekleyin", "Eski /var/temp/NAC_UNCHAINED klasörü silinmeden önce içinde kendi sakladığınız özel bir dosya varsa yedeğini alın."),
        GuideStep("2", "Sürüm Karıştırma Yasağı (v2.2 Kuralı)", "Farklı sürümlerin modüllerini (örn. v2.1 ve v2.2) asla karıştırmayın. Tüm kurulu modülleri birlikte v2.2 paketinden yeniden kurun."),
        GuideStep("3", "Modül 06 Ayarlarını Koruma (Enter)", "Modül 06 zaten kuruluysa araç/gösterge ön ayarı sorulduğunda Enter (Mevcudu Koru) gönderin; yeni bir ön ayar seçmek mevcut ayarlarınızın üzerine yazar."),
        GuideStep("4", "Salt Bildirim Takibi & Temiz Değişim", "Manager otomatik güncelleme yapmaz; yeni sürüm çıktığında bildirir. Yükseltmede eski klasör silinir, yeni paket çift doğrulamadan geçer ve mevcut ayarlarınız korunarak yeniden kurulur."),
    )

    val UNINSTALL_STEPS = listOf(
        GuideStep("1", "Geçici Duraklatma (İsteğe Bağlı)", "Tamamen kaldırmadan önce /opt/nac-unchained/features/<modül>/DISABLED dosyası oluşturarak özelliği güvenle kapatabilirsiniz (silince tekrar açılır)."),
        GuideStep("2", "Resmi Kaldırma Scripti", "Doğrudan resmi 'sh uninstall-all.sh <no>' (veya ilgili modülün resmi uninstall.sh scripti) çalıştırılır; her modül yalnızca kendi değiştirdiği satır/baytları geri alır."),
        GuideStep("3", "Yedekler Korunur & Servis Temizliği", "Orijinal fabrika yedekleri /opt/nac-unchained/backup/ altında bilerek saklanır. Son modül kaldırıldığında nac-unchained.service otomatik temizlenir."),
        GuideStep("4", "Yeniden Başlatma & check-clean.sh Kontrolü", "Üniteyi yeniden başlatın (D-Bus düzeltmesi dahil); ardından ilgili modüldeki check-clean.sh (01–10 tümünde mevcut, salt okunur) ile geride artık kalmadığını doğrulayın."),
    )
}
