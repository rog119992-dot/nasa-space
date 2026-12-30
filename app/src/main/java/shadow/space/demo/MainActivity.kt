package shadow.space.demo

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.WindowManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.fvbox.lib.FCore
import java.io.File
import kotlin.concurrent.thread

data class SpaceApp(val packageName: String, val userId: Int)

class MainActivity : ComponentActivity() {
    var bg by mutableIntStateOf(0xFFF4F4EF.toInt())
    var card by mutableIntStateOf(0xFFFFFEFA.toInt())
    var ink by mutableIntStateOf(0xFF1D302D.toInt())
    var muted by mutableIntStateOf(0xFF66746D.toInt())
    var jade by mutableIntStateOf(0xFF236B58.toInt())
    var wash by mutableIntStateOf(0xFFDAEAE0.toInt())
    var palette by mutableIntStateOf(0)
    val theme get() = palette
    var lang by mutableStateOf("ar")
    val isRtl get() = lang == "ar"
    val s get() = Strings.of(lang)
    var radius by mutableIntStateOf(23)
    var blur by mutableIntStateOf(14)
    var poem by mutableIntStateOf(0)
    var page by mutableIntStateOf(0)
    var tick by mutableIntStateOf(0)
    var ready by mutableStateOf(false)
    var phase by mutableStateOf("")
    var error by mutableStateOf<String?>(null)
    var clones by mutableStateOf<List<SpaceApp>>(emptyList())
    var live by mutableStateOf<Set<String>>(emptySet())
    var overlay by mutableStateOf("")
    var manageTitle by mutableStateOf("")
    var managePkg by mutableStateOf("")
    var manageUser by mutableIntStateOf(0)
    var failed by mutableStateOf<Set<String>>(emptySet())

    // Online updater state
    var checkingUpdate by mutableStateOf(false)
    var updateInfo by mutableStateOf<UpdateInfo?>(null)
    var downloadingUpdate by mutableStateOf(false)
    var downloadProgress by mutableFloatStateOf(0f)
    var downloadedApk by mutableStateOf<File?>(null)
    var updateError by mutableStateOf<String?>(null)

    private lateinit var pref: android.content.SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private val refreshTask = Runnable { refresh() }
    private var autoCheckedThisSession = false

    private fun colorsFor(which: Int): IntArray = when (which) {
        0 -> intArrayOf(0xFFF5F3EE.toInt(), 0xFFFFFEFB.toInt(), 0xFF202020.toInt(), 0xFF78756F.toInt(), 0xFF393735.toInt(), 0xFFE6E2DB.toInt())
        1 -> intArrayOf(0xFF171719.toInt(), 0xFF242426.toInt(), 0xFFECE9E2.toInt(), 0xFFA8A49D.toInt(), 0xFFD2CDC3.toInt(), 0xFF343335.toInt())
        else -> intArrayOf(0xFFF7F0E9.toInt(), 0xFFFFFAF4.toInt(), 0xFF342723.toInt(), 0xFF8B756C.toInt(), 0xFF984A3B.toInt(), 0xFFEEDFD4.toInt())
    }

    fun applyTheme() {
        val c = colorsFor(palette)
        bg = c[0]; card = c[1]; ink = c[2]; muted = c[3]; jade = c[4]; wash = c[5]
        window.statusBarColor = bg
        window.navigationBarColor = bg
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (palette == 1) 0 else 0x2010
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pref = getSharedPreferences("moran", Context.MODE_PRIVATE)
        page = savedInstanceState?.getInt("tab") ?: 0
        palette = pref.getInt("theme", 0)
        lang = pref.getString("lang", "ar") ?: "ar"
        radius = pref.getInt("corner", 23)
        blur = pref.getInt("blur", 14)
        poem = pref.getInt("poem", 0)
        applyTheme()
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        setContent { MoranRoot(this) }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (overlay.isNotEmpty()) dismiss()
                else if (page != 0) open(0)
                else { isEnabled = false; onBackPressedDispatcher.onBackPressed() }
            }
        })
        if (savedInstanceState == null && opt("intro") && android.animation.ValueAnimator.areAnimatorsEnabled()) splash()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt("tab", page)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        if (!autoCheckedThisSession && opt("auto_update")) {
            autoCheckedThisSession = true
            checkForUpdates(silent = true)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(refreshTask)
        super.onDestroy()
    }

    fun open(index: Int) {
        dismiss()
        page = index.coerceIn(0, 2)
    }

    fun opt(key: String): Boolean {
        tick // observable read for Compose state
        return pref.getBoolean(key, true)
    }

    fun save(key: String, value: Int) {
        pref.edit().putInt(key, value).apply()
        when (key) {
            "theme" -> { palette = value.coerceIn(0, 2); applyTheme() }
            "corner" -> radius = value.coerceIn(8, 32)
            "blur" -> blur = value.coerceIn(6, 32)
            "poem" -> poem = value
        }
        tick++
    }

    fun toggle(key: String) {
        val next = !pref.getBoolean(key, true)
        pref.edit().putBoolean(key, next).apply()
        tick++
    }

    fun setLanguage(code: String) {
        val normalized = if (code == "en") "en" else "ar"
        lang = normalized
        pref.edit().putString("lang", normalized).apply()
        tick++
    }

    private fun defaultUserId(): Int {
        return try {
            val users = FCore.get().users
            if (users.isEmpty()) {
                FCore.get().createUser(0)
                0
            } else {
                users.first().id
            }
        } catch (_: Throwable) {
            0
        }
    }

    fun refresh() {
        if (isDestroyed || isFinishing) return
        error = DemoApp.problem
        var ok = false
        var currentPhase = ""
        val list = ArrayList<SpaceApp>()
        val running = HashSet<String>()
        try {
            if (error == null && DemoApp.initialized) {
                val core = FCore.get()
                ok = true
                currentPhase = "ACTIVE"
                val users = try { core.users } catch (_: Throwable) { emptyList() }
                val userIds = if (users.isEmpty()) listOf(0) else users.map { it.id }
                for (uid in userIds) {
                    val installed = try { core.getInstalledApplications(uid) } catch (_: Throwable) { emptyList() }
                    for (item in installed) {
                        val pkg = item.packageName ?: continue
                        list.add(SpaceApp(pkg, uid))
                        val isRun = try { core.isRunning(pkg, uid) } catch (_: Throwable) { false }
                        if (isRun) running.add("$pkg:$uid")
                    }
                }
            } else if (error == null) {
                currentPhase = s.notReady
            } else {
                currentPhase = "ERROR"
            }
        } catch (t: Throwable) {
            error = t.toString()
            currentPhase = "ERROR"
            Log.e("NasaSpace", "refresh failed", t)
        }
        ready = ok
        phase = currentPhase
        clones = list
        live = running - failed
    }

    fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    fun dismiss() {
        try { getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(window.decorView.windowToken, 0) } catch (_: Throwable) {}
        overlay = ""
        handler.removeCallbacks(refreshTask)
    }

    fun details() { overlay = "details" }
    fun picker() { if (!ready) details() else overlay = "picker" }
    fun splash() { overlay = "splash" }
    fun openUpdate() { overlay = "update" }
    fun manage(title: String, pkg: String, user: Int) {
        manageTitle = title; managePkg = pkg; manageUser = user; overlay = "manage"
    }

    private fun scheduleRefresh() {
        for (delay in longArrayOf(250L, 650L, 1200L, 2200L)) {
            handler.postDelayed(refreshTask, delay)
        }
    }

    fun runSdk(task: () -> Unit) {
        dismiss()
        if (!ready) { details(); return }
        try { task() } catch (t: Throwable) { toast(t.toString()) }
        refresh()
        scheduleRefresh()
    }

    fun addOne(pkg: String) {
        if (overlay == "picker" && !ready) return
        dismiss()
        if (!ready) { details(); return }
        thread {
            val userId = defaultUserId()
            val already = try { FCore.get().isInstalled(pkg, userId) } catch (_: Throwable) { false }
            if (already) {
                handler.post { toast(s.toastAlreadyAdded); refresh() }
                return@thread
            }
            val result = try {
                FCore.get().installPackageAsUser(pkg, userId)
            } catch (t: Throwable) {
                Log.e("NasaSpace", "installPackageAsUser failed pkg=$pkg", t)
                null
            }
            handler.post {
                if (result != null && result.success) {
                    toast(s.toastAdded)
                } else {
                    val msg = result?.msg?.takeIf { it.isNotBlank() }
                    toast(if (msg != null) "${s.toastCreateFailed}: $msg" else s.toastCreateFailed)
                }
                refresh()
                scheduleRefresh()
            }
        }
    }

    fun launch(pkg: String, user: Int) {
        dismiss()
        val key = "$pkg:$user"
        if (!ready) { details(); return }
        val ok = try {
            FCore.get().launchApk(pkg, user)
            true
        } catch (t: Throwable) {
            Log.e("NasaSpace", "launchApk failed pkg=$pkg user=$user", t)
            false
        }
        failed = if (ok) failed - key else failed + key
        if (!ok) toast(s.toastLaunchFailed)
        refresh()
        scheduleRefresh()
    }

    fun stop(pkg: String, user: Int) = runSdk {
        FCore.get().stopPackage(pkg, user)
        failed = failed - "$pkg:$user"
    }

    fun delete(pkg: String, user: Int) = runSdk {
        FCore.get().uninstallPackageAsUser(pkg, user)
        failed = failed - "$pkg:$user"
    }

    fun restartEngine() {
        try {
            FCore.get().restartCoreSystem()
            toast(s.engineRestarted)
        } catch (t: Throwable) {
            toast(t.toString())
        }
        refresh()
        scheduleRefresh()
    }

    // Online updater actions
    fun checkForUpdates(silent: Boolean = false) {
        if (checkingUpdate || downloadingUpdate) return
        checkingUpdate = true
        updateError = null
        if (!silent) {
            toast(s.checkingUpdates)
        }
        thread {
            val result = AppUpdater.checkLatest(this)
            handler.post {
                checkingUpdate = false
                when (result) {
                    is UpdateCheckResult.Available -> {
                        updateInfo = result.info
                        downloadedApk = null
                        downloadProgress = 0f
                        updateError = null
                        openUpdate()
                    }
                    is UpdateCheckResult.UpToDate -> {
                        if (!silent) toast("${s.updateUpToDate} (v${result.currentVersion})")
                    }
                    is UpdateCheckResult.Error -> {
                        updateError = result.message
                        if (!silent) toast(s.updateError(result.message))
                    }
                }
            }
        }
    }

    fun startUpdateDownload() {
        val info = updateInfo ?: return
        if (downloadingUpdate) return
        val existing = downloadedApk
        if (existing != null && existing.exists()) {
            triggerInstall(existing)
            return
        }
        downloadingUpdate = true
        downloadProgress = 0f
        updateError = null
        thread {
            try {
                val apk = AppUpdater.downloadApk(this, info.apkUrl) { progress ->
                    handler.post { downloadProgress = progress }
                }
                handler.post {
                    downloadingUpdate = false
                    downloadedApk = apk
                    triggerInstall(apk)
                }
            } catch (t: Throwable) {
                handler.post {
                    downloadingUpdate = false
                    updateError = t.message ?: t.javaClass.simpleName
                }
            }
        }
    }

    fun triggerInstall(apk: File) {
        if (!AppUpdater.canInstall(this)) {
            AppUpdater.openInstallPermissionSettings(this)
            return
        }
        try {
            AppUpdater.installApk(this, apk)
        } catch (t: Throwable) {
            updateError = t.message ?: t.javaClass.simpleName
        }
    }
}
