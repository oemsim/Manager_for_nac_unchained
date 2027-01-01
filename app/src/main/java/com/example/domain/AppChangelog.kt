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
            versionTag = "v2.2-rc.1-b35",
            date = "2027-01-01",
            title = "Release Candidate (2024 C5 Aircross)",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Live-tested on a 2024 Citroën C5 Aircross (NAC Wave 4) and promoted to Release Candidate (rc, BUILD_NUMBER 35).",
                "Includes pinned Nac_Unchained_v2.2 baseline lock, info-only newer upstream notices, and inline per-module pre-install configs.",
                "Refreshed GitHub documentation (README, GUIDE, HELP, VERSIONING, CREDITS, DISCLAIMER) and UI preview screenshots.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b34",
            date = "2027-01-01",
            title = "Pinned Baseline Enforcement & Inline Configs",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Detected outdated cached packages (e.g., v2.1) and blocked deploy/USB export until Nac_Unchained_v2.2 is downloaded.",
                "Restricted downloads strictly to the verified Nac_Unchained_v2.2 release; newer upstream releases stay info/warning only.",
                "Moved fine-grained pre-install configs directly underneath each selected module in Install (with Module 06 presets under 06).",
                "Separated module-independent (global) config files into their own card when present.",
                "Updated EN/TR/FR/RU strings and tests, and bumped BUILD_NUMBER to 34.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b33",
            date = "2026-12-31",
            title = "Aligned with nac_unchained v2.2",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Updated pinned verified baseline to Nac_Unchained_v2.2 and bumped BUILD_NUMBER to 33.",
                "Added Module 08 Rear Camera v2.2 support: IVI-style camera layout (left view buttons, full-height feed, larger car/sensor panel) and VP2 dual-camera (front & rear) auto-detection.",
                "Added fallback pre-install hints and switch labels for Module 08 (MENU, VIEW, CONTRAST, TWO_CAMERAS) and Module 10 (CAR_KEY, COVER_NO_LEAK).",
                "Updated all EN/TR/FR/RU strings, module descriptions, guides, FAQs, diagnostics, and downloader fallback refs to v2.2.",
                "Expanded unit tests for v2.2 baseline checks and Module 08 / 10 config scanning.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5-Tab Architecture & Modern UI",
            badge = ChangelogBadge.STANDARD,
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
            versionTag = "v2.2-rc.1-b35",
            date = "2027-01-01",
            title = "Sürüm Adayı (2024 C5 Aircross)",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "2024 Citroën C5 Aircross (NAC Wave 4) üzerinde canlı olarak test edildi ve Sürüm Adayı (rc, BUILD_NUMBER 35) kanalına yükseltildi.",
                "Doğrulanmış Nac_Unchained_v2.2 temel kilidi, bilgi amaçlı yeni upstream uyarıları ve modül altı ince ayarları içerir.",
                "GitHub belgeleri (README, GUIDE, HELP, VERSIONING, CREDITS, DISCLAIMER) ve ekran görüntüleri yenilendi.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b34",
            date = "2027-01-01",
            title = "Doğrulanmış Paket Kontrolü ve Modül Altı Ayarlar",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Cihazda eski yerel paket (ör. v2.1) varsa uyumlu gösterilmesi düzeltildi; Nac_Unchained_v2.2 indirilene kadar kurulum ve USB dışa aktarım kilitleniyor.",
                "İndirme yalnızca doğrulanmış Nac_Unchained_v2.2 sürümüyle sınırlandı; daha yeni upstream sürümler sadece bilgi/uyarı olarak gösteriliyor.",
                "Kurulum (Install) sekmesinde ince ayarlar her seçili modülün hemen altına taşındı (Modül 06 ön ayarları 06 altında).",
                "Modülden bağımsız (genel) config dosyaları varsa ayrı bir kartta gösteriliyor.",
                "EN/TR/FR/RU metinleri ve testler güncellendi, BUILD_NUMBER 34'e yükseltildi.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b33",
            date = "2026-12-31",
            title = "nac_unchained v2.2 Uyumu",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Doğrulanmış temel sürüm Nac_Unchained_v2.2 olarak güncellendi ve BUILD_NUMBER 33'e yükseltildi.",
                "Modül 08 Arka Kamera v2.2 desteği: IVI tarzı yeni kamera düzeni (sol görünüm düğmeleri, tam boy görüntü, daha büyük araç/sensör paneli) ve VP2 çift kamera (ön & arka) otomatik algılama.",
                "Modül 08 (MENU, VIEW, CONTRAST, TWO_CAMERAS) ve Modül 10 (CAR_KEY, COVER_NO_LEAK) için kurulum öncesi ipuçları eklendi.",
                "Tüm EN/TR/FR/RU metinleri, modül açıklamaları, rehberler, SSS, tanılama ve indirme yedeği v2.2'ye güncellendi.",
                "v2.2 temel sürüm kontrolleri ve Modül 08 / 10 config tarama testleri eklendi.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5 Sekmeli Yapı ve Modern Arayüz",
            badge = ChangelogBadge.STANDARD,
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
            versionTag = "v2.2-rc.1-b35",
            date = "2027-01-01",
            title = "Release Candidate (C5 Aircross 2024)",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Testée en conditions réelles sur Citroën C5 Aircross 2024 (NAC Wave 4) et promue en Release Candidate (rc, BUILD_NUMBER 35).",
                "Inclut le verrouillage strict Nac_Unchained_v2.2, les avis informatifs amont et les réglages intégrés par module.",
                "Documentation GitHub (README, GUIDE, HELP, VERSIONING, CREDITS, DISCLAIMER) et captures d'écran actualisées.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b34",
            date = "2027-01-01",
            title = "Contrôle de version locale & réglages intégrés",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Détection des paquets locaux obsolètes (ex. v2.1) avec blocage du déploiement/USB jusqu'au téléchargement de Nac_Unchained_v2.2.",
                "Téléchargement strictement limité à Nac_Unchained_v2.2 ; les versions amont plus récentes restent informatives uniquement.",
                "Réglages fins affichés directement sous chaque module sélectionné dans Installer (préréglages sous le Module 06).",
                "Carte séparée pour les fichiers de configuration globaux indépendants des modules.",
                "Chaînes EN/TR/FR/RU et tests mis à jour, BUILD_NUMBER incrémenté à 34.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b33",
            date = "2026-12-31",
            title = "Aligné sur nac_unchained v2.2",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Référence vérifiée mise à jour vers Nac_Unchained_v2.2 et BUILD_NUMBER incrémenté à 33.",
                "Prise en charge du Module 08 caméra v2.2 : interface style IVI (boutons à gauche, plein écran vertical, panneau voiture/capteurs agrandi) et double caméra VP2 (avant & arrière).",
                "Ajout d'infobulles par défaut pour le Module 08 (MENU, VIEW, CONTRAST, TWO_CAMERAS) et le Module 10 (CAR_KEY, COVER_NO_LEAK).",
                "Mise à jour EN/TR/FR/RU des descriptions, guides, FAQ, diagnostics et références de téléchargement vers v2.2.",
                "Ajout des tests unitaires v2.2 pour la ligne de base et l'analyse config des modules 08 / 10.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "Navigation 5 onglets & UI moderne",
            badge = ChangelogBadge.STANDARD,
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
            versionTag = "v2.2-rc.1-b35",
            date = "2027-01-01",
            title = "Релиз-кандидат (C5 Aircross 2024)",
            badge = ChangelogBadge.CURRENT,
            highlights = listOf(
                "Проверено на реальном Citroën C5 Aircross 2024 (NAC Wave 4) и переведено в канал Release Candidate (rc, BUILD_NUMBER 35).",
                "Включает строгую блокировку базовой версии Nac_Unchained_v2.2, информационные уведомления upstream и встроенные настройки под модулями.",
                "Обновлена документация GitHub (README, GUIDE, HELP, VERSIONING, CREDITS, DISCLAIMER) и скриншоты интерфейса.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b34",
            date = "2027-01-01",
            title = "Проверка локального пакета и настройки под модулями",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Обнаружение устаревшего локального пакета (напр. v2.1) и блокировка установки/USB до загрузки Nac_Unchained_v2.2.",
                "Загрузка ограничена проверенным релизом Nac_Unchained_v2.2; более новые релизы upstream показываются только для информации.",
                "Тонкие настройки перенесены прямо под каждый выбранный модуль во вкладке «Установка» (пресеты Модуля 06 — под 06).",
                "Общие (независимые от модулей) конфиги вынесены в отдельную карточку.",
                "Обновлены строки EN/TR/FR/RU и тесты, BUILD_NUMBER увеличен до 34.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.2-beta.1-b33",
            date = "2026-12-31",
            title = "Совместимость с nac_unchained v2.2",
            badge = ChangelogBadge.STANDARD,
            highlights = listOf(
                "Закреплённая базовая версия обновлена до Nac_Unchained_v2.2, BUILD_NUMBER увеличен до 33.",
                "Поддержка Модуля 08 (камера v2.2): новый экран в стиле IVI (кнопки видов слева, полный экран по высоте, увеличенная панель авто/парктроников) и две камеры VP2 (передняя и задняя).",
                "Добавлены подсказки по умолчанию для Модуля 08 (MENU, VIEW, CONTRAST, TWO_CAMERAS) и Модуля 10 (CAR_KEY, COVER_NO_LEAK).",
                "Обновлены строки EN/TR/FR/RU, описания модулей, руководства, FAQ, диагностика и резервный ref загрузчика до v2.2.",
                "Расширены модульные тесты для проверки базовой версии v2.2 и сканирования конфигов 08 / 10.",
            ),
        ),
        ChangelogEntry(
            versionTag = "v2.1-beta.1-b32",
            date = "2026-12-31",
            title = "5 вкладок и современный интерфейс",
            badge = ChangelogBadge.STANDARD,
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
