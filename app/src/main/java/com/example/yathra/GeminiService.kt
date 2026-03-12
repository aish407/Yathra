package com.example.yathra

import android.util.Log
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONObject
import java.io.IOException

object GeminiService
{

    private const val API_KEY = "AIzaSyCGc-I-XpvyZvQqs5zPeHM9JrYzkAB6NX4"

    private val client = OkHttpClient()

    fun detectIntent(userText: String, callback: (String) -> Unit) {

        val prompt = """
            User command: "$userText"
            Decide the action and return ONLY JSON.
            Possible actions:
            open_app
            remember
            recall_memory
            chat
            Format:
          {
            "action": "open_app",
            "parameters": {
            "app_name": "youtube"
            }
          }
            Examples:
            User: "Can you open YouTube?"
            {
            "action": "open_app",
            "parameters": {"app_name":"youtube"}
            }
            User: "Remember I studied DBMS today"
            {
            "action": "remember",
            "parameters": {"memory":"studied DBMS today"}
            }
            User: "What did I say today?"
            {
             "action": "recall_memory",
             "parameters": {}
            }
""".trimIndent()

        val json = JSONObject()

        val part = JSONObject()
        part.put("text", prompt)

        val partsArray = org.json.JSONArray()
        partsArray.put(part)

        val content = JSONObject()
        content.put("parts", partsArray)

        val contentsArray = org.json.JSONArray()
        contentsArray.put(content)

        json.put("contents", contentsArray)

        //changes panirken! parse irundhuchu at contentType =
        val body = RequestBody.create(
            "application/json".toMediaTypeOrNull(),
            json.toString()
        )

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1/models/gemini-2.5-flash:generateContent?key=AIzaSyCGc-I-XpvyZvQqs5zPeHM9JrYzkAB6NX4")
            .post(body)
            .build()

        client.newCall(request).enqueue(object : Callback
        {

            override fun onFailure(call: Call, e: IOException) {
                callback("error")
            }

            override fun onResponse(call: Call, response: Response) {

                response.use { res ->

                    val responseBody = res.body?.string() ?: ""

                    android.util.Log.d("GEMINI_RAW_RESPONSE", responseBody)

                    callback(responseBody)
                }
            }
        })

    }
    fun parseAction(response: String): AIAction {

        val root = JSONObject(response)

        val candidates = root.getJSONArray("candidates")

        val content = candidates.getJSONObject(0)
            .getJSONObject("content")

        val parts = content.getJSONArray("parts")

        val text = parts.getJSONObject(0).getString("text")

        val clean = text
            .replace("```json", "")
            .replace("```", "")
            .trim()

        val actionJson = JSONObject(clean)

        val action = actionJson.getString("action")

        val paramsJson = actionJson.getJSONObject("parameters")

        val params = mutableMapOf<String,String>()

        paramsJson.keys().forEach {
            params[it] = paramsJson.getString(it)
        }

        return AIAction(action, params)
    }
//    fun parseAction(response: String): AIAction
//    {
//
//        val jsonStart = response.indexOf("{")
//        val jsonEnd = response.lastIndexOf("}") + 1
//
//        val cleanJson = response.substring(jsonStart, jsonEnd)
//
//        val json = org.json.JSONObject(cleanJson)
//
//        val action = json.getString("action")
//
//        val paramsJson = json.getJSONObject("parameters")
//
//        val params = mutableMapOf<String,String>()
//
//        paramsJson.keys().forEach {
//            params[it] = paramsJson.getString(it)
//        }
//
//        return AIAction(action, params)
//    }
}