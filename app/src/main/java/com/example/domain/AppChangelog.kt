package com.example.domain

enum class ChangelogBadge {
    CURRENT,
    STANDARD,
    ARCHIVED,
}

data class ChangelogEntry(
    val versionTag: String,
    val date: String,
    val title: String,
    val badge: ChangelogBadge = ChangelogBadge.STANDARD,
    val highlights: List<String>,
)

object AppChangelog {
    const val GITHUB_CHANGELOG_URL =
        "https://github.com/oemsim/Manager_for_nac_unchained/blob/main/CHANGELOG.md"

    fun entriesFor(langCode: String): List<ChangelogEntry> = when (langCode) {
        "tr" -> turkishEntries
        "fr" -> frenchEntries
        "ru" -> russianEntries
        else -> englishEntries
    }

    private val englishEntries = listOf(
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5-Tab Architecture & Modern UI",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Reorganized navigation into Home, Unit, Install, Uninstall, and Info (Settings in top bar; NavigationRail on wide screens).",
                "Dedicated Uninstall tab with always-visible pause/resume, single uninstall, check-clean.sh, feature-apply --status, and uninstall-all controls.",
                "Unified Install flow combining package download/verify/USB, module catalog (01–10), scoped pre-install config, and 2-step confirmation.",
                "Modernized Sapphire/Graphite & Cobalt/Pearl Material 3 theme with Plus Jakarta Sans + Inter typography and collapsible activity log.",
                "Added CHANGELOG.md on GitHub and in-app Changelog tab inside Info & Settings.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b31",
            date = "2026-12-31",
            title = "Build Increment",
            highlights = listOf(
                "Incremented monotonic BUILD_NUMBER (versionCode) to 31 under the unified version format.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b30",
            date = "2026-12-31",
            title = "Unified Versioning & Backup Vault",
            highlights = listOf(
                "Added version.properties & VERSIONING.md as single source of truth for Gradle and GitHub Actions.",
                "Added durable Factory Backup Vault storing read-only copies in-app and in a user-picked folder with SHA-256 verification.",
                "Added v2.1 diagnostics (feature-apply.sh --status and batch check-clean.sh).",
                "Added dual Manager + upstream version status card, Home hero logo, and read-only upstream compatibility report.",
                "Added strict GitHub Release signing keystore validation with Signing Cert SHA-256 publishing and legacy v1–v29 archiving.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v1.0-b1 – v29.0-b29",
            date = "Archived",
            title = "Legacy Alpha Releases",
            badge = ChangelogBadge.ARCHIVED,
            highlights = listOf(
                "Pinned alignment with Nac_Unchained_v2.1 (Modules 01–10, check-clean.sh, D-Bus reboot fix, wireless CarPlay cover/maneuvers).",
                "Double integrity verification (local + remote /var/temp/NAC_UNCHAINED).",
                "Selected-module payload/config editor preserving comments and Unix LF endings.",
                "Live interactive PTY prompts, JSch + Bouncy Castle SSH, ESP32-S3 LAN scanner, USB ZIP export, and EN/TR/FR/RU localization.",
                "All pre-migration tags remain archived as [Archived / Alpha] (Pre-release) on GitHub.",
            ),
        ),
    )

    private val turkishEntries = listOf(
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5 Sekmeli Yapı ve Modern Arayüz",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Gezinme yapısı Ana Sayfa, Ünite, Kurulum, Kaldır ve Bilgi olarak yenilendi (Ayarlar üst çubukta; geniş ekranda NavigationRail).",
                "Kaldır sekmesinde duraklatma/etkinleştirme, tekil kaldırma, check-clean.sh, feature-apply --status ve uninstall-all bağlantısızken de görünür hale getirildi.",
                "Kurulum sekmesinde yerel paket, modül seçimi (01–10), ön ayarlar ve 2 adımlı onay tek akışta birleştirildi.",
                "Safir/Grafit ve Kobalt/İnci Material 3 paleti, Plus Jakarta Sans + Inter tipografi ve açılıp kapanan sade log paneliyle modernleştirildi.",
                "GitHub'a CHANGELOG.md ve uygulama içine (Bilgi & Ayarlar) Değişiklikler sekmesi eklendi.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b31",
            date = "2026-12-31",
            title = "Derleme Artışı",
            highlights = listOf(
                "Birleşik sürüm biçimi korunarak BUILD_NUMBER (versionCode) 31 olarak artırıldı.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b30",
            date = "2026-12-31",
            title = "Birleşik Sürüm Sistemi ve Yedek Kasası",
            highlights = listOf(
                "Gradle ve GitHub Actions için tek kaynak olarak version.properties ve VERSIONING.md eklendi.",
                "App silinse de kaybolmayan çift kopyalı Fabrika Yedek Kasası (uygulama içi + cihaz klasörü) ve SHA-256 doğrulaması eklendi.",
                "v2.1 salt okunur tanılama araçları (feature-apply.sh --status ve toplu check-clean.sh) eklendi.",
                "Ana Sayfa ikili sürüm kontrol kartı, hero logo ve salt bilgi upstream uyumluluk raporu eklendi.",
                "GitHub Release imza sertifikası (Cert SHA-256) doğrulaması ve eski v1–v29 sürümleri arşivleme otomasyonu eklendi.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v1.0-b1 – v29.0-b29",
            date = "Arşiv",
            title = "Eski Alfa Sürümleri",
            badge = ChangelogBadge.ARCHIVED,
            highlights = listOf(
                "Nac_Unchained_v2.1 uyumu (Modül 01–10, check-clean.sh, D-Bus reboot düzeltmesi, kablosuz CarPlay kapak/manevra).",
                "Çift bütünlük doğrulaması (yerel + uzak /var/temp/NAC_UNCHAINED).",
                "Yorumları ve Unix LF satır sonlarını koruyan seçili modül payload/config düzenleyici.",
                "Canlı interaktif PTY komut çubuğu, JSch + Bouncy Castle SSH, ESP32-S3 ağ tarayıcı, USB ZIP dışa aktarım ve 4 dil desteği.",
                "Tüm eski sürümler GitHub'da silinmeden [Archived / Alpha] (Pre-release) olarak korunmaktadır.",
            ),
        ),
    )

    private val frenchEntries = listOf(
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "Navigation 5 onglets & UI moderne",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Nouvelle structure : Accueil, Unité, Installer, Retirer et Infos (Paramètres dans la barre supérieure).",
                "Onglet Retirer dédié : pause/reprise, suppression unitaire, check-clean.sh, feature-apply --status et uninstall-all toujours visibles même hors ligne.",
                "Flux Installer unifié : paquet local, catalogue (01–10), réglages pré-installation et confirmation en 2 étapes.",
                "Nouveau design Material 3 Saphir/Graphite & Cobalt/Perle, police Plus Jakarta Sans + Inter et journal repliable.",
                "Ajout de CHANGELOG.md sur GitHub et de l'onglet Journal dans Infos & Paramètres.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b31",
            date = "2026-12-31",
            title = "Incrément de build",
            highlights = listOf(
                "Incrémentation de BUILD_NUMBER (versionCode) à 31 avec le format de version unifié.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b30",
            date = "2026-12-31",
            title = "Versionnage unifié & Coffre de sauvegarde",
            highlights = listOf(
                "Source unique version.properties & VERSIONING.md pour Gradle et GitHub Actions.",
                "Coffre de sauvegardes d'usine persistant (app + dossier externe) avec vérification SHA-256.",
                "Diagnostics v2.1 (feature-apply.sh --status et check-clean.sh groupé).",
                "Carte de contrôle de version Manager + upstream, logo sur l'accueil et rapport de compatibilité informatif.",
                "Signature GitHub stricte (Cert SHA-256) et archivage non destructif des versions v1–v29.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v1.0-b1 – v29.0-b29",
            date = "Archivé",
            title = "Anciennes versions Alpha",
            badge = ChangelogBadge.ARCHIVED,
            highlights = listOf(
                "Alignement Nac_Unchained_v2.1 (modules 01–10, check-clean.sh, correctif reboot D-Bus).",
                "Double vérification d'intégrité (locale et distante).",
                "Éditeur payload/config préservant les commentaires et fins de ligne LF.",
                "Invites PTY interactives, JSch + Bouncy Castle SSH, scanner LAN, export USB ZIP et 4 langues (EN/TR/FR/RU).",
            ),
        ),
    )

    private val russianEntries = listOf(
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5 вкладок и современный интерфейс",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Новая навигация: Главная, Блок, Устан., Удал. и Инфо (Настройки в верхней панели).",
                "Отдельная вкладка удаления: пауза/возобновление, удаление по одному, check-clean.sh, feature-apply --status и uninstall-all видны всегда.",
                "Единый экран установки: локальный пакет, выбор модулей (01–10), преднастройки и 2-шаговое подтверждение.",
                "Обновлённый Material 3 стиль (Сапфир/Графит и Кобальт/Жемчуг), шрифты Plus Jakarta Sans + Inter и сворачиваемый лог.",
                "Добавлен CHANGELOG.md на GitHub и раздел «Изменения» в приложении (Инфо и Настройки).",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b31",
            date = "2026-12-31",
            title = "Обновление номера сборки",
            highlights = listOf(
                "BUILD_NUMBER (versionCode) увеличен до 31 с сохранением единого формата версий.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.0-b30",
            date = "2026-12-31",
            title = "Единая система версий и хранилище копий",
            highlights = listOf(
                "Единый источник version.properties и VERSIONING.md для Gradle и GitHub Actions.",
                "Хранилище заводских резервных копий (в приложении + в выбранной папке) с проверкой SHA-256.",
                "Диагностика v2.1 (feature-apply.sh --status и массовый check-clean.sh).",
                "Карточка проверки версий Manager + upstream, логотип на главном экране и отчёт о совместимости.",
                "Строгая проверка подписи релизов (Cert SHA-256) и архивирование старых версий v1–v29.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v1.0-b1 – v29.0-b29",
            date = "Архив",
            title = "Старые альфа-релизы",
            badge = ChangelogBadge.ARCHIVED,
            highlights = listOf(
                "Совместимость с Nac_Unchained_v2.1 (модули 01–10, check-clean.sh, исправление reboot D-Bus).",
                "Двойная проверка целостности (локальная и удалённая).",
                "Редактор payload/config с сохранением комментариев и LF.",
                "Интерактивные PTY-запросы, JSch + Bouncy Castle SSH, LAN-сканер, экспорт USB ZIP и 4 языка (EN/TR/FR/RU).",
            ),
        ),
    )
}
