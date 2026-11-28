package com.example.secretsanta

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

class ApiException(message: String) : Exception(message)

class Api(private val baseUrl: String) {

    suspend fun get(path: String): JSONObject = request("GET", path, null)
    suspend fun post(path: String, body: JSONObject): JSONObject = request("POST", path, body)
    suspend fun delete(path: String, body: JSONObject): JSONObject = request("DELETE", path, body)

    private suspend fun request(method: String, path: String, body: JSONObject?): JSONObject =
        withContext(Dispatchers.IO) {
            val connection = URL(baseUrl + path).openConnection() as HttpURLConnection
            connection.requestMethod = method
            connection.connectTimeout = 12_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                connection.doOutput = true
                connection.outputStream.use { stream ->
                    stream.write(body.toString().toByteArray(Charsets.UTF_8))
                }
            }

            try {
                val code = connection.responseCode
                val stream = if (code in 200..299) connection.inputStream else connection.errorStream
                val text = if (stream == null) "" else BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
                val json = if (text.isBlank()) JSONObject() else JSONObject(text)
                if (code !in 200..299) {
                    throw ApiException(json.optString("error", "Ошибка сервера ($code)"))
                }
                json
            } finally {
                connection.disconnect()
            }
        }

    companion object {
        const val DEFAULT_URL = "https://secret-santa-online.onrender.com"

        fun normalize(input: String): String {
            var value = input.trim()
            if (value.isBlank()) value = DEFAULT_URL
            if (!value.startsWith("http://") && !value.startsWith("https://")) value = "https://$value"
            return value.trimEnd('/')
        }
    }
}
