package com.example.yathra

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.yathra.R

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.*
import kotlin.jvm.java


class MainActivity : AppCompatActivity(), TextToSpeech.OnInitListener {

    private lateinit var micButton: Button
    private lateinit var responseText: TextView
    private lateinit var tts: TextToSpeech
    lateinit var db: AppDatabase


    override fun onCreate(savedInstanceState: Bundle?)
    {
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
            != android.content.pm.PackageManager.PERMISSION_GRANTED) {

            requestPermissions(
                arrayOf(android.Manifest.permission.RECORD_AUDIO),
                1
            )
        }
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        db = androidx.room.Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "jarvis_memory"
        ).build()

        micButton = findViewById(R.id.micButton)
        responseText = findViewById(R.id.responseText)

        tts = TextToSpeech(this, this)

        micButton.setOnClickListener {
            startVoiceInput()
        }

    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            tts.language = Locale.US
            speak("Hello Aish. I am ready.")
        }
    }

    private fun startVoiceInput() {

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)

        intent.putExtra(
            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
        )

        intent.putExtra(
            RecognizerIntent.EXTRA_PROMPT,
            "Speak something..."
        )

        startActivityForResult(intent, 100)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {

        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == 100 && resultCode == RESULT_OK) {

            val result = data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )

            val userCommand = result?.get(0)?.lowercase() ?: ""

            responseText.text = userCommand

            processCommand(userCommand)
        }
    }
    fun processCommand(command: String) {

        GeminiService.detectIntent(command) { response ->

            runOnUiThread {

                try {

                    android.util.Log.d("GEMINI_RESPONSE", response)

                    val action = GeminiService.parseAction(response)

                    when (action.action) {

                        "open_app" -> {

                            val app = action.parameters["app_name"] ?: ""

                            if(app.isNotEmpty()){
                                openAppByName(app)
                            } else {
                                speak("I couldn't find the app name.")
                            }
                        }

                        "remember" -> {

                            val memory = action.parameters["memory"] ?: ""

                            if(memory.isNotEmpty()){
                                saveMemory(memory)
                                speak("Okay. I will remember that.")
                            }
                        }

                        "recall_memory" -> {
                            recallTodayMemory()
                        }

                        else -> {
                            speak("I didn't understand that.")
                        }
                    }

                } catch (e: Exception) {

                    android.util.Log.e("AI_PARSE_ERROR", e.toString())

                    speak("Something went wrong understanding the command.")
                }

            }
        }
    }
    fun recallTodayMemory() {

        val date = java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        CoroutineScope(Dispatchers.IO).launch {

            val memories = db.memoryDao().getMemoryByDate(date)

            runOnUiThread {

                if (memories.isEmpty()) {

                    speak("I don't remember anything for today.")

                } else {

                    val text = memories.joinToString { it.content }

                    speak("You said $text today")
                }

            }
        }
    }
//    fun processCommand(command:String){
//        GeminiService.detectIntent(command) { response ->
//
//            android.util.Log.d("AI_RESPONSE", response)
//
//            runOnUiThread {
//
//                if(response.contains("open_app")){
//
//                    val appName = response.substringAfter("app_name\":\"")
//                        .substringBefore("\"")
//
//                    openAppByName(appName)
//
//                }
//
//                else if(response.contains("remember")){
//
//                    val memory = response.substringAfter("memory\":\"")
//                        .substringBefore("\"")
//
//                    saveMemory(memory)
//
//                    speak("Okay. I will remember that.")
//
//                }
//
//                else{
//
//                    speak("I'm not sure how to help yet.")
//
//                }
//
//            }
//
//        }
//    }

    //opens any app if said
    fun openAppByName(appName: String) {

        val pm = packageManager
        val apps = pm.getInstalledApplications(0)

        for (app in apps) {

            val label = pm.getApplicationLabel(app).toString().lowercase()

            if (label.contains(appName.lowercase())) {

                val intent = pm.getLaunchIntentForPackage(app.packageName)

                if (intent != null) {
                    startActivity(intent)
                    speak("Opening $label")
                    return
                }
            }
        }

        speak("I couldn't find that app.")
    }
    fun openApp(packageName: String) {

        try {

            val intent = packageManager.getLaunchIntentForPackage(packageName)

            if (intent != null) {
                startActivity(intent)
            } else {
                speak("I could not find that app on this device.")
            }

        } catch (e: Exception) {
            speak("Something went wrong opening the app.")
        }

    }

    private fun speak(text: String) {

        responseText.text = text

        tts.speak(
            text,
            TextToSpeech.QUEUE_FLUSH,
            null,
            null
        )
    }

    override fun onDestroy() {
        super.onDestroy()

        if (::tts.isInitialized) {
            tts.stop()
            tts.shutdown()
        }
    }

    fun saveMemory(text: String) {


        val date = java.text.SimpleDateFormat(
            "yyyy-MM-dd",
            java.util.Locale.getDefault()
        ).format(java.util.Date())

        CoroutineScope(Dispatchers.IO).launch {

            db.memoryDao().insert(
                Memory(content = text, date = date)
            )

        }
    }
}