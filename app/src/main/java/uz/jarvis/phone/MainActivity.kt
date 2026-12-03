package uz.jarvis.phone

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class MainActivity : Activity(), TextToSpeech.OnInitListener {
    private lateinit var web: WebView
    private lateinit var assetLoader: WebViewAssetLoader
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsInitDone = false
    private var permissionReady = false
    private var pageLoaded = false

    private val bridgeScript = """
(function(){
  window.__JARVIS_NATIVE_SR = true;
  var active = null, seq = 0, utterances = {};
  function NativeRecognition(){ this.lang='uz-UZ'; this.continuous=false; this.interimResults=false; this.onstart=null; this.onresult=null; this.onerror=null; this.onend=null; active=this; }
  NativeRecognition.prototype.start=function(){ active=this; NativeJarvis.startListening(this.lang||'uz-UZ'); };
  NativeRecognition.prototype.stop=function(){ NativeJarvis.stopListening(); };
  NativeRecognition.prototype.abort=function(){ NativeJarvis.stopListening(); };
  window.SpeechRecognition=window.webkitSpeechRecognition=NativeRecognition;
  window.__jarvisSpeechEvent=function(type,payload){
    var s=active; if(!s)return;
    if(type==='start'&&s.onstart)s.onstart();
    else if(type==='result'&&s.onresult){var one=[];one[0]={transcript:String(payload||''),confidence:0.95};var all=[];all[0]=one;s.onresult({results:all,resultIndex:0});}
    else if(type==='error'&&s.onerror)s.onerror({error:String(payload||'no-speech')});
    else if(type==='end'&&s.onend)s.onend();
  };
  if(!window.SpeechSynthesisUtterance){window.SpeechSynthesisUtterance=function(text){this.text=String(text||'');this.lang='uz-UZ';this.onend=null;this.onerror=null;};}
  if(!window.speechSynthesis){
    window.speechSynthesis={
      speaking:false,
      getVoices:function(){try{return JSON.parse(NativeJarvis.getVoices()||'[]')}catch(e){return []}},
      speak:function(u){var id='j'+(++seq);utterances[id]=u;this.speaking=true;NativeJarvis.speak(String(u.text||''),String(u.lang||'uz-UZ'),id);},
      cancel:function(){this.speaking=false;NativeJarvis.stopSpeaking();},
      pause:function(){},resume:function(){}
    };
  }
  window.__jarvisTtsEvent=function(id,err){var u=utterances[id];if(!u)return;delete utterances[id];window.speechSynthesis.speaking=Object.keys(utterances).length>0;if(err){if(u.onerror)u.onerror({error:String(err)});}else if(u.onend)u.onend({utterance:u});};
})();
""".trimIndent()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(5, 10, 18)
        window.navigationBarColor = android.graphics.Color.rgb(5, 10, 18)
        tts = TextToSpeech(this, this)
        assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web = WebView(this)
        setContentView(web)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.settings.javaScriptCanOpenWindowsAutomatically = true
        web.settings.loadsImagesAutomatically = true
        web.settings.allowFileAccess = false
        web.settings.allowContentAccess = false
        web.settings.mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
        web.addJavascriptInterface(NativeBridge(), "NativeJarvis")
        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                runOnUiThread {
                    if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                        request.grant(request.resources)
                    } else request.deny()
                }
            }
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: android.webkit.WebResourceRequest) =
                assetLoader.shouldInterceptRequest(request.url)
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 41)
        } else permissionReady = true
        maybeLoadJarvis()
    }

    private fun maybeLoadJarvis() {
        if (permissionReady && ttsInitDone && !pageLoaded) loadJarvis()
    }

    private fun loadJarvis() {
        pageLoaded = true
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, bridgeScript, setOf("https://appassets.androidplatform.net"))
        }
        web.loadUrl("https://appassets.androidplatform.net/assets/index.html")
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41) { permissionReady = true; maybeLoadJarvis() }
    }

    override fun onInit(status: Int) {
        ttsReady = status == TextToSpeech.SUCCESS
        ttsInitDone = true
        maybeLoadJarvis()
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) {}
            override fun onDone(id: String?) { id?.let { js("window.__jarvisTtsEvent(${JSONObject.quote(it)}, null)") } }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) { id?.let { js("window.__jarvisTtsEvent(${JSONObject.quote(it)}, 'tts-error')") } }
            override fun onError(id: String?, errorCode: Int) { id?.let { js("window.__jarvisTtsEvent(${JSONObject.quote(it)}, 'tts-error')") } }
        })
    }

    private fun js(script: String) { if (::web.isInitialized) runOnUiThread { web.evaluateJavascript(script, null) } }

    private fun startRecognition(language: String) {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            js("window.__jarvisSpeechEvent('error','not-allowed');window.__jarvisSpeechEvent('end','')")
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            js("window.__jarvisSpeechEvent('error','service-not-allowed');window.__jarvisSpeechEvent('end','')")
            return
        }
        recognizer?.destroy()
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = js("window.__jarvisSpeechEvent('start','')")
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { js("if(window.__jarvisRms)window.__jarvisRms($rmsdB)") }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                val code = if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) "not-allowed" else "no-speech"
                js("window.__jarvisSpeechEvent('error',${JSONObject.quote(code)});window.__jarvisSpeechEvent('end','')")
            }
            override fun onResults(results: Bundle?) {
                val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                if (text.isNotBlank()) js("window.__jarvisSpeechEvent('result',${JSONObject.quote(text)})")
                js("window.__jarvisSpeechEvent('end','')")
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        try { r.startListening(intent) } catch (_: Exception) {
            js("window.__jarvisSpeechEvent('error','service-not-allowed');window.__jarvisSpeechEvent('end','')")
        }
    }

    inner class NativeBridge {
        @android.webkit.JavascriptInterface fun startListening(language: String) { runOnUiThread { startRecognition(language) } }
        @android.webkit.JavascriptInterface fun stopListening() { runOnUiThread { recognizer?.cancel(); js("window.__jarvisSpeechEvent('end','')") } }
        @android.webkit.JavascriptInterface fun stopSpeaking() { runOnUiThread { tts?.stop() } }
        @android.webkit.JavascriptInterface fun runTermux(cmd: String) {
            val allowed = setOf("termux-battery-status", "termux-wifi-connectioninfo", "date", "uptime", "touch ~/jarvis_ok")
            if (cmd !in allowed) return
            try {
                val i = Intent("com.termux.RUN_COMMAND").apply {
                    setClassName("com.termux", "com.termux.app.RunCommandService")
                    putExtra("com.termux.RUN_COMMAND_PATH", "/data/data/com.termux/files/usr/bin/bash")
                    putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arrayOf("-c", cmd))
                    putExtra("com.termux.RUN_COMMAND_WORKDIR", "/data/data/com.termux/files/home")
                    putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
                }
                this@MainActivity.startService(i)
            } catch (e: Exception) { }
        }
        @android.webkit.JavascriptInterface fun getVoices(): String {
            val arr = JSONArray()
            if (ttsReady) tts?.voices?.forEach { voice ->
                val o = JSONObject(); o.put("name", voice.name); o.put("lang", voice.locale.toLanguageTag()); arr.put(o)
            }
            return arr.toString()
        }
        @android.webkit.JavascriptInterface fun speak(text: String, language: String, id: String) {
            runOnUiThread {
                if (!ttsReady || tts == null) { js("window.__jarvisTtsEvent(${JSONObject.quote(id)}, 'tts-unavailable')"); return@runOnUiThread }
                val locale = Locale.forLanguageTag(language)
                val availability = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                if (availability == TextToSpeech.LANG_MISSING_DATA || availability == TextToSpeech.LANG_NOT_SUPPORTED) {
                    js("window.__jarvisTtsEvent(${JSONObject.quote(id)}, 'language-unavailable')")
                } else tts?.speak(text, TextToSpeech.QUEUE_ADD, Bundle(), id)
            }
        }
    }

    override fun onDestroy() {
        recognizer?.destroy(); recognizer = null
        tts?.stop(); tts?.shutdown(); tts = null
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }
}
