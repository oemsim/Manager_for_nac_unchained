package com.example.data.ssh

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.core.content.ContextCompat
import com.example.data.local.PackageConfigScanner
import com.example.domain.AppStrings
import com.example.domain.AppStringsTr
import com.example.domain.FileIntegrityEntry
import com.example.domain.FirmwareCompatibility
import com.example.domain.InstalledComponentInfo
import com.example.domain.InteractivePrompt
import com.example.domain.ModuleInstallStatus
import com.example.domain.NacDeviceInfo
import com.example.domain.RemoteVerificationReport
import com.example.domain.SshConfig
import com.example.domain.VerifiedBaseline
import android.os.Build
import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.ChannelSftp
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Logger
import com.jcraft.jsch.Session
import com.jcraft.jsch.SftpProgressMonitor
import com.jcraft.jsch.SocketFactory
import com.jcraft.jsch.UIKeyboardInteractive
import com.jcraft.jsch.UserInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.security.MessageDigest
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.NoRouteToHostException
import java.net.Socket
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Properties

data class RemoteScanResult(
    val deviceInfo: NacDeviceInfo,
    val featureStatuses: Map<String, ModuleInstallStatus>,
)

data class DiscoveredSshHost(
    val ip: String,
    val banner: String,
)

private data class NetworkRoute(
    val network: Network?,
    val label: String,
    val localIp: String?,
    val prefixLength: Int,
)

private const val SSH_CONNECT_TIMEOUT_MS = 20_000
private const val CHANNEL_CONNECT_TIMEOUT_MS = 20_000
private val ANSI_ESCAPE_REGEX = Regex("""\u001B\[[0-9;?]*[ -/]*[@-~]|\u001B\][^\u0007]*\u0007""")

class NacSshClient(context: Context) {

    private val appContext: Context = context.applicationContext

    @Volatile
    private var strings: AppStrings = AppStringsTr

    fun setStrings(appStrings: AppStrings) {
        strings = appStrings
    }

    @Volatile
    private var session: Session? = null

    @Volatile
    private var interactiveOut: OutputStream? = null

    @Volatile
    private var interactiveChannel: ChannelExec? = null

    val isConnected: Boolean
        get() = session?.isConnected == true

    suspend fun sendInteractiveInput(
        input: String,
        appendNewline: Boolean = true,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = interactiveOut ?: error("Yanıt bekleyen aktif bir script yok.")
            val payload = if (appendNewline) "$input\n" else input
            synchronized(out) {
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            }
        }
    }

    suspend fun interruptActiveCommand(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val out = interactiveOut
            if (out != null) {
                synchronized(out) {
                    out.write(byteArrayOf(0x03)) // Ctrl+C
                    out.flush()
                }
            }
            val ch = interactiveChannel
            if (ch != null && !ch.isClosed) {
                runCatching { ch.sendSignal("INT") }
            }
        }
    }

    private fun hasLocalNetworkPermission(): Boolean {
        return Build.VERSION.SDK_INT < 37 ||
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_LOCAL_NETWORK,
            ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Scans active local Wi-Fi / Ethernet / USB / hotspot IPv4 subnets for hosts
     * answering with an SSH banner on [port]. Uses ConnectivityManager Network
     * binding so Android does not route local AP traffic (e.g. OPEN-MY-NAC) over cellular.
     */
    suspend fun discoverSshHosts(
        port: Int = 22,
        onLog: (String) -> Unit,
    ): Result<List<DiscoveredSshHost>> = withContext(Dispatchers.IO) {
        runCatching {
            if (!hasLocalNetworkPermission()) {
                val msg = "Android 17+ 'Yerel Ağ Erişimi' izni verilmediği için LAN taraması engellendi. Lütfen önce izin verin."
                onLog("✗ [PERM] $msg")
                throw SecurityException(msg)
            }
            val cleanPort = port.coerceIn(1, 65535)
            val targets = collectScannableSubnets().take(2)
            if (targets.isEmpty()) {
                onLog("⚠ Yerel Wi-Fi / Hotspot ağı tespit edilemedi. Telefonu OPEN-MY-NAC veya aynı Wi-Fi ağına bağlayın.")
                return@runCatching emptyList()
            }

            val found = mutableListOf<DiscoveredSshHost>()
            val seenIps = mutableSetOf<String>()

            for (route in targets) {
                val localIp = route.localIp ?: continue
                val basePrefix = localIp.substringBeforeLast('.')
                onLog("• Ağ taranıyor: ${route.label} ($basePrefix.1–254:$cleanPort)…")

                // Probe typical open-my-nac DHCP addresses first with small batches so ESP32-S3 SoftAP doesn't drop SYNs
                val priorityOrder = listOf(2, 3, 5, 4, 6, 1)
                val candidates = buildList {
                    priorityOrder.forEach { suffix ->
                        val ip = "$basePrefix.$suffix"
                        if (ip != localIp) add(ip)
                    }
                    for (suffix in 1..254) {
                        if (suffix !in priorityOrder) {
                            val ip = "$basePrefix.$suffix"
                            if (ip != localIp) add(ip)
                        }
                    }
                }

                val routeMatches = coroutineScope {
                    candidates.chunked(12).flatMap { batch ->
                        batch.map { ip ->
                            async { probeSshHost(route.network, ip, cleanPort) }
                        }.awaitAll()
                    }
                }.filterNotNull()

                routeMatches.forEach { hit ->
                    if (seenIps.add(hit.ip)) {
                        found.add(hit)
                        onLog("✓ SSH bulundu: ${hit.ip}:$cleanPort (${hit.banner})")
                    }
                }
            }

            if (found.isEmpty()) {
                onLog("• Port $cleanPort üzerinde SSH yanıt veren NAC cihazı bulunamadı.")
                onLog("TALİMAT: ESP32-S3 arayüzünü (http://192.168.4.1) açıp 'ip -4 addr show scope global' komutuyla NAC IP adresini doğrulayın ve mobil veriyi geçici olarak kapatmayı deneyin.")
            }
            found.sortedBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 999 }
        }.onFailure { err ->
            onLog("✗ Ağ tarama hatası: ${err.localizedMessage ?: err.javaClass.simpleName}")
        }
    }

    suspend fun connectAndScan(
        config: SshConfig,
        knownModuleIds: List<String>,
        onLog: (String) -> Unit,
    ): Result<RemoteScanResult> = withContext(Dispatchers.IO) {
        val cleanHost = config.host.trim()
        val cleanPort = config.port.coerceIn(1, 65535)
        var phase = "INIT"
        runCatching {
            disconnect()
            require(cleanHost.isNotBlank()) { "NAC IP adresi boş olamaz." }
            if (isPrivateIpv4(cleanHost) && !hasLocalNetworkPermission()) {
                phase = "PERM"
                throw SecurityException(
                    "Android 17+ 'Yerel Ağ Erişimi' (ACCESS_LOCAL_NETWORK) izni verilmediği için $cleanHost adresine giden paketler sistem tarafından sessizce engelleniyor."
                )
            }
            if (cleanHost == "192.168.4.1" && cleanPort == 22) {
                onLog("⚠ BİLGİ: 192.168.4.1 genelde ESP32-S3 web arayüzüdür (http://192.168.4.1), NAC'ın kendi SSH IP adresi değildir (genellikle 192.168.4.2 / 192.168.4.3).")
            }

            // Phase 1: Test candidate routes with a fast TCP + SSH banner probe
            phase = "TCP"
            onLog("$ ${config.username}@$cleanHost:$cleanPort bağlantısı test ediliyor…")
            val chosenRoute = findReachableRoute(cleanHost, cleanPort, onLog)

            // Phase 2: JSch SSH handshake + auth with live diagnostics & legacy algorithm fallback
            phase = "SSH"
            val jsch = JSch()
            JSch.setLogger(CompactJschLogger(onLog))
            try {
                val newSession = jsch.getSession(config.username.trim().ifBlank { "root" }, cleanHost, cleanPort)
                newSession.setSocketFactory(NetworkBoundSocketFactory(chosenRoute.network, SSH_CONNECT_TIMEOUT_MS))

                val hasPassword = config.password.isNotEmpty()
                if (hasPassword) {
                    newSession.setPassword(config.password)
                }
                newSession.userInfo = SilentSshUserInfo(config.password, onLog)

                // Always skip strict host key checks (self-signed / changing ESP32 keys)
                val props = Properties().apply {
                    put("StrictHostKeyChecking", "no")
                    put("HashKnownHosts", "no")
                    put(
                        "PreferredAuthentications",
                        if (hasPassword) "password,keyboard-interactive,none"
                        else "none,keyboard-interactive,password",
                    )
                }
                // On Android, JSch cannot rely on JDK 11+/15+ XDH/EdDSA APIs directly; explicitly bind
                // Bouncy Castle's lightweight implementations (bcprov-jdk18on) so OpenSSH 8.5+ servers
                // offering only curve25519-sha256 and ssh-ed25519 negotiate cleanly without touching global TLS/Conscrypt.
                enableBouncyCastleSshAlgorithms(newSession, props, onLog)

                // Append legacy algorithms at the END so modern ones remain preferred while older OpenSSH/Dropbear still work
                appendAlgorithmConfig(newSession, props, "server_host_key", listOf("ssh-rsa"))
                appendAlgorithmConfig(newSession, props, "PubkeyAcceptedAlgorithms", listOf("ssh-rsa"))
                appendAlgorithmConfig(
                    newSession,
                    props,
                    "kex",
                    listOf(
                        "diffie-hellman-group14-sha1",
                        "diffie-hellman-group1-sha1",
                        "diffie-hellman-group-exchange-sha1",
                    ),
                )
                appendAlgorithmConfig(
                    newSession,
                    props,
                    "cipher.s2c",
                    listOf("aes128-cbc", "aes192-cbc", "aes256-cbc", "3des-cbc"),
                )
                appendAlgorithmConfig(
                    newSession,
                    props,
                    "cipher.c2s",
                    listOf("aes128-cbc", "aes192-cbc", "aes256-cbc", "3des-cbc"),
                )
                appendAlgorithmConfig(newSession, props, "mac.s2c", listOf("hmac-sha1", "hmac-sha1-96"))
                appendAlgorithmConfig(newSession, props, "mac.c2s", listOf("hmac-sha1", "hmac-sha1-96"))

                newSession.setConfig(props)
                newSession.timeout = SSH_CONNECT_TIMEOUT_MS

                onLog("• SSH el sıkışması başlatılıyor (${chosenRoute.label})…")
                newSession.connect(SSH_CONNECT_TIMEOUT_MS)
                runCatching {
                    newSession.setServerAliveInterval(15_000)
                    newSession.setServerAliveCountMax(3)
                }
                session = newSession

                val fingerprint = runCatching { newSession.hostKey?.getFingerPrint(jsch).orEmpty() }.getOrDefault("")
                val serverVersion = runCatching { newSession.serverVersion.orEmpty() }.getOrDefault("")
                onLog("✓ SSH oturumu açıldı${if (serverVersion.isNotBlank()) " ($serverVersion)" else ""} • Parmak izi: ${fingerprint.ifBlank { "bilinmiyor" }}")

                // Phase 3: Scan device info & installed modules
                phase = "SCAN"
                onLog("• NAC sistem bilgileri taranıyor…")
                performScan(newSession, config.remotePath, fingerprint, knownModuleIds, onLog)
            } finally {
                JSch.setLogger(null)
            }
        }.onFailure { err ->
            val friendly = buildFriendlySshError(err, cleanHost, cleanPort, phase)
            onLog("✗ [$phase] SSH Hatası: $friendly")
            disconnect()
        }.let { res ->
            if (res.isFailure) {
                val orig = res.exceptionOrNull()!!
                Result.failure(Exception(buildFriendlySshError(orig, cleanHost, cleanPort, phase), orig))
            } else {
                res
            }
        }
    }

    suspend fun rescan(
        remotePath: String,
        knownModuleIds: List<String>,
        onLog: (String) -> Unit,
    ): Result<RemoteScanResult> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val fingerprint = runCatching { active.hostKey?.getFingerPrint(JSch()).orEmpty() }.getOrDefault("")
            performScan(active, remotePath, fingerprint, knownModuleIds, onLog)
        }
    }

    private fun performScan(
        activeSession: Session,
        remotePath: String,
        fingerprint: String,
        knownModuleIds: List<String>,
        onLog: (String) -> Unit,
    ): RemoteScanResult {
        val arch = runExec(activeSession, "uname -m 2>/dev/null || echo unknown").output.trim()
        val fw = runExec(
            activeSession,
            "cat /etc/version /var/lib/psa/version /opt/nac/version 2>/dev/null | head -n 3 || true"
        ).output.trim().lines().firstOrNull { it.isNotBlank() }.orEmpty()

        val waveHint = runExec(
            activeSession,
            "ls /opt/nac* /etc/*wave* 2>/dev/null | head -n 5 || true"
        ).output.lowercase()

        val isWave2 = waveHint.contains("wave2") || fw.contains("21.08") || fw.contains("21.07") || fw.contains("21.06")
        val isTestedFw = VerifiedBaseline.TESTED_FIRMWARES.any { fw.contains(it) }
        val firmwareCompatibility = when {
            isWave2 -> FirmwareCompatibility.FORBIDDEN_WAVE2
            isTestedFw -> FirmwareCompatibility.TESTED_WAVE4
            fw.isNotBlank() -> FirmwareCompatibility.UNVERIFIED_WAVE4
            else -> FirmwareCompatibility.UNKNOWN
        }

        val waveWarning = if (isWave2) {
            "KRİTİK: Wave 2 yazılım izi algılandı! Cihazın kullanılamaz hale gelmemesi için kurulum engellendi."
        } else null

        val freeSpace = runExec(
            activeSession,
            "df -h /var/temp 2>/dev/null | awk 'NR==2{print \$4}' || true"
        ).output.trim()

        val backupFolders = runExec(
            activeSession,
            "ls -1 ${VerifiedBaseline.BACKUP_ROOT_PATH} 2>/dev/null || true"
        ).output.lines().map { it.trim() }.filter { it.isNotBlank() }

        val qRemote = shellQuote(remotePath.trim().ifBlank { VerifiedBaseline.REMOTE_STAGE_PATH })
        val hasRemotePkg = runExec(activeSession, "test -f $qRemote/install-all.sh -a -d $qRemote/_framework && echo YES || echo NO")
            .output.trim() == "YES"
        val hasRemoteUninstallAll = runExec(activeSession, "test -f $qRemote/uninstall-all.sh && echo YES || echo NO")
            .output.trim() == "YES"
        val hasService = runExec(
            activeSession,
            "test -f /etc/systemd/system/${VerifiedBaseline.SERVICE_NAME} && echo YES || echo NO"
        ).output.trim() == "YES"
        val serviceState = if (hasService) {
            val activeSt = runExec(
                activeSession,
                "command -v systemctl >/dev/null 2>&1 && systemctl is-enabled ${VerifiedBaseline.SERVICE_NAME} 2>/dev/null || echo present"
            ).output.trim().ifBlank { "mevcut" }
            activeSt
        } else "yok"

        val hasBootApply = runExec(activeSession, "test -f /opt/nac-unchained/boot-apply.sh && echo YES || echo NO")
            .output.trim() == "YES"
        val hasPreloadSync = runExec(activeSession, "test -f /opt/nac-unchained/preload-sync.sh && echo YES || echo NO")
            .output.trim() == "YES"
        val bootApplyMeta = if (hasBootApply) {
            val dateStr = runExec(activeSession, "date -r /opt/nac-unchained/boot-apply.sh '+%Y-%m-%d %H:%M' 2>/dev/null || ls -l /opt/nac-unchained/boot-apply.sh 2>/dev/null | awk '{print \$6,\$7,\$8}' || true")
                .output.trim().lines().firstOrNull().orEmpty()
            val md5Short = runExec(activeSession, "command -v md5sum >/dev/null 2>&1 && md5sum /opt/nac-unchained/boot-apply.sh | awk '{print substr(\$1,1,8)}' || true")
                .output.trim().lines().firstOrNull().orEmpty()
            buildString {
                if (dateStr.isNotBlank()) append(dateStr)
                if (md5Short.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append("MD5:$md5Short")
                }
            }
        } else ""

        // Read genuine version hints only if present on NAC; never invent a version number.
        // Note: avoid `cat ... | head -n 1 || grep ...` because `head` always exits 0 and masks missing files.
        val rawVersionHint = runExec(
            activeSession,
            "v=''; " +
                "for f in /opt/nac-unchained/VERSION /opt/nac-unchained/version.txt $qRemote/VERSION $qRemote/version.txt; do " +
                "if [ -s \"\$f\" ]; then v=\$(head -n 1 \"\$f\" 2>/dev/null | tr -d '\\r'); [ -n \"\$v\" ] && break; fi; done; " +
                "if [ -z \"\$v\" ]; then for gf in $qRemote/README.md /opt/nac-unchained/boot-apply.sh /opt/nac-unchained/preload-sync.sh; do " +
                "if [ -f \"\$gf\" ]; then v=\$(grep -m1 -Eo 'Nac_Unchained_v[0-9]+(\\.[0-9]+)*|v[0-9]+\\.[0-9]+(\\.[0-9]+)?' \"\$gf\" 2>/dev/null | head -n 1 || true); [ -n \"\$v\" ] && break; fi; done; fi; " +
                "printf '%s\\n' \"\$v\""
        ).output.trim().lines().firstOrNull { it.isNotBlank() }.orEmpty()

        val installedOut = runExec(
            activeSession,
            "ls -1 ${VerifiedBaseline.FEATURES_ROOT_PATH} 2>/dev/null || true"
        ).output.lines().map { it.trim() }.filter { it.isNotBlank() }

        val disabledOut = runExec(
            activeSession,
            "for d in ${VerifiedBaseline.FEATURES_ROOT_PATH}/*; do [ -f \"\$d/DISABLED\" ] && basename \"\$d\"; done 2>/dev/null || true"
        ).output.lines().map { it.trim() }.filter { it.isNotBlank() }.toSet()

        val backupSet = backupFolders.toSet()
        val installedSet = installedOut.toSet()

        // Fetch per-module modified hint, version hint, remote uninstall.sh and check-clean.sh availability
        val featureMetaRaw = if (installedOut.isNotEmpty()) {
            runExec(
                activeSession,
                "for d in ${VerifiedBaseline.FEATURES_ROOT_PATH}/*; do [ -d \"\$d\" ] || continue; b=\$(basename \"\$d\"); " +
                    "dt=\$(date -r \"\$d\" '+%Y-%m-%d %H:%M' 2>/dev/null || echo ''); " +
                    "u=\$([ -f $qRemote/\"\$b\"/uninstall.sh ] && echo YES || echo NO); " +
                    "c=\$([ -f $qRemote/\"\$b\"/check-clean.sh ] && echo YES || echo NO); " +
                    "mv=''; " +
                    "for vf in \"\$d/VERSION\" \"\$d/version.txt\"; do if [ -s \"\$vf\" ]; then mv=\$(head -n 1 \"\$vf\" 2>/dev/null | tr -d '\\r\\t'); break; fi; done; " +
                    "if [ -z \"\$mv\" ]; then for gf in \"\$d/apply.sh\" \"\$d/feature.sh\" \"\$d/install.sh\" \"\$d/run.sh\"; do if [ -f \"\$gf\" ]; then mv=\$(grep -m1 -Eo 'v[0-9]+(\\.[0-9]+)*' \"\$gf\" 2>/dev/null | head -n 1 | tr -d '\\r\\t' || true); [ -n \"\$mv\" ] && break; fi; done; fi; " +
                    "printf '%s\\t%s\\t%s\\t%s\\t%s\\n' \"\$b\" \"\$dt\" \"\$u\" \"\$c\" \"\$mv\"; done 2>/dev/null || true"
            ).output
        } else ""
        val featureDates = mutableMapOf<String, String>()
        val featureHasUninstall = mutableMapOf<String, Boolean>()
        val featureHasCheckClean = mutableMapOf<String, Boolean>()
        val featureVersions = mutableMapOf<String, String>()
        featureMetaRaw.lineSequence().forEach { line ->
            val parts = line.split('\t')
            if (parts.size >= 3) {
                val id = parts[0].trim()
                featureDates[id] = parts[1].trim()
                featureHasUninstall[id] = parts[2].trim() == "YES"
                if (parts.size >= 4) {
                    featureHasCheckClean[id] = parts[3].trim() == "YES"
                }
                if (parts.size >= 5) {
                    featureVersions[id] = parts[4].trim()
                }
            }
        }

        val installedComponents = installedOut.sorted().map { id ->
            InstalledComponentInfo(
                id = id,
                status = if (id in disabledOut) ModuleInstallStatus.DISABLED else ModuleInstallStatus.INSTALLED,
                hasBackup = id in backupSet,
                modifiedHint = featureDates[id].orEmpty(),
                versionHint = featureVersions[id].orEmpty(),
                hasRemoteUninstallScript = featureHasUninstall[id] == true || hasRemoteUninstallAll,
                hasCheckCleanScript = featureHasCheckClean[id] == true,
            )
        }

        val statusMap = knownModuleIds.associateWith { id ->
            when {
                id in disabledOut -> ModuleInstallStatus.DISABLED
                id in installedSet -> ModuleInstallStatus.INSTALLED
                else -> ModuleInstallStatus.NOT_INSTALLED
            }
        }

        val fwLabel = when (firmwareCompatibility) {
            FirmwareCompatibility.TESTED_WAVE4 -> "$fw (Doğrulanmış Wave 4)"
            FirmwareCompatibility.UNVERIFIED_WAVE4 -> "$fw (Doğrulanmamış — dikkatli olun)"
            FirmwareCompatibility.FORBIDDEN_WAVE2 -> "$fw (YASAKLI WAVE 2!)"
            FirmwareCompatibility.UNKNOWN -> "otomatik tespit edilemedi"
        }

        onLog("• Mimari: ${arch.ifBlank { "?" }} | Firmware: $fwLabel")
        onLog("• /var/temp boş alan: ${freeSpace.ifBlank { "bilinmiyor" }} | Yedekler: ${backupFolders.size} klasör")
        onLog("• Uzak paket: install-all.sh/_framework=${if (hasRemotePkg) "Var" else "Yok"}, uninstall-all.sh=${if (hasRemoteUninstallAll) "Var" else "Yok"}")
        onLog("• Framework: boot-apply.sh=${if (hasBootApply) "Var" else "Yok"}, preload-sync.sh=${if (hasPreloadSync) "Var" else "Yok"}, servis=$serviceState")
        if (rawVersionHint.isNotBlank()) {
            onLog("• Tespit edilen sürüm ipucu: $rawVersionHint")
        } else if (hasBootApply || installedSet.isNotEmpty()) {
            onLog("• Sürüm bilgisi: NAC üzerinde sabit sürüm dosyası yok (${bootApplyMeta.ifBlank { "tarih/MD5 okunamadı" }}).")
        }
        onLog("• Kurulu modül: ${installedSet.size}${if (installedSet.isNotEmpty()) " (${installedOut.sorted().joinToString(", ")})" else ""}")
        if (waveWarning != null) onLog("⚠ $waveWarning")
        if (firmwareCompatibility == FirmwareCompatibility.UNVERIFIED_WAVE4) {
            onLog("⚠ UYARI: Tespit edilen firmware ($fw) v2.1 doğrulama listesinde (${VerifiedBaseline.TESTED_FIRMWARES.joinToString(", ")}) görünmüyor. Dikkatli ilerleyin.")
        }

        return RemoteScanResult(
            deviceInfo = NacDeviceInfo(
                isConnected = true,
                hostFingerprint = fingerprint,
                architecture = arch,
                firmwareHint = fw,
                firmwareCompatibility = firmwareCompatibility,
                waveWarning = waveWarning,
                freeSpaceTemp = freeSpace,
                backupFolders = backupFolders,
                hasRemotePackage = hasRemotePkg,
                hasRemoteUninstallAll = hasRemoteUninstallAll,
                hasFrameworkService = hasService,
                serviceState = serviceState,
                hasBootApply = hasBootApply,
                hasPreloadSync = hasPreloadSync,
                bootApplyMeta = bootApplyMeta,
                installedVersionHint = rawVersionHint,
                installedComponents = installedComponents,
                lastScannedMillis = System.currentTimeMillis(),
            ),
            featureStatuses = statusMap,
        )
    }

    suspend fun verifyBackups(onLog: (String) -> Unit): Result<List<String>> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val root = VerifiedBaseline.BACKUP_ROOT_PATH
            onLog("$ ls -la $root")
            val res = runExec(active, "ls -la ${shellQuote(root)} 2>&1 || true")
            res.output.lines().filter { it.isNotBlank() }.forEach { onLog(it) }
            val listRes = runExec(active, "ls -1 ${shellQuote(root)} 2>/dev/null || true")
            listRes.output.lines().map { it.trim() }.filter { it.isNotBlank() }
        }
    }

    /**
     * Strictly follows nac_unchained (Omelnyk55) v2.1 clean-upgrade procedure:
     * validates target path safety, deletes stale folder completely, recreates it,
     * and uploads the ENTIRE extracted repository verbatim.
     *
     * Fast path: builds a safe POSIX/USTAR single .tar archive locally, checks that
     * the NAC has `tar` and enough free space (~2.2x archive size), transfers the
     * single file over SFTP, verifies exact byte size and MD5 on the NAC before
     * extracting, removes the temp .tar, and fixes script executable bits.
     * Falls back seamlessly to file-by-file SFTP if `tar` or 2x space is unavailable.
     */
    suspend fun uploadPackage(
        extractedRoot: File,
        remotePath: String,
        onProgress: (Float, String) -> Unit,
        onLog: (String) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("SSH connection required.")
            require(File(extractedRoot, "_framework").isDirectory) {
                "Security error: _framework folder missing from package."
            }
            require(File(extractedRoot, "install-all.sh").isFile) {
                "Security error: install-all.sh missing from package."
            }
            require(File(extractedRoot, "uninstall-all.sh").isFile) {
                "Security error: uninstall-all.sh missing from package."
            }

            val targetBase = validateSafeStagePath(remotePath)
            val parentDir = targetBase.substringBeforeLast('/').ifBlank { "/" }
            val remoteTarPath = "$parentDir/.nac_unchained_stage.tar"

            // Official v2.1 upgrade rule: remove old folder and stale temp tar completely.
            val wipeCmd = "rm -rf ${shellQuote(targetBase)} ${shellQuote(remoteTarPath)} && mkdir -p ${shellQuote(targetBase)}"
            onLog("• Cleaning $targetBase (v2.1 clean upgrade rule)…")
            onLog("$ $wipeCmd")
            val wipeCode = runExecStreaming(active, wipeCmd, onLog)
            if (wipeCode != 0) {
                error("Failed to clean/recreate $targetBase (exit code: $wipeCode).")
            }

            // Build local single-archive .tar first (fast, deterministic, path-traversal safe).
            val localTarFile = File(appContext.cacheDir, "nac_unchained_stage.tar")
            val canTryTar = runCatching {
                onProgress(0.05f, "Packaging archive…")
                TarArchiveBuilder.buildFromDirectory(
                    sourceDir = extractedRoot,
                    outputTarFile = localTarFile,
                )
            }.onFailure { err ->
                onLog("• Single-archive tar build skipped: ${err.localizedMessage}. Falling back to SFTP.")
            }.getOrNull()

            try {
                if (canTryTar != null) {
                    val tarCmd = resolveRemoteTarCommand(active)
                    val availKb = runExec(active, "df -Pk ${shellQuote(parentDir)} 2>/dev/null | awk 'NR==2{print \$4}'")
                        .output.trim().toLongOrNull() ?: 0L
                    val requiredBytes = (canTryTar.sizeBytes * 22L) / 10L + (2L * 1024L * 1024L)
                    val availBytes = availKb * 1024L
                    val hasSpace = availBytes == 0L || availBytes >= requiredBytes

                    if (tarCmd != null && hasSpace) {
                        val sizeMb = "%.2f".format(canTryTar.sizeBytes / (1024f * 1024f))
                        onLog("• Tek arşiv yükleniyor ($sizeMb MB, ${canTryTar.fileCount} dosya, MD5 ${canTryTar.md5.take(8)}…, araç: $tarCmd)…")
                        val sftp = active.openChannel("sftp") as ChannelSftp
                        sftp.connect(CHANNEL_CONNECT_TIMEOUT_MS)
                        try {
                            val totalBytes = canTryTar.sizeBytes.coerceAtLeast(1L)
                            var sentBytes = 0L
                            val monitor = object : SftpProgressMonitor {
                                override fun init(op: Int, src: String?, dest: String?, max: Long) {}
                                override fun count(count: Long): Boolean {
                                    sentBytes += count
                                    val frac = (sentBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                                    onProgress(0.10f + frac * 0.72f, "TAR ${(frac * 100).toInt()}% ($sizeMb MB)")
                                    return true
                                }
                                override fun end() {}
                            }
                            FileInputStream(localTarFile).use { fis ->
                                sftp.put(fis, remoteTarPath, monitor, ChannelSftp.OVERWRITE)
                            }
                        } finally {
                            sftp.disconnect()
                        }

                        // Verify uploaded .tar size & MD5 directly on the NAC before extracting.
                        onProgress(0.84f, "Verifying archive on NAC…")
                        val remoteSize = runExec(active, "wc -c < ${shellQuote(remoteTarPath)} 2>/dev/null || echo -1")
                            .output.trim().toLongOrNull() ?: -1L
                        if (remoteSize != canTryTar.sizeBytes) {
                            runExec(active, "rm -f ${shellQuote(remoteTarPath)}")
                            error("Remote archive size mismatch (expected ${canTryTar.sizeBytes} B, got $remoteSize B).")
                        }

                        val hasMd5Sum = runExec(active, "command -v md5sum >/dev/null 2>&1 && echo YES || echo NO")
                            .output.trim() == "YES"
                        val hasOpenSsl = if (!hasMd5Sum) {
                            runExec(active, "command -v openssl >/dev/null 2>&1 && echo YES || echo NO")
                                .output.trim() == "YES"
                        } else false

                        if (hasMd5Sum || hasOpenSsl) {
                            val md5Cmd = if (hasMd5Sum) {
                                "md5sum ${shellQuote(remoteTarPath)} | awk '{print \$1}'"
                            } else {
                                "openssl md5 -r ${shellQuote(remoteTarPath)} | awk '{print \$1}'"
                            }
                            val remoteMd5 = runExec(active, md5Cmd, timeoutMs = 30_000).output.trim().lowercase()
                            if (remoteMd5 != canTryTar.md5.lowercase()) {
                                runExec(active, "rm -f ${shellQuote(remoteTarPath)}")
                                error("Remote archive MD5 mismatch (expected ${canTryTar.md5.take(10)}…, got ${remoteMd5.take(10)}…).")
                            }
                            onLog("✓ Archive integrity verified on NAC (size + MD5).")
                        } else {
                            onLog("• md5sum/openssl unavailable on NAC; archive size verified ($remoteSize B).")
                        }

                        // Extract archive cleanly & remove temp tar immediately.
                        onProgress(0.92f, "Extracting on NAC…")
                        val extractCmd = "$tarCmd -xf ${shellQuote(remoteTarPath)} -C ${shellQuote(targetBase)}"
                        onLog("$ $tarCmd -xf … -C $targetBase")
                        val extractRes = runExec(active, extractCmd, timeoutMs = 60_000)
                        runExec(active, "rm -f ${shellQuote(remoteTarPath)}")
                        if (extractRes.exitCode == 0) {
                            runExec(
                                active,
                                "find ${shellQuote(targetBase)} -name '*.sh' -exec chmod 755 {} \\; 2>/dev/null || true",
                                timeoutMs = 30_000,
                            )
                            onProgress(1f, "Extracted (${canTryTar.fileCount} files)")
                            onLog("✓ Tek arşiv TAR aktarımı ve açma tamamlandı (${canTryTar.fileCount} dosya).")
                            return@runCatching
                        } else {
                            val errDetail = listOf(extractRes.stderr, extractRes.output)
                                .map { it.trim() }
                                .firstOrNull { it.isNotBlank() }
                                .orEmpty()
                                .take(200)
                            onLog("⚠ TAR açma başarısız (kod ${extractRes.exitCode}${if (errDetail.isNotBlank()) ": $errDetail" else ""}). Klasör temizlenip dosya dosya SFTP yedeğine geçiliyor…")
                            val reWipeCode = runExec(
                                active,
                                "rm -rf ${shellQuote(targetBase)} && mkdir -p ${shellQuote(targetBase)}",
                            ).exitCode
                            if (reWipeCode != 0) {
                                error("TAR sonrası hedef klasör temizlenemedi (kod: $reWipeCode).")
                            }
                        }
                    } else {
                        val reason = if (tarCmd == null) {
                            "NAC üzerinde tar veya busybox tar bulunamadı"
                        } else {
                            "2x tar açma için boş alan yetersiz"
                        }
                        onLog("• Tek arşiv TAR atlandı ($reason). Otomatik olarak dosya dosya SFTP aktarımı kullanılıyor…")
                    }
                }
            } finally {
                runCatching { localTarFile.delete() }
            }

            // Fallback: file-by-file SFTP upload (verbatim).
            val filesToUpload = mutableListOf<Pair<File, String>>()
            extractedRoot.listFiles().orEmpty().sortedBy { it.name }.forEach { child ->
                collectFiles(child, extractedRoot, filesToUpload)
            }

            require(filesToUpload.isNotEmpty()) { "No files found to upload." }
            onLog("• Uploading ${filesToUpload.size} files via SFTP to $targetBase…")

            val sftp = active.openChannel("sftp") as ChannelSftp
            sftp.connect(CHANNEL_CONNECT_TIMEOUT_MS)
            try {
                val createdDirs = mutableSetOf<String>()
                filesToUpload.forEachIndexed { idx, (localFile, relativePath) ->
                    val remoteFile = "$targetBase/$relativePath"
                    val parent = remoteFile.substringBeforeLast('/')
                    if (parent.isNotBlank() && parent !in createdDirs) {
                        ensureRemoteDir(sftp, parent, createdDirs)
                    }
                    FileInputStream(localFile).use { fis ->
                        sftp.put(fis, remoteFile, ChannelSftp.OVERWRITE)
                    }
                    if (relativePath.endsWith(".sh")) {
                        runCatching { sftp.chmod(493, remoteFile) } // 0755
                    }
                    val fraction = (idx + 1).toFloat() / filesToUpload.size.toFloat()
                    onProgress(fraction, "SFTP (${idx + 1}/${filesToUpload.size}): $relativePath")
                }
            } finally {
                sftp.disconnect()
            }
            onLog("✓ ${filesToUpload.size} files uploaded via SFTP.")
        }
    }

    /**
     * Mandatory post-upload verification on the NAC unit itself:
     * checks existence, exact byte size, and MD5 checksum for every file in the manifest.
     * Refuses to pass if any file is missing, differs in size, or has an MD5 mismatch.
     */
    suspend fun verifyRemotePackage(
        remotePath: String,
        manifest: List<FileIntegrityEntry>,
        onProgress: (Float, String) -> Unit,
        onLog: (String) -> Unit,
    ): Result<RemoteVerificationReport> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val targetBase = validateSafeStagePath(remotePath)
            val qBase = shellQuote(targetBase)
            require(manifest.isNotEmpty()) { "Doğrulanacak dosya manifesti boş." }

            onProgress(0.2f, "NAC üzerinde dosya boyutu kontrol ediliyor…")
            onLog("• Uzak bütünlük kontrolü başlatıldı (${manifest.size} dosya: isim, boyut, MD5)…")

            // 1. Check md5sum availability on NAC
            val hasMd5Sum = runExec(active, "command -v md5sum >/dev/null 2>&1 && echo YES || echo NO")
                .output.trim() == "YES"
            val hasOpenSslMd5 = if (!hasMd5Sum) {
                runExec(active, "command -v openssl >/dev/null 2>&1 && echo YES || echo NO")
                    .output.trim() == "YES"
            } else false

            // 2. Gather remote file sizes in a single fast command
            val sizeCmd = "cd $qBase && find . -type f | sort | while IFS= read -r f; do sz=\$(wc -c < \"\$f\" 2>/dev/null || echo -1); printf '%s\\t%s\\n' \"\$sz\" \"\${f#./}\"; done"
            val sizeOut = runExec(active, sizeCmd, timeoutMs = 45_000).output
            val remoteSizes = mutableMapOf<String, Long>()
            sizeOut.lineSequence().forEach { line ->
                val tab = line.indexOf('\t')
                if (tab > 0) {
                    val sz = line.substring(0, tab).trim().toLongOrNull() ?: -1L
                    val rel = line.substring(tab + 1).trim()
                    if (rel.isNotBlank()) remoteSizes[rel] = sz
                }
            }

            // 3. Gather remote MD5 hashes
            onProgress(0.6f, "NAC üzerinde MD5 özetleri hesaplanıyor…")
            val remoteMd5s = mutableMapOf<String, String>()
            var fallbackWarning: String? = null
            when {
                hasMd5Sum -> {
                    val md5Cmd = "cd $qBase && find . -type f | sort | while IFS= read -r f; do md5sum \"\$f\"; done"
                    val md5Out = runExec(active, md5Cmd, timeoutMs = 60_000).output
                    md5Out.lineSequence().forEach { line ->
                        val match = Regex("""^([0-9a-fA-F]{32})\s+\*?\.?/?(.+)$""").find(line.trim())
                        if (match != null) {
                            remoteMd5s[match.groupValues[2].trim()] = match.groupValues[1].lowercase()
                        }
                    }
                }
                hasOpenSslMd5 -> {
                    val md5Cmd = "cd $qBase && find . -type f | sort | while IFS= read -r f; do h=\$(openssl dgst -md5 -r \"\$f\" | awk '{print \$1}'); printf '%s  %s\\n' \"\$h\" \"\${f#./}\"; done"
                    val md5Out = runExec(active, md5Cmd, timeoutMs = 60_000).output
                    md5Out.lineSequence().forEach { line ->
                        val match = Regex("""^([0-9a-fA-F]{32})\s+(.+)$""").find(line.trim())
                        if (match != null) {
                            remoteMd5s[match.groupValues[2].trim()] = match.groupValues[1].lowercase()
                        }
                    }
                }
                else -> {
                    fallbackWarning = "NAC ünitesinde md5sum ve openssl bulunamadı; yalnızca dosya adı ve bayt boyutu doğrulanabildi."
                    onLog("⚠ UYARI: $fallbackWarning")
                }
            }

            val missingFiles = mutableListOf<String>()
            val sizeMismatches = mutableListOf<String>()
            val md5Mismatches = mutableListOf<String>()
            var matched = 0

            manifest.forEach { entry ->
                val remoteSize = remoteSizes[entry.relativePath]
                if (remoteSize == null || remoteSize < 0L) {
                    missingFiles.add(entry.relativePath)
                    return@forEach
                }
                if (remoteSize != entry.sizeBytes) {
                    sizeMismatches.add("${entry.relativePath} (yerel: ${entry.sizeBytes} B, NAC: $remoteSize B)")
                    return@forEach
                }
                if (fallbackWarning == null) {
                    val remoteHash = remoteMd5s[entry.relativePath]
                    if (remoteHash == null || !remoteHash.equals(entry.md5, ignoreCase = true)) {
                        md5Mismatches.add("${entry.relativePath} (yerel: ${entry.md5.take(8)}, NAC: ${remoteHash?.take(8) ?: "yok"})")
                        return@forEach
                    }
                }
                matched++
            }

            val passed = missingFiles.isEmpty() && sizeMismatches.isEmpty() && md5Mismatches.isEmpty()
            onProgress(
                1f,
                if (passed) "Uzak doğrulama geçti ($matched/${manifest.size})" else "Uzak doğrulama BAŞARISIZ!"
            )

            if (passed) {
                if (fallbackWarning == null) {
                    onLog("✓ NAC bütünlük doğrulaması GEÇTİ: $matched/${manifest.size} dosya (isim, boyut ve MD5 birebir eşleşti).")
                } else {
                    onLog("⚠ NAC isim+boyut doğrulaması geçti ($matched/${manifest.size}); MD5 aracı ünitede yok.")
                }
            } else {
                onLog("✗ NAC bütünlük doğrulaması BAŞARISIZ! install-all.sh güvenlik için çalıştırılmayacak.")
                if (missingFiles.isNotEmpty()) {
                    onLog("✗ Eksik dosyalar (${missingFiles.size}): ${missingFiles.take(5).joinToString(", ")}")
                }
                if (sizeMismatches.isNotEmpty()) {
                    onLog("✗ Boyut uyuşmayan (${sizeMismatches.size}): ${sizeMismatches.take(3).joinToString("; ")}")
                }
                if (md5Mismatches.isNotEmpty()) {
                    onLog("✗ MD5 uyuşmayan (${md5Mismatches.size}): ${md5Mismatches.take(3).joinToString("; ")}")
                }
            }

            RemoteVerificationReport(
                passed = passed,
                totalChecked = manifest.size,
                matchedCount = matched,
                missingFiles = missingFiles,
                sizeMismatches = sizeMismatches,
                md5Mismatches = md5Mismatches,
                usedFallbackWarning = fallbackWarning,
            )
        }
    }

    /**
     * Safely applies user pre-install config overrides AFTER the untouched repo has passed
     * both local and remote integrity gates. Writes strictly Unix LF line endings and verifies
     * remote byte size & MD5 of every overridden config file.
     */
    suspend fun applyRemoteConfigOverrides(
        remotePath: String,
        extractedRoot: File,
        overrides: Map<String, Map<String, String>>,
        onLog: (String) -> Unit,
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val activeEntries = overrides.filterValues { it.isNotEmpty() }
            if (activeEntries.isEmpty()) return@runCatching 0
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val targetBase = validateSafeStagePath(remotePath)
            val canonicalRoot = extractedRoot.canonicalPath.trimEnd(File.separatorChar) + File.separator

            val sftp = active.openChannel("sftp") as ChannelSftp
            sftp.connect(CHANNEL_CONNECT_TIMEOUT_MS)
            var appliedCount = 0
            try {
                for ((relPath, kv) in activeEntries.toSortedMap()) {
                    require(PackageConfigScanner.isSafeConfigPath(relPath)) {
                        "Unsafe config file path rejected: $relPath"
                    }
                    val localFile = File(extractedRoot, relPath)
                    if (!localFile.exists() || !localFile.canonicalPath.startsWith(canonicalRoot)) {
                        onLog("• Config skipped (missing in package): $relPath")
                        continue
                    }
                    val originalText = localFile.readText(Charsets.UTF_8)
                    val updatedText = PackageConfigScanner.applyOverridesToText(originalText, kv)
                    if (updatedText == originalText.replace("\r\n", "\n").replace('\r', '\n')) {
                        continue
                    }
                    val bytes = updatedText.toByteArray(Charsets.UTF_8)
                    val remoteFile = "$targetBase/$relPath"
                    ByteArrayInputStream(bytes).use { bis ->
                        sftp.put(bis, remoteFile, ChannelSftp.OVERWRITE)
                    }
                    val expectedSize = bytes.size.toLong()
                    val remoteSize = runExec(active, "wc -c < ${shellQuote(remoteFile)} 2>/dev/null || echo -1")
                        .output.trim().toLongOrNull() ?: -1L
                    if (remoteSize != expectedSize) {
                        error("Config override size mismatch for $relPath ($expectedSize vs $remoteSize B)")
                    }
                    val localMd5 = MessageDigest.getInstance("MD5")
                        .digest(bytes).joinToString("") { "%02x".format(it) }
                    val hasMd5Sum = runExec(active, "command -v md5sum >/dev/null 2>&1 && echo YES || echo NO")
                        .output.trim() == "YES"
                    if (hasMd5Sum) {
                        val remoteMd5 = runExec(active, "md5sum ${shellQuote(remoteFile)} | awk '{print \$1}'")
                            .output.trim().lowercase()
                        if (remoteMd5 != localMd5) {
                            error("Config override MD5 mismatch for $relPath")
                        }
                    }
                    appliedCount += kv.size
                    onLog("✓ Config applied (LF): $relPath (${kv.keys.sorted().joinToString(", ")})")
                }
            } finally {
                sftp.disconnect()
            }
            appliedCount
        }
    }

    suspend fun installModules(
        remotePath: String,
        moduleIds: List<String>,
        autoClusterAnswer: String? = null,
        onLog: (String) -> Unit,
        onPrompt: (InteractivePrompt?) -> Unit = {},
        onRunningChanged: (Boolean) -> Unit = {},
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val base = validateSafeStagePath(remotePath)
            val qBase = shellQuote(base)
            val hasInstallAll = runExec(active, "test -f $qBase/install-all.sh && echo YES || echo NO")
                .output.trim() == "YES"
            if (!hasInstallAll) {
                error("Resmi install-all.sh scripti NAC üzerinde ($base) bulunamadı. Kurulum durduruldu.")
            }
            val backupsBefore = listBackupFolders(active)
            onLog("• Kurulum öncesi yedek durumu: ${backupsBefore.size} klasör (${VerifiedBaseline.BACKUP_ROOT_PATH}/).")

            val numArgs = moduleIds.map { id ->
                val safeId = sanitizeModuleId(id)
                safeId.takeWhile { it.isDigit() }.ifBlank { safeId }
            }.distinct()
            val quotedArgs = numArgs.joinToString(" ") { shellQuote(it) }
            val cmd = "cd $qBase && sh install-all.sh $quotedArgs"
            onLog("$ $cmd")
            var autoClusterSent = false
            val promptInterceptor: (InteractivePrompt?) -> Unit = { prompt ->
                if (prompt != null && !autoClusterSent && autoClusterAnswer != null && isClusterChoicePrompt(prompt)) {
                    autoClusterSent = true
                    val label = if (autoClusterAnswer.isEmpty()) "Enter (keep existing)" else autoClusterAnswer
                    onLog("• Auto-reply (pre-install config): $label")
                    runCatching {
                        interactiveOut?.let { out ->
                            out.write((autoClusterAnswer + "\n").toByteArray(Charsets.UTF_8))
                            out.flush()
                        }
                    }
                    onPrompt(null)
                } else {
                    onPrompt(prompt)
                }
            }
            val res = runExecStreaming(
                activeSession = active,
                command = cmd,
                onLog = onLog,
                interactive = true,
                onPrompt = promptInterceptor,
                onRunningChanged = onRunningChanged,
            )
            if (res != 0) error("install-all.sh çıkış kodu $res ile sonlandı.")
            val backupsAfter = listBackupFolders(active)
            logBackupAudit(backupsBefore, backupsAfter, "Kurulum", onLog)
            onLog("✓ Seçili modüller resmi install-all.sh ile kuruldu (${numArgs.joinToString(", ")}).")
            onLog("TALİMAT: Tüm işlemler tamamlandığında değişikliklerin devreye girmesi için NAC ünitesini bir kez yeniden başlatın.")
        }
    }

    private fun isClusterChoicePrompt(prompt: InteractivePrompt): Boolean {
        val combined = (prompt.contextLines + prompt.promptText).joinToString(" ").lowercase()
        val mentionsClusterOrPreset = combined.contains("cirocco") ||
            combined.contains("visteon") ||
            combined.contains("3008") ||
            combined.contains("5008") ||
            combined.contains("508") ||
            combined.contains("c5 aircross") ||
            combined.contains("2008") ||
            combined.contains("corsa") ||
            combined.contains("car model") ||
            combined.contains("vehicle") ||
            combined.contains("preset")
        val mentionsPrompt = combined.contains("cluster") || combined.contains("choice") ||
            combined.contains("select") || combined.contains("choose") ||
            combined.contains("1") || combined.contains("2") || combined.contains("enter")
        return mentionsClusterOrPreset && mentionsPrompt
    }

    suspend fun uninstallModules(
        remotePath: String,
        moduleIds: List<String>,
        onLog: (String) -> Unit,
        onPrompt: (InteractivePrompt?) -> Unit = {},
        onRunningChanged: (Boolean) -> Unit = {},
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val base = validateSafeStagePath(remotePath)
            val qBase = shellQuote(base)
            val backupsBefore = listBackupFolders(active)
            onLog("• Kaldırma öncesi yedek durumu: ${backupsBefore.size} klasör (${VerifiedBaseline.BACKUP_ROOT_PATH}/).")

            // Pre-uninstall check: ensure official uninstall script actually exists on NAC
            for (id in moduleIds) {
                val safeId = sanitizeModuleId(id)
                val numPrefix = safeId.takeWhile { it.isDigit() }.ifBlank { safeId }
                val hasModUninstall = runExec(active, "test -f $qBase/${shellQuote("$safeId/uninstall.sh")} && echo YES || echo NO")
                    .output.trim() == "YES"
                val hasAllUninstall = runExec(active, "test -f $qBase/uninstall-all.sh && echo YES || echo NO")
                    .output.trim() == "YES"
                if (!hasModUninstall && !hasAllUninstall) {
                    error("Resmi kaldırma scripti NAC üzerinde ($base) bulunamadı. Önce doğrulanmış paketi araca aktarın.")
                }

                val cmd = if (hasModUninstall) {
                    "cd $qBase && sh ${shellQuote("$safeId/uninstall.sh")}"
                } else {
                    "cd $qBase && sh uninstall-all.sh ${shellQuote(numPrefix)}"
                }
                onLog("• Ön kontrol geçti: resmi kaldırma scripti bulundu (kullanıcı payload/config silinir, fabrika yedekleri korunur).")
                onLog("$ $cmd")
                val res = runExecStreaming(
                    activeSession = active,
                    command = cmd,
                    onLog = onLog,
                    interactive = true,
                    onPrompt = onPrompt,
                    onRunningChanged = onRunningChanged,
                )
                if (res != 0) error("$safeId kaldırma işlemi çıkış kodu $res ile sonlandı.")
                onLog("✓ $safeId kaldırıldı.")
            }

            val backupsAfter = listBackupFolders(active)
            logBackupAudit(backupsBefore, backupsAfter, "Kaldırma", onLog)

            // Post-uninstall check: confirm framework service cleanup when the last module was removed
            val remainingCount = runExec(
                active,
                "ls -1 ${VerifiedBaseline.FEATURES_ROOT_PATH} 2>/dev/null | wc -l || echo 0"
            ).output.trim().toIntOrNull() ?: 0
            val serviceStillExists = runExec(
                active,
                "test -f /etc/systemd/system/${VerifiedBaseline.SERVICE_NAME} && echo YES || echo NO"
            ).output.trim() == "YES"
            if (remainingCount == 0) {
                if (!serviceStillExists) {
                    onLog("✓ Son modül kaldırıldı ve ${VerifiedBaseline.SERVICE_NAME} temizlendi.")
                } else {
                    onLog("⚠ UYARI: Kurulu modül kalmadı ancak ${VerifiedBaseline.SERVICE_NAME} hâlâ mevcut görünüyor.")
                }
            } else {
                onLog("• Kalan kurulu modül sayısı: $remainingCount (servis korunuyor).")
            }
            onLog("TALİMAT: Kaldırma işleminin etkinleşmesi için NAC ünitesini yeniden başlatın.")
        }
    }

    suspend fun uninstallAllModules(
        remotePath: String,
        onLog: (String) -> Unit,
        onPrompt: (InteractivePrompt?) -> Unit = {},
        onRunningChanged: (Boolean) -> Unit = {},
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val base = validateSafeStagePath(remotePath)
            val qBase = shellQuote(base)

            val hasAllUninstall = runExec(active, "test -f $qBase/uninstall-all.sh && echo YES || echo NO")
                .output.trim() == "YES"
            if (!hasAllUninstall) {
                val perModCount = runExec(
                    active,
                    "for d in ${VerifiedBaseline.FEATURES_ROOT_PATH}/*; do [ -d \"\$d\" ] || continue; b=\$(basename \"\$d\"); [ -f $qBase/\"\$b\"/uninstall.sh ] && echo \"\$b\"; done 2>/dev/null | wc -l || echo 0"
                ).output.trim().toIntOrNull() ?: 0
                val hint = if (perModCount > 0) {
                    " Tekil $perModCount modül için uninstall.sh mevcut; Modüller sekmesinden tek tek kaldırabilir veya doğru sürümün uninstall-all.sh paketini aktarabilirsiniz."
                } else {
                    " Önce araçtaki sürümle eşleşen resmi paketi ($base) aktarın."
                }
                error("Resmi uninstall-all.sh scripti NAC üzerinde ($base) bulunamadı.$hint")
            }

            val backupsBefore = listBackupFolders(active)
            onLog("• Toplu kaldırma öncesi yedek durumu: ${backupsBefore.size} klasör (${VerifiedBaseline.BACKUP_ROOT_PATH}/).")
            onLog("• Not: Orijinal nac_unchained kuralı gereği kaldırma sırasında modüllerin kullanıcı payload/config dosyaları silinir; fabrika yedekleri korunur.")

            val cmd = "cd $qBase && sh uninstall-all.sh"
            onLog("• Toplu kaldırma başlatılıyor: resmi uninstall-all.sh bulundu.")
            onLog("$ $cmd")
            val res = runExecStreaming(
                activeSession = active,
                command = cmd,
                onLog = onLog,
                interactive = true,
                onPrompt = onPrompt,
                onRunningChanged = onRunningChanged,
            )
            if (res != 0) error("uninstall-all.sh çıkış kodu $res ile sonlandı.")

            val backupsAfter = listBackupFolders(active)
            logBackupAudit(backupsBefore, backupsAfter, "Toplu kaldırma", onLog)

            val remainingCount = runExec(
                active,
                "ls -1 ${VerifiedBaseline.FEATURES_ROOT_PATH} 2>/dev/null | wc -l || echo 0"
            ).output.trim().toIntOrNull() ?: 0
            val serviceStillExists = runExec(
                active,
                "test -f /etc/systemd/system/${VerifiedBaseline.SERVICE_NAME} && echo YES || echo NO"
            ).output.trim() == "YES"
            if (remainingCount == 0 && !serviceStillExists) {
                onLog("✓ Tüm modüller ve ${VerifiedBaseline.SERVICE_NAME} temizlendi. Orijinal yedekler ${VerifiedBaseline.BACKUP_ROOT_PATH}/ altında korunur.")
            } else {
                if (remainingCount > 0) {
                    onLog("⚠ UYARI: uninstall-all.sh tamamlandı ancak /opt/nac-unchained/features altında hâlâ $remainingCount klasör görünüyor.")
                }
                if (serviceStillExists) {
                    onLog("⚠ UYARI: ${VerifiedBaseline.SERVICE_NAME} hâlâ mevcut görünüyor.")
                }
            }
            onLog("TALİMAT: Kaldırma işleminin etkinleşmesi için NAC ünitesini yeniden başlatın.")
        }
    }

    private fun listBackupFolders(activeSession: Session): List<String> {
        return runExec(
            activeSession,
            "ls -1 ${shellQuote(VerifiedBaseline.BACKUP_ROOT_PATH)} 2>/dev/null || true"
        ).output.lines().map { it.trim() }.filter { it.isNotBlank() }.sorted()
    }

    private fun logBackupAudit(
        before: List<String>,
        after: List<String>,
        actionLabel: String,
        onLog: (String) -> Unit,
    ) {
        val beforeSet = before.toSet()
        val afterSet = after.toSet()
        val removed = (beforeSet - afterSet).sorted()
        val added = (afterSet - beforeSet).sorted()
        when {
            removed.isNotEmpty() -> {
                onLog("⚠ UYARI ($actionLabel): ${VerifiedBaseline.BACKUP_ROOT_PATH}/ altından şu yedek klasörleri eksilmiş görünüyor: ${removed.joinToString(", ")}. Yedekleri kontrol edin!")
            }
            before.isEmpty() && after.isEmpty() -> {
                onLog("• $actionLabel sonrası yedek durumu: ${VerifiedBaseline.BACKUP_ROOT_PATH}/ altında henüz klasör yok.")
            }
            else -> {
                val addedNote = if (added.isNotEmpty()) " (+yeni: ${added.joinToString(", ")})" else ""
                onLog("✓ Yedek doğrulaması ($actionLabel): Önceki ${before.size} yedek klasörünün tamamı korundu (toplam ${after.size})$addedNote.")
            }
        }
    }

    suspend fun toggleModuleDisabled(
        moduleId: String,
        disable: Boolean,
        onLog: (String) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val safeId = sanitizeModuleId(moduleId)
            val flagPath = shellQuote("${VerifiedBaseline.FEATURES_ROOT_PATH}/$safeId/DISABLED")
            val cmd = if (disable) "touch $flagPath" else "rm -f $flagPath"
            onLog("$ $cmd")
            val code = runExecStreaming(active, cmd, onLog)
            if (code != 0) error("Durum değiştirilemedi (kod: $code)")
            onLog("✓ $safeId ${if (disable) "geçici olarak devre dışı bırakıldı (DISABLED dosyası eklendi)" else "yeniden etkinleştirildi (DISABLED dosyası silindi)"}.")
        }
    }

    suspend fun runCheckClean(
        remotePath: String,
        moduleId: String,
        onLog: (String) -> Unit,
        onPrompt: (InteractivePrompt?) -> Unit = {},
        onRunningChanged: (Boolean) -> Unit = {},
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val base = validateSafeStagePath(remotePath)
            val safeId = sanitizeModuleId(moduleId)
            val cmd = "cd ${shellQuote(base)} && sh ${shellQuote("$safeId/check-clean.sh")}"
            onLog("$ $cmd")
            val code = runExecStreaming(
                activeSession = active,
                command = cmd,
                onLog = onLog,
                interactive = true,
                onPrompt = onPrompt,
                onRunningChanged = onRunningChanged,
            )
            if (code != 0) error("Kontrol scripti çıkış kodu $code ile döndü.")
            Unit
        }
    }

    suspend fun pullFactoryBackupsToFile(
        targetFile: File,
        onLog: (String) -> Unit,
    ): Result<List<String>> = SshBackupAndDiagHelper.pullFactoryBackupsToFile(session, targetFile, onLog)

    suspend fun runFeatureApplyStatus(
        remotePath: String,
        onLog: (String) -> Unit,
    ): Result<String> = SshBackupAndDiagHelper.runFeatureApplyStatus(session, remotePath, onLog)

    suspend fun runAllCheckClean(
        remotePath: String,
        onLog: (String) -> Unit,
    ): Result<Map<String, Boolean>> = SshBackupAndDiagHelper.runAllCheckClean(session, remotePath, onLog)

    suspend fun rebootUnit(onLog: (String) -> Unit): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val active = session?.takeIf { it.isConnected } ?: error("Aktif SSH oturumu yok.")
            val cmd = "sync; DBUS_SYSTEM_BUS_ADDRESS=unix:path=/run/dbus/system_bus_socket reboot || systemctl --force reboot"
            onLog("$ $cmd")
            runExecStreaming(active, cmd, onLog)
            disconnect()
            onLog("• Ünite yeniden başlatma komutu gönderildi. SSH oturumu kapatıldı.")
        }
    }

    fun disconnect() {
        interactiveOut = null
        runCatching { interactiveChannel?.disconnect() }
        interactiveChannel = null
        runCatching { session?.disconnect() }
        session = null
    }

    private fun validateSafeStagePath(raw: String): String {
        val cleaned = raw.trim().trimEnd('/').ifBlank { VerifiedBaseline.REMOTE_STAGE_PATH }
        require(cleaned.startsWith("/")) { "Uzak yol mutlak olmalıdır (örn. /var/temp/NAC_UNCHAINED)." }
        require(!cleaned.contains("..")) { "Güvensiz uzak klasör yolu (.. yasak)." }
        require(cleaned.matches(Regex("^/[A-Za-z0-9._/-]+$"))) { "Geçersiz uzak klasör yolu karakteri." }
        val segments = cleaned.split('/').filter { it.isNotBlank() }
        require(segments.size >= 3) {
            "Güvenlik engeli: '$cleaned' kök/sistem dizinine çok yakın; temizleme yalnızca /var/temp/<klasör> gibi güvenli alt dizinlerde yapılabilir."
        }
        val forbidden = setOf("/var/temp", "/var", "/opt", "/etc", "/usr", "/bin", "/lib", "/root")
        require(cleaned !in forbidden) { "Güvenlik engeli: '$cleaned' silinemez." }
        return cleaned
    }

    private fun collectFiles(file: File, root: File, out: MutableList<Pair<File, String>>) {
        if (file.isDirectory) {
            file.listFiles().orEmpty().sortedBy { it.name }.forEach { collectFiles(it, root, out) }
        } else {
            val rel = file.relativeTo(root).path.replace(File.separatorChar, '/')
            out.add(file to rel)
        }
    }

    private fun ensureRemoteDir(sftp: ChannelSftp, path: String, cache: MutableSet<String>) {
        val parts = path.split('/').filter { it.isNotBlank() }
        var current = if (path.startsWith('/')) "" else "."
        for (part in parts) {
            current = if (current == "/" || current.isEmpty()) "/$part" else "$current/$part"
            if (current in cache) continue
            val exists = runCatching {
                sftp.stat(current)
                true
            }.getOrDefault(false)
            if (!exists) {
                runCatching { sftp.mkdir(current) }
            }
            cache.add(current)
        }
    }

    private data class ExecResult(
        val exitCode: Int,
        val output: String,
        val stderr: String = "",
    )

    private fun resolveRemoteTarCommand(activeSession: Session): String? {
        val raw = runExec(activeSession, buildTarResolveShellCommand())
            .output
            .trim()
            .lines()
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        return raw.takeIf { it.isNotBlank() && isSafeTarCommand(it) }
    }

    private fun runExec(activeSession: Session, command: String, timeoutMs: Int = 15_000): ExecResult {
        val channel = activeSession.openChannel("exec") as ChannelExec
        channel.setCommand(command)
        channel.setPty(false)
        val outBuilder = StringBuilder()
        val errBuilder = StringBuilder()
        val deadline = System.currentTimeMillis() + timeoutMs.toLong()
        val outStream = channel.inputStream
        val errStream = channel.extInputStream
        try {
            channel.connect(timeoutMs.coerceIn(5_000, CHANNEL_CONNECT_TIMEOUT_MS))
            val outReader = BufferedReader(InputStreamReader(outStream))
            val errReader = BufferedReader(InputStreamReader(errStream))
            val buffer = CharArray(2048)
            while (true) {
                while (outReader.ready()) {
                    val read = outReader.read(buffer)
                    if (read <= 0) break
                    outBuilder.append(buffer, 0, read)
                }
                while (errReader.ready()) {
                    val read = errReader.read(buffer)
                    if (read <= 0) break
                    errBuilder.append(buffer, 0, read)
                }
                if (channel.isClosed) {
                    while (outReader.ready()) {
                        val read = outReader.read(buffer)
                        if (read <= 0) break
                        outBuilder.append(buffer, 0, read)
                    }
                    while (errReader.ready()) {
                        val read = errReader.read(buffer)
                        if (read <= 0) break
                        errBuilder.append(buffer, 0, read)
                    }
                    break
                }
                if (System.currentTimeMillis() > deadline) {
                    channel.disconnect()
                    break
                }
                Thread.sleep(35)
            }
        } finally {
            runCatching { outStream.close() }
            runCatching { errStream.close() }
        }
        val code = channel.exitStatus
        runCatching { channel.disconnect() }
        return ExecResult(code, outBuilder.toString(), errBuilder.toString())
    }

    private fun runExecStreaming(
        activeSession: Session,
        command: String,
        onLog: (String) -> Unit,
        interactive: Boolean = false,
        onPrompt: ((InteractivePrompt?) -> Unit)? = null,
        onRunningChanged: ((Boolean) -> Unit)? = null,
    ): Int {
        val channel = activeSession.openChannel("exec") as ChannelExec
        channel.setCommand(command)
        channel.setPty(interactive)
        if (interactive) {
            runCatching { channel.setPtyType("dumb") }
        }

        val stdoutReader = InputStreamReader(channel.inputStream, Charsets.UTF_8)
        val stderrReader = InputStreamReader(channel.extInputStream, Charsets.UTF_8)
        val outStream = if (interactive) channel.outputStream else null

        val pendingOut = StringBuilder()
        val pendingErr = StringBuilder()
        val recentLines = ArrayDeque<String>()
        var lastOutputAt = System.currentTimeMillis()
        var lastPromptEmittedKey: String? = null
        val charBuf = CharArray(1024)

        fun recordLine(rawLine: String, isErr: Boolean) {
            val clean = stripAnsi(rawLine).trimEnd()
            if (clean.isBlank()) return
            onLog(if (isErr) "! $clean" else clean)
            if (recentLines.size >= 8) recentLines.removeFirst()
            recentLines.addLast(clean)
        }

        fun consumeChunk(target: StringBuilder, text: String, isErr: Boolean) {
            for (ch in text) {
                when (ch) {
                    '\n' -> {
                        recordLine(target.toString(), isErr)
                        target.setLength(0)
                    }
                    '\r' -> {
                        // Ignore CR before LF; overwrite line on standalone CR if desired
                    }
                    else -> target.append(ch)
                }
            }
        }

        if (interactive) {
            interactiveOut = outStream
            interactiveChannel = channel
            onRunningChanged?.invoke(true)
        }

        try {
            channel.connect(CHANNEL_CONNECT_TIMEOUT_MS)

            while (true) {
                var gotAny = false
                while (stdoutReader.ready()) {
                    val read = stdoutReader.read(charBuf)
                    if (read <= 0) break
                    gotAny = true
                    consumeChunk(pendingOut, String(charBuf, 0, read), isErr = false)
                }
                while (stderrReader.ready()) {
                    val read = stderrReader.read(charBuf)
                    if (read <= 0) break
                    gotAny = true
                    consumeChunk(pendingErr, String(charBuf, 0, read), isErr = true)
                }

                if (gotAny) {
                    lastOutputAt = System.currentTimeMillis()
                    if (interactive && lastPromptEmittedKey != null) {
                        lastPromptEmittedKey = null
                        onPrompt?.invoke(null)
                    }
                } else if (interactive && onPrompt != null) {
                    val idleMs = System.currentTimeMillis() - lastOutputAt
                    if (idleMs >= 260L) {
                        val partial = stripAnsi(pendingOut.toString()).trim()
                        val lastLine = recentLines.lastOrNull().orEmpty()
                        val detectedText = when {
                            partial.isNotBlank() -> partial
                            looksLikePromptLine(lastLine) -> lastLine
                            else -> null
                        }
                        if (detectedText != null) {
                            val promptKey = "$detectedText|${recentLines.size}"
                            if (promptKey != lastPromptEmittedKey) {
                                lastPromptEmittedKey = promptKey
                                val context = recentLines.toList()
                                val prompt = buildInteractivePrompt(detectedText, context)
                                onLog("? $detectedText")
                                onPrompt.invoke(prompt)
                            }
                        }
                    }
                }

                if (channel.isClosed && !stdoutReader.ready() && !stderrReader.ready()) break
                Thread.sleep(55)
            }

            if (pendingOut.isNotEmpty()) recordLine(pendingOut.toString(), isErr = false)
            if (pendingErr.isNotEmpty()) recordLine(pendingErr.toString(), isErr = true)

            return channel.exitStatus
        } finally {
            if (interactive) {
                interactiveOut = null
                interactiveChannel = null
                onPrompt?.invoke(null)
                onRunningChanged?.invoke(false)
            }
            runCatching { channel.disconnect() }
        }
    }

    private fun stripAnsi(raw: String): String {
        return raw.replace(ANSI_ESCAPE_REGEX, "")
    }

    private fun looksLikePromptLine(line: String): Boolean {
        val t = line.trim()
        if (t.isBlank() || t.length > 220) return false
        val lower = t.lowercase()
        return t.endsWith("?") ||
            t.endsWith(":") ||
            lower.contains("[y/n]") ||
            lower.contains("(y/n)") ||
            lower.contains("[yes/no]") ||
            lower.contains("press enter") ||
            lower.contains("hit enter") ||
            lower.contains("enter to continue") ||
            lower.contains("enter numbers") ||
            lower.contains("enter your choice") ||
            lower.contains("select ") ||
            lower.contains("choose ") ||
            lower.contains("devam") ||
            lower.contains("seçin") ||
            lower.contains("onayla")
    }

    private fun buildInteractivePrompt(promptText: String, contextLines: List<String>): InteractivePrompt {
        val lower = promptText.lowercase()
        val combinedLower = (contextLines.takeLast(6) + promptText).joinToString(" ").lowercase()
        val isYesNo = lower.contains("y/n") ||
            lower.contains("yes/no") ||
            lower.contains("[y/") ||
            lower.contains("/n]") ||
            lower.contains("(y/") ||
            lower.contains("/n)")

        val suggestions = buildList {
            if (isYesNo) {
                add("y")
                add("n")
            }
            if (lower.contains("all") || combinedLower.contains("type all") || combinedLower.contains("'all'")) {
                add("all")
            }
            // Extract numbered choices if present in context or prompt (e.g. "1)", "2)", "1.", "2." for v2.1 6-car presets)
            val contextText = (contextLines + promptText).joinToString("\n")
            val numOptions = Regex("""(?:^|\n|\s)([1-9])[).]\s+[A-Za-z]""").findAll(contextText)
                .map { it.groupValues[1] }
                .distinct()
                .take(8)
                .toList()
            if (numOptions.size in 2..8 && !isYesNo) {
                addAll(numOptions)
            }
            if ((combinedLower.contains("cirocco") || combinedLower.contains("visteon")) && !isYesNo && numOptions.isEmpty()) {
                if ("1" !in this) add("1")
                if ("2" !in this) add("2")
            }
            if (lower.contains("enter") && !isYesNo && isEmpty()) {
                // Keep empty string button handled by UI Enter button
            }
            if (lower.contains("skip") && none { it.equals("skip", true) }) add("skip")
            if (lower.contains("quit") || lower.contains("exit")) add("q")
        }.distinct().take(8)

        val displayContext = contextLines.filterNot { it == promptText }.takeLast(6)
        return InteractivePrompt(
            promptText = promptText,
            contextLines = displayContext,
            suggestedReplies = suggestions,
            isYesNo = isYesNo,
        )
    }

    private fun collectLocalRoutes(): List<NetworkRoute> {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return emptyList()
        val routes = mutableListOf<NetworkRoute>()

        @Suppress("DEPRECATION")
        val networks = runCatching { cm.allNetworks }.getOrDefault(emptyArray())
        for (net in networks) {
            val caps = runCatching { cm.getNetworkCapabilities(net) }.getOrNull() ?: continue
            val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
            val isEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
            val isUsb = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                caps.hasTransport(NetworkCapabilities.TRANSPORT_USB)
            if (!isWifi && !isEth && !isUsb) continue

            val label = when {
                isWifi -> "Wi-Fi"
                isEth -> "Ethernet"
                else -> "USB"
            }
            val linkProps = runCatching { cm.getLinkProperties(net) }.getOrNull()
            val ipv4 = linkProps?.linkAddresses?.firstOrNull { it.address is Inet4Address }
            routes.add(
                NetworkRoute(
                    network = net,
                    label = if (linkProps?.interfaceName != null) "$label (${linkProps.interfaceName})" else label,
                    localIp = ipv4?.address?.hostAddress,
                    prefixLength = ipv4?.prefixLength ?: 24,
                )
            )
        }
        return routes
    }

    private fun collectScannableSubnets(): List<NetworkRoute> {
        val results = mutableListOf<NetworkRoute>()
        val seenPrefixes = mutableSetOf<String>()

        collectLocalRoutes().forEach { route ->
            val ip = route.localIp ?: return@forEach
            if (!isPrivateIpv4(ip)) return@forEach
            val prefix = ip.substringBeforeLast('.')
            if (seenPrefixes.add(prefix)) results.add(route)
        }

        // Also detect phone hotspot / USB tethering interfaces that ConnectivityManager may omit
        runCatching {
            val ifaces = NetworkInterface.getNetworkInterfaces() ?: return@runCatching
            while (ifaces.hasMoreElements()) {
                val nif = ifaces.nextElement()
                if (!nif.isUp || nif.isLoopback) continue
                val name = nif.name.lowercase()
                if (name.startsWith("rmnet") || name.startsWith("ccmni") || name.startsWith("pdp") || name.startsWith("dummy")) {
                    continue
                }
                val addrs = nif.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        val ip = addr.hostAddress ?: continue
                        if (!isPrivateIpv4(ip)) continue
                        val prefix = ip.substringBeforeLast('.')
                        if (seenPrefixes.add(prefix)) {
                            results.add(
                                NetworkRoute(
                                    network = null,
                                    label = "Hotspot/LAN (${nif.name})",
                                    localIp = ip,
                                    prefixLength = 24,
                                )
                            )
                        }
                    }
                }
            }
        }
        return results
    }

    private fun buildCandidateRoutes(host: String): List<NetworkRoute> {
        val localRoutes = collectLocalRoutes()
        val ordered = mutableListOf<NetworkRoute>()
        val seenKeys = mutableSetOf<String>()

        fun addUnique(route: NetworkRoute) {
            val key = route.network?.toString() ?: "DEFAULT"
            if (seenKeys.add(key)) ordered.add(route)
        }

        // 1. Exact subnet match on a Wi-Fi / Ethernet / USB network (solves OPEN-MY-NAC no-internet routing)
        localRoutes.filter { route ->
            val localIp = route.localIp ?: return@filter false
            sameIpv4Subnet(localIp, host, route.prefixLength)
        }.forEach(::addUnique)

        // 2. System default route (works for Hotspot, VPN/WireGuard/Tailscale, USB tethering, and normal Wi-Fi)
        addUnique(
            NetworkRoute(
                network = null,
                label = "Sistem varsayılan ağı",
                localIp = null,
                prefixLength = 24,
            )
        )

        // 3. Remaining Wi-Fi / Ethernet / USB networks as fallback
        localRoutes.forEach(::addUnique)
        return ordered
    }

    private fun findReachableRoute(
        host: String,
        port: Int,
        onLog: (String) -> Unit,
    ): NetworkRoute {
        val candidates = buildCandidateRoutes(host)
        val errors = mutableListOf<String>()

        for (route in candidates) {
            val startMs = System.currentTimeMillis()
            val probe = runCatching {
                val socket = route.network?.socketFactory?.createSocket() ?: Socket()
                socket.use { s ->
                    s.tcpNoDelay = true
                    s.soTimeout = 2_500
                    val isLiteralIpv4 = host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
                    val addr = if (isLiteralIpv4) {
                        InetAddress.getByName(host)
                    } else {
                        route.network?.getByName(host) ?: InetAddress.getByName(host)
                    }
                    s.connect(InetSocketAddress(addr, port), 6_000)
                    val banner = runCatching {
                        BufferedReader(InputStreamReader(s.getInputStream())).readLine()?.trim().orEmpty()
                    }.getOrDefault("")
                    banner
                }
            }
            val elapsed = System.currentTimeMillis() - startMs
            if (probe.isSuccess) {
                val banner = probe.getOrDefault("")
                val routeInfo = if (route.localIp != null) "${route.label} / ${route.localIp}" else route.label
                onLog("✓ TCP açık ($routeInfo, ${elapsed} ms)${if (banner.isNotBlank()) " • Banner: ${banner.take(60)}" else " • (banner bekleniyor)"}")
                return route
            } else {
                val err = probe.exceptionOrNull()
                val detail = "${err?.javaClass?.simpleName ?: "Hata"}: ${err?.localizedMessage ?: "?"}"
                errors.add("${route.label} → $detail")
                onLog("• ${route.label}${if (route.localIp != null) " (${route.localIp})" else ""} erişilemedi (${elapsed} ms): $detail")
            }
        }

        throw SocketTimeoutException("Hiçbir ağ yolundan $host:$port TCP bağlantısı kurulamadı [${errors.joinToString(" | ")}]")
    }

    private fun enableBouncyCastleSshAlgorithms(
        session: Session,
        props: Properties,
        onLog: (String) -> Unit,
    ) {
        val bcReady = runCatching {
            Class.forName("org.bouncycastle.crypto.agreement.X25519Agreement")
            Class.forName("org.bouncycastle.crypto.signers.Ed25519Signer")
            Class.forName("com.jcraft.jsch.bc.XDH")
            Class.forName("com.jcraft.jsch.bc.SignatureEd25519")
            true
        }.getOrElse { err ->
            onLog("⚠ BC kripto modülü yüklenemedi: ${err.javaClass.simpleName}: ${err.localizedMessage.orEmpty()}")
            false
        }
        if (!bcReady) return

        // Use mwiede/jsch's lightweight Bouncy Castle adapters directly (does not modify global TLS/Conscrypt providers)
        props["xdh"] = "com.jcraft.jsch.bc.XDH"
        props["ssh-ed25519"] = "com.jcraft.jsch.bc.SignatureEd25519"
        props["keypairgen.eddsa"] = "com.jcraft.jsch.bc.KeyPairGenEdDSA"
        props["chacha20-poly1305@openssh.com"] = "com.jcraft.jsch.bc.ChaCha20Poly1305"

        JSch.setConfig("xdh", "com.jcraft.jsch.bc.XDH")
        JSch.setConfig("ssh-ed25519", "com.jcraft.jsch.bc.SignatureEd25519")
        JSch.setConfig("keypairgen.eddsa", "com.jcraft.jsch.bc.KeyPairGenEdDSA")
        JSch.setConfig("chacha20-poly1305@openssh.com", "com.jcraft.jsch.bc.ChaCha20Poly1305")

        prependAlgorithmConfig(
            session,
            props,
            "kex",
            listOf("curve25519-sha256", "curve25519-sha256@libssh.org"),
        )
        prependAlgorithmConfig(session, props, "server_host_key", listOf("ssh-ed25519"))
        prependAlgorithmConfig(session, props, "PubkeyAcceptedAlgorithms", listOf("ssh-ed25519"))
        prependAlgorithmConfig(session, props, "cipher.s2c", listOf("chacha20-poly1305@openssh.com"))
        prependAlgorithmConfig(session, props, "cipher.c2s", listOf("chacha20-poly1305@openssh.com"))

        // Also clear any cached negative check results inside JSch for these algorithms
        removeFromConfigList(session, props, "CheckKexes", setOf("curve25519-sha256", "curve25519-sha256@libssh.org"))
        removeFromConfigList(session, props, "CheckSignatures", setOf("ssh-ed25519"))
        removeFromConfigList(session, props, "CheckCiphers", setOf("chacha20-poly1305@openssh.com"))
    }

    private fun prependAlgorithmConfig(
        session: Session,
        props: Properties,
        key: String,
        preferred: List<String>,
    ) {
        val current = props.getProperty(key)
            ?: runCatching { session.getConfig(key) ?: JSch.getConfig(key) }.getOrNull().orEmpty()
        val existing = current.split(',').map { it.trim() }.filter { it.isNotBlank() }
        val merged = mutableListOf<String>()
        for (alg in preferred) {
            if (merged.none { it.equals(alg, ignoreCase = true) }) {
                merged.add(alg)
            }
        }
        for (alg in existing) {
            if (merged.none { it.equals(alg, ignoreCase = true) }) {
                merged.add(alg)
            }
        }
        if (merged.isNotEmpty()) {
            props[key] = merged.joinToString(",")
        }
    }

    private fun removeFromConfigList(
        session: Session,
        props: Properties,
        key: String,
        toRemove: Set<String>,
    ) {
        val current = props.getProperty(key)
            ?: runCatching { session.getConfig(key) ?: JSch.getConfig(key) }.getOrNull().orEmpty()
        if (current.isBlank()) return
        val filtered = current.split(',')
            .map { it.trim() }
            .filter { it.isNotBlank() && toRemove.none { rem -> rem.equals(it, ignoreCase = true) } }
        props[key] = filtered.joinToString(",")
    }

    private fun appendAlgorithmConfig(
        session: Session,
        props: Properties,
        key: String,
        fallbacks: List<String>,
    ) {
        val current = props.getProperty(key)
            ?: runCatching { session.getConfig(key) ?: JSch.getConfig(key) }.getOrNull().orEmpty()
        val parts = current.split(',').map { it.trim() }.filter { it.isNotBlank() }.toMutableList()
        var changed = false
        for (alg in fallbacks) {
            if (parts.none { it.equals(alg, ignoreCase = true) }) {
                parts.add(alg)
                changed = true
            }
        }
        if (changed && parts.isNotEmpty()) {
            props[key] = parts.joinToString(",")
        }
    }

    private fun probeSshHost(network: Network?, ip: String, port: Int): DiscoveredSshHost? {
        return runCatching {
            val socket = network?.socketFactory?.createSocket() ?: Socket()
            socket.use { s ->
                s.tcpNoDelay = true
                s.soTimeout = 1_200
                s.connect(InetSocketAddress(InetAddress.getByName(ip), port), 1_000)
                val line = BufferedReader(InputStreamReader(s.getInputStream())).readLine()?.trim().orEmpty()
                if (line.startsWith("SSH-", ignoreCase = true)) {
                    DiscoveredSshHost(ip = ip, banner = line.take(40))
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun isPrivateIpv4(ip: String): Boolean {
        val parts = ip.split('.').mapNotNull { it.toIntOrNull() }
        if (parts.size != 4 || parts.any { it !in 0..255 }) return false
        return parts[0] == 10 ||
            (parts[0] == 192 && parts[1] == 168) ||
            (parts[0] == 172 && parts[1] in 16..31)
    }

    private fun sameIpv4Subnet(ipA: String, ipB: String, prefixLen: Int): Boolean {
        val a = ipv4ToInt(ipA) ?: return false
        val b = ipv4ToInt(ipB) ?: return false
        val clamped = prefixLen.coerceIn(1, 32)
        val mask = if (clamped == 0) 0 else -1 shl (32 - clamped)
        return (a and mask) == (b and mask)
    }

    private fun ipv4ToInt(ip: String): Int? {
        val parts = ip.trim().split('.').mapNotNull { it.toIntOrNull() }
        if (parts.size != 4 || parts.any { it !in 0..255 }) return null
        return (parts[0] shl 24) or (parts[1] shl 16) or (parts[2] shl 8) or parts[3]
    }

    private fun buildFriendlySshError(err: Throwable, host: String, port: Int, phase: String): String {
        val raw = err.localizedMessage.orEmpty()
        val cause = err.cause ?: err
        val technical = "${cause.javaClass.simpleName}: ${raw.ifBlank { err.message.orEmpty() }}".trim().trimEnd(':')
        val isTimeout = err is SocketTimeoutException ||
            cause is SocketTimeoutException ||
            raw.contains("timeout", ignoreCase = true) ||
            raw.contains("timed out", ignoreCase = true)
        val isRefused = err is ConnectException ||
            cause is ConnectException ||
            raw.contains("refused", ignoreCase = true)
        val isNoRoute = err is NoRouteToHostException ||
            cause is NoRouteToHostException ||
            raw.contains("ENETUNREACH", ignoreCase = true) ||
            raw.contains("EHOSTUNREACH", ignoreCase = true)
        val isUnknownHost = err is UnknownHostException || cause is UnknownHostException
        val isAuthFail = raw.contains("Auth fail", ignoreCase = true) || raw.contains("Auth cancel", ignoreCase = true)
        val isAlgoFail = raw.contains("Algorithm negotiation fail", ignoreCase = true) ||
            raw.contains("kex", ignoreCase = true) ||
            raw.contains("HostKey", ignoreCase = true)

        val s = strings
        val summary = when {
            phase == "PERM" -> s.sshPermError
            host == "192.168.4.1" && port == 22 && phase == "TCP" && (isTimeout || isRefused) ->
                s.sshEsp32HintError
            isAuthFail -> s.sshAuthFailErrorFmt.format(host, port)
            isAlgoFail -> s.sshAlgoFailErrorFmt.format(host, port)
            phase == "SSH" && isTimeout -> s.sshHandshakeTimeoutErrorFmt.format(host, port)
            phase == "SCAN" -> s.sshScanTimeoutError
            isTimeout -> s.sshTimeoutErrorFmt.format(host, port)
            isRefused -> s.sshRefusedErrorFmt.format(host, port)
            isNoRoute -> s.sshNoRouteErrorFmt.format(host)
            isUnknownHost -> s.sshUnknownHostErrorFmt.format(host)
            else -> raw.ifBlank { err.javaClass.simpleName }
        }
        return "$summary [$technical]"
    }

    private class NetworkBoundSocketFactory(
        private val network: Network?,
        private val connectTimeoutMs: Int,
    ) : SocketFactory {
        override fun createSocket(host: String, port: Int): Socket {
            val socket = network?.socketFactory?.createSocket() ?: Socket()
            socket.tcpNoDelay = true
            socket.soTimeout = connectTimeoutMs
            val isLiteralIpv4 = host.matches(Regex("^\\d{1,3}(\\.\\d{1,3}){3}$"))
            val addr = if (isLiteralIpv4) {
                InetAddress.getByName(host)
            } else {
                network?.getByName(host) ?: InetAddress.getByName(host)
            }
            socket.connect(InetSocketAddress(addr, port), connectTimeoutMs)
            return socket
        }

        override fun getInputStream(socket: Socket): InputStream = socket.getInputStream()
        override fun getOutputStream(socket: Socket): OutputStream = socket.getOutputStream()
    }

    private class CompactJschLogger(
        private val onLog: (String) -> Unit,
    ) : Logger {
        override fun isEnabled(level: Int): Boolean = level >= Logger.INFO

        override fun log(level: Int, message: String?) {
            val msg = message?.trim().orEmpty()
            if (msg.isBlank()) return
            val interesting = level >= Logger.WARN ||
                msg.contains("Remote version", ignoreCase = true) ||
                msg.contains("kex:", ignoreCase = true) ||
                msg.contains("server_host_key", ignoreCase = true) ||
                msg.contains("Authentications that can continue", ignoreCase = true) ||
                msg.contains("Authentication succeeded", ignoreCase = true) ||
                msg.contains("Authentication failed", ignoreCase = true) ||
                msg.contains("Disconnecting", ignoreCase = true) ||
                msg.contains("host key", ignoreCase = true) ||
                msg.contains("Permanently added", ignoreCase = true) ||
                msg.contains("Connection established", ignoreCase = true) ||
                msg.contains("Next authentication", ignoreCase = true)
            if (interesting) {
                val prefix = if (level >= Logger.ERROR) "!" else "•"
                onLog("$prefix SSH: ${msg.take(180)}")
            }
        }
    }

    private class SilentSshUserInfo(
        private val password: String,
        private val onLog: (String) -> Unit,
    ) : UserInfo, UIKeyboardInteractive {
        override fun getPassphrase(): String? = null
        override fun getPassword(): String = password
        override fun promptPassword(message: String?): Boolean = password.isNotEmpty()
        override fun promptPassphrase(message: String?): Boolean = false
        override fun promptYesNo(message: String?): Boolean = true
        override fun showMessage(message: String?) {
            if (!message.isNullOrBlank()) {
                onLog("• SSH: ${message.trim()}")
            }
        }

        override fun promptKeyboardInteractive(
            destination: String?,
            name: String?,
            instruction: String?,
            prompt: Array<out String>?,
            echo: BooleanArray?,
        ): Array<String>? {
            if (prompt.isNullOrEmpty()) return emptyArray()
            return Array(prompt.size) { password }
        }
    }

    private fun sanitizeModuleId(raw: String): String {
        val trimmed = raw.trim()
        require(trimmed.matches(Regex("^[A-Za-z0-9._-]+$"))) {
            "Güvenlik uyarısı: geçersiz modül adı ($trimmed)"
        }
        return trimmed
    }

    private fun shellQuote(value: String): String {
        return "'" + value.replace("'", "'\"'\"'") + "'"
    }

    companion object {
        private val SAFE_TAR_ABS_PATH_REGEX = Regex("^/[A-Za-z0-9._/-]+/tar$")
        private val ALLOWED_TAR_COMMANDS = setOf(
            "tar",
            "/bin/tar",
            "/usr/bin/tar",
            "/usr/local/bin/tar",
            "/sbin/tar",
            "busybox tar",
            "/bin/busybox tar",
        )

        internal fun buildTarResolveShellCommand(): String =
            "command -v tar 2>/dev/null || " +
                "( [ -x /bin/tar ] && echo /bin/tar ) || " +
                "( [ -x /usr/bin/tar ] && echo /usr/bin/tar ) || " +
                "( [ -x /usr/local/bin/tar ] && echo /usr/local/bin/tar ) || " +
                "( [ -x /sbin/tar ] && echo /sbin/tar ) || " +
                "( command -v busybox >/dev/null 2>&1 && busybox --list 2>/dev/null | grep -qx tar && echo 'busybox tar' ) || " +
                "( [ -x /bin/busybox ] && /bin/busybox --list 2>/dev/null | grep -qx tar && echo '/bin/busybox tar' ) || " +
                "true"

        internal fun isSafeTarCommand(cmd: String): Boolean {
            val trimmed = cmd.trim()
            if (trimmed.contains("..")) return false
            return trimmed in ALLOWED_TAR_COMMANDS || SAFE_TAR_ABS_PATH_REGEX.matches(trimmed)
        }
    }
}
