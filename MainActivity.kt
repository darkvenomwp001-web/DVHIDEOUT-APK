package eu.darkvenom.hideout

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.*
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.view.WindowManager
import android.webkit.*
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {
    private lateinit var webView: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var fullScreenView: View? = null
    private var fullScreenCallback: WebChromeClient.CustomViewCallback? = null

    private val filePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uris = if (result.resultCode == RESULT_OK && result.data != null)
            WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data) else null
        fileCallback?.onReceiveValue(uris)
        fileCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        window.setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN)
        setContentView(R.layout.activity_main)
        webView = findViewById(R.id.webView)

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 501)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            javaScriptCanOpenWindowsAutomatically = true
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            userAgentString += " DVHideoutAndroid/1.0"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                return if (uri.host == "darkvenom.eu.cc" || uri.host?.endsWith(".darkvenom.eu.cc") == true) false
                else {
                    try { startActivity(Intent(Intent.ACTION_VIEW, uri)) } catch (_: Exception) {}
                    true
                }
            }
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) showOfflinePage()
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, progress: Int) {
                findViewById<ProgressBar>(R.id.progress).apply {
                    this.progress = progress
                    visibility = if (progress >= 100) View.GONE else View.VISIBLE
                }
            }
            override fun onShowFileChooser(v: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try { filePicker.launch(params.createIntent()); true }
                catch (_: Exception) { fileCallback = null; false }
            }
            override fun onShowCustomView(view: View, callback: CustomViewCallback) {
                fullScreenView = view
                fullScreenCallback = callback
                (webView.parent as FrameLayout).addView(view, FrameLayout.LayoutParams(-1, -1))
                webView.visibility = View.GONE
            }
            override fun onHideCustomView() {
                (fullScreenView?.parent as? FrameLayout)?.removeView(fullScreenView)
                fullScreenView = null
                webView.visibility = View.VISIBLE
                fullScreenCallback?.onCustomViewHidden()
            }
        }

        webView.setDownloadListener { url, agent, disposition, mime, _ ->
            try {
                val filename = URLUtil.guessFileName(url, disposition, mime)
                val request = DownloadManager.Request(Uri.parse(url))
                    .setMimeType(mime).addRequestHeader("User-Agent", agent)
                    .setTitle(filename).setDescription("Downloading from DV Hideout")
                    .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                (getSystemService(DOWNLOAD_SERVICE) as DownloadManager).enqueue(request)
                Toast.makeText(this, "Download started", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(this, "Unable to download this file", Toast.LENGTH_LONG).show()
            }
        }

        if (savedInstanceState == null) {
            if (isOnline()) webView.loadUrl("https://darkvenom.eu.cc/") else showOfflinePage()
        } else webView.restoreState(savedInstanceState)
    }

    private fun isOnline(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        return cm.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
    }

    private fun showOfflinePage() {
        val html = """<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>body{margin:0;background:#09090f;color:#f4f1fa;font:16px sans-serif;display:grid;place-items:center;min-height:100vh;text-align:center}
        main{padding:32px}h1{color:#b68cff}button{background:#8b5cf6;color:white;border:0;border-radius:10px;padding:13px 22px;font-weight:bold}</style>
        </head><body><main><h1>DV HIDEOUT</h1><h2>You're offline</h2><p>Check your internet connection and try again.</p>
        <button onclick="location.href='https://darkvenom.eu.cc/'">Try again</button></main></body></html>"""
        webView.loadDataWithBaseURL("https://darkvenom.eu.cc/", html, "text/html", "UTF-8", null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        webView.saveState(outState)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (fullScreenView != null) {
            (fullScreenView?.parent as? FrameLayout)?.removeView(fullScreenView)
            fullScreenView = null
            webView.visibility = View.VISIBLE
            fullScreenCallback?.onCustomViewHidden()
            fullScreenCallback = null
        } else if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        webView.destroy()
        super.onDestroy()
    }
}
